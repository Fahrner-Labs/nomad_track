package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Pure scanner that decides which visa expiry notifications should fire now.
 *
 * Steps follow the status-level function for the visa's document kind: the day,
 * 7 days, the danger point and the warning point (tightest first). For each visa,
 * picks the smallest step whose threshold is ≥ days-until-expiry. Dedupes via
 * [VisaReminderStore]: each visa progresses through steps monotonically and we
 * fire at most once per step. If we first encounter a visa already inside a tight
 * step (e.g. 5 days left), we fire the 7-day step and skip the missed wider ones.
 *
 * The warning point comes from [thresholds]. When it changes, the stored marker
 * is discarded only if it was the old warning step, so the new warning step is
 * neither duplicated nor missed. A tighter step (7 days, danger, day) that has
 * already fired is kept and only the stored lead is updated. Store markers written
 * before the alignment (no stored warning lead) are mapped by their old 0/1/7/30
 * bucket value as long as the warning lead is still default; a legacy warning-step
 * marker resets when the lead is already custom, while a tighter legacy marker is
 * kept.
 *
 * The Android worker calls this and dispatches notifications for each returned
 * [ExpiryReminder].
 */
class ScanForExpiryRemindersUseCase(
    private val visaRepository: VisaRepository,
    private val store: VisaReminderStore,
    private val clock: Clock = Clock.System,
    // Provider, not value: this class is a Koin singleton, and a captured zone
    // would freeze day-boundary math in whatever timezone the process started
    // in — wrong for an app whose user changes zones routinely.
    private val timeZone: () -> TimeZone = TimeZone.Companion::currentSystemDefault,
    private val thresholds: () -> StatusThresholds = { StatusThresholds.Default },
    private val context: ExpiredDocumentContextLoaders = ExpiredDocumentContextLoaders(),
) {
    suspend operator fun invoke(): List<ExpiryReminder> = scan()

    /**
     * Records the currently reached buckets as already sent without notifying, so a
     * restore does not replay them.
     */
    suspend fun seedMarkers() {
        scan()
    }

    private suspend fun scan(): List<ExpiryReminder> {
        val now = clock.now()
        val zone = timeZone()
        val today = now.toLocalDateTime(zone).date
        val currentThresholds = thresholds()
        val visas = visaRepository.getAll()
        val expiredStates = expiredDocumentStates(
            today = today,
            now = now,
            currentStayCountryCode = context.openStayCountry(),
            plannedTrips = context.plannedTrips(),
            visas = visas,
            personalDocuments = context.personalDocuments(),
            tz = zone,
        )
        val reminders = mutableListOf<ExpiryReminder>()
        for (visa in visas) {
            val daysLeft = visa.daysRemaining(now, zone)
            if (daysLeft < -GRACE_PERIOD_DAYS) continue
            val ref = ExpiredDocumentRef(VisasDocumentSource.VISA, visa.id)
            if (expiredStates[ref]?.isQuiet == true) continue
            val kind = visa.type.documentKind(visa.maxStayDays)
            val warningDays = expiryWarningDays(kind, currentThresholds)
            val steps = expiryReminderSteps(kind, currentThresholds)
            var lastFired = store.lastFiredBucket(visa.id)
            if (lastFired != null) {
                val storedLead = store.lastFiredWarningLead(visa.id)
                if (storedLead != warningDays) {
                    if (isStaleWarningMarker(kind, lastFired, storedLead, warningDays)) {
                        store.clearForVisa(visa.id)
                        lastFired = null
                    } else {
                        store.setLastFiredWarningLead(visa.id, warningDays)
                    }
                }
            }
            val bucket = steps.firstOrNull { daysLeft <= it } ?: continue
            if (lastFired != null && lastFired <= bucket) continue
            reminders += ExpiryReminder(
                visaId = visa.id,
                countryCode = visa.countryCode,
                daysUntilExpiry = daysLeft.coerceAtLeast(0),
            )
            store.setLastFiredBucket(visa.id, bucket)
            store.setLastFiredWarningLead(visa.id, warningDays)
        }
        return reminders
    }

    private fun isStaleWarningMarker(
        kind: DocumentKind,
        lastFired: Int,
        storedLead: Int?,
        warningDays: Int,
    ): Boolean {
        if (storedLead != null) return lastFired == storedLead
        val defaultWarningDays = expiryWarningDays(kind, StatusThresholds.Default)
        return warningDays != defaultWarningDays && lastFired == defaultWarningDays
    }

    companion object {
        private const val GRACE_PERIOD_DAYS = 1
    }
}

data class ExpiryReminder(
    val visaId: Long,
    val countryCode: String,
    val daysUntilExpiry: Int,
)

/**
 * Persists "last fired bucket" per visa so we don't re-notify the same threshold.
 * The store is cleared per-visa when the user saves an edit (since validUntil may
 * have moved) or deletes the visa.
 */
interface VisaReminderStore {
    suspend fun lastFiredBucket(visaId: Long): Int?
    suspend fun setLastFiredBucket(visaId: Long, bucket: Int)
    suspend fun lastFiredWarningLead(visaId: Long): Int?
    suspend fun setLastFiredWarningLead(visaId: Long, warningLead: Int)
    suspend fun clearForVisa(visaId: Long)
    suspend fun clearAll()
}
