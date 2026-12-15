package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.isActiveFor
import com.fahrnerlabs.nomadtrack.domain.model.isSchengenExempt
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

enum class LimitReminderKind { SCHENGEN, TAX_183, STAY_PERMISSION }

data class LimitReminder(
    val kind: LimitReminderKind,
    val countryCode: String?,
    val visaId: Long?,
    val limitDays: Int,
    val daysUsed: Int,
    val daysLeft: Int,
    val stepKind: LimitReminderStepKind,
)

data class LimitReminderMarker(
    val step: Int,
    val stepKind: LimitReminderStepKind,
    val warningLead: Int,
    val periodKey: String,
)

/**
 * A reminder that is due but not yet acknowledged. The marker must only be persisted
 * through [ScanForLimitRemindersUseCase.acknowledge] after the notification has been
 * posted, so a failed post is retried by the next scan instead of being swallowed.
 */
data class PendingLimitReminder(
    val limitKey: String,
    val marker: LimitReminderMarker,
    val reminder: LimitReminder,
)

/** Storage keys for the per-limit dedupe markers. */
object LimitReminderKeys {
    const val SCHENGEN = "schengen"

    fun tax(countryCode: String): String = "tax:$countryCode"

    fun stayPermission(visaId: Long): String = "stay_permission:$visaId"
}

data class LimitReminderConfig(
    val taxYearStartMonth: Int = 1,
    val thresholds: StatusThresholds = StatusThresholds.Default,
)

interface LimitReminderStore {
    suspend fun marker(limitKey: String): LimitReminderMarker?
    suspend fun setMarker(limitKey: String, marker: LimitReminderMarker)
    suspend fun clearForLimit(limitKey: String)
    suspend fun clearAll()
}

/**
 * Pure scanner for limit reminders: Schengen 90/180, the 183-day rule of the current
 * country, and stay permissions counting down the current stay. Uses the same counts and
 * status-level points as Today. Each limit fires at most once per step; the marker is
 * reset when the warning lead changes, when the period rolls (tax year or current stay),
 * when the limit is no longer near, or when there is no current stay. A retroactive edit
 * that lowers a count below a previously sent step re-arms that step for a later rise.
 * A due step is returned as [PendingLimitReminder] and only recorded after the caller
 * confirms the post via [acknowledge].
 */
class ScanForLimitRemindersUseCase(
    private val stayRepository: CountryStayRepository,
    private val visaRepository: VisaRepository,
    private val observeCitizenships: ObserveCitizenships,
    private val store: LimitReminderStore,
    private val config: () -> LimitReminderConfig = { LimitReminderConfig() },
    private val clock: Clock = Clock.System,
    // Provider, not value: a captured zone would freeze day-boundary math in the
    // timezone the process started in.
    private val timeZone: () -> TimeZone = TimeZone.Companion::currentSystemDefault,
) {
    suspend operator fun invoke(): List<PendingLimitReminder> = scan()

    /**
     * Records the currently reached steps as already sent without notifying, so a restore
     * does not replay them. Used after restoring the database and settings.
     */
    suspend fun seedMarkers() {
        for (pending in scan()) acknowledge(pending)
    }

    private suspend fun scan(): List<PendingLimitReminder> {
        val now = clock.now()
        val today = now.toLocalDateTime(timeZone()).date
        val stays = stayRepository.getAll()
        val current = stays.firstOrNull { it.exitAt == null }
        if (current == null) {
            store.clearAll()
            return emptyList()
        }
        val currentConfig = config()
        val currentThresholds = currentConfig.thresholds
        val reminders = mutableListOf<PendingLimitReminder>()
        val country = current.countryCode

        val citizenships = observeCitizenships.current()
        if (!isSchengenExempt(citizenships) && country in SCHENGEN_COUNTRIES) {
            val used = calculateSchengenDays(stays, today, now, SCHENGEN_COUNTRIES)
            evaluate(
                reminderKind = LimitReminderKind.SCHENGEN,
                limitKey = LimitReminderKeys.SCHENGEN,
                periodKey = "rolling",
                countryCode = null,
                visaId = null,
                check = StatusCheck.Limit(LimitKind.SCHENGEN, SCHENGEN_THRESHOLD_DAYS, used),
                thresholds = currentThresholds,
            )?.let(reminders::add)
        }

        val taxWindow = taxYearWindow(today, currentConfig.taxYearStartMonth)
        val daysInCurrentCountry = calculateDaysInCountries(stays, taxWindow, now)[country] ?: 0
        evaluate(
            reminderKind = LimitReminderKind.TAX_183,
            limitKey = LimitReminderKeys.tax(country),
            periodKey = taxWindow.start.toString(),
            countryCode = country,
            visaId = null,
            check = StatusCheck.Limit(
                LimitKind.TAX,
                RESIDENCY_THRESHOLD_DAYS - 1,
                daysInCurrentCountry,
            ),
            thresholds = currentThresholds,
        )?.let(reminders::add)

        val stayPermissions = visaRepository.getAll()
            .filter { visa ->
                visa.isActiveFor(country, now) &&
                    visa.maxStayDays != null &&
                    visa.type.documentKind(visa.maxStayDays) == DocumentKind.STAY_PERMISSION
            }
            .sortedBy { it.id }
        val stayPeriodKey = "${current.id}:${current.entryAt.toEpochMilliseconds()}"
        val daysUsedOnStay = inclusiveStayDays(current, now)
        for (visa in stayPermissions) {
            val maxStayDays = visa.maxStayDays ?: continue
            evaluate(
                reminderKind = LimitReminderKind.STAY_PERMISSION,
                limitKey = LimitReminderKeys.stayPermission(visa.id),
                periodKey = stayPeriodKey,
                countryCode = country,
                visaId = visa.id,
                check = StatusCheck.Limit(LimitKind.STAY_PERMISSION, maxStayDays, daysUsedOnStay),
                thresholds = currentThresholds,
            )?.let(reminders::add)
        }
        return reminders
    }

    suspend fun acknowledge(pending: PendingLimitReminder) {
        store.setMarker(pending.limitKey, pending.marker)
    }

    private suspend fun evaluate(
        reminderKind: LimitReminderKind,
        limitKey: String,
        periodKey: String,
        countryCode: String?,
        visaId: Long?,
        check: StatusCheck.Limit,
        thresholds: StatusThresholds,
    ): PendingLimitReminder? {
        val steps = limitReminderSteps(check, thresholds)
        val warningLead = limitReminderWarningLead(check, thresholds)
        var marker = store.marker(limitKey)
        if (marker != null) {
            if (marker.periodKey != periodKey) {
                store.clearForLimit(limitKey)
                marker = null
            } else if (marker.warningLead != warningLead) {
                if (marker.stepKind == LimitReminderStepKind.WARNING) {
                    store.clearForLimit(limitKey)
                    marker = null
                } else {
                    marker = marker.copy(warningLead = warningLead)
                    store.setMarker(limitKey, marker)
                }
            }
        }
        val bucket = steps.lastOrNull { check.daysUsed >= it.atDaysUsed }
        if (bucket == null) {
            if (marker != null) store.clearForLimit(limitKey)
            return null
        }
        if (marker != null && marker.step >= bucket.atDaysUsed) {
            if (marker.step > bucket.atDaysUsed) {
                store.setMarker(
                    limitKey,
                    marker.copy(step = bucket.atDaysUsed, stepKind = bucket.kind),
                )
            }
            return null
        }
        val reachedLimitDays = if (check.kind == LimitKind.TAX) check.limitDays + 1 else check.limitDays
        return PendingLimitReminder(
            limitKey = limitKey,
            marker = LimitReminderMarker(
                step = bucket.atDaysUsed,
                stepKind = bucket.kind,
                warningLead = warningLead,
                periodKey = periodKey,
            ),
            reminder = LimitReminder(
                kind = reminderKind,
                countryCode = countryCode,
                visaId = visaId,
                limitDays = reachedLimitDays,
                daysUsed = check.daysUsed,
                daysLeft = check.limitDays - check.daysUsed,
                stepKind = bucket.kind,
            ),
        )
    }
}
