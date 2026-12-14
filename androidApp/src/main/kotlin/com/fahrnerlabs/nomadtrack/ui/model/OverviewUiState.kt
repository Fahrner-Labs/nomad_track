package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.usecase.NoSchengenForecastReason
import com.fahrnerlabs.nomadtrack.domain.usecase.ResidencyProjection
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayDocumentKind
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayLimitKind
import com.fahrnerlabs.nomadtrack.ui.util.MS_PER_DAY
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

@Immutable
data class OverviewUiState(
    val currentStay: CurrentStayUi?,
    val recentStays: List<RecentStayUi> = emptyList(),
    val visaPrompt: VisaPromptUi? = null,
    val pendingStay: PendingStayUi? = null,
    val gaps: List<GapUi> = emptyList(),
    val coveredDayMillisUtc: Set<Long> = emptySet(),
    val backupStatus: BackupStatusUi? = null,
    val weakDaysCount: Int = 0,
    val weakDaysLookbackDays: Int = WEAK_DAYS_LOOKBACK_DAYS,
    /**
     * True only for the initial placeholder value, before the DB flows have
     * emitted. Lets the screen show a skeleton instead of the "waiting for the
     * first ping" empty state during the brief load after launch/onboarding —
     * an empty flash reads as data loss on a proof-of-residence app.
     */
    val isLoading: Boolean = false,
    val isTrackingEnabled: Boolean = true,
    val recordedDays: Int = 0,
    val todayLimits: TodayLimitsUi? = null,
    val daysByCountry: List<CountryDaysUi> = emptyList(),
    val period: StatsPeriod? = null,
    val documents: List<DocumentCardUi> = emptyList(),
) {
    companion object {
        const val WEAK_DAYS_LOOKBACK_DAYS = 90
    }
}

@Immutable
data class TodayLimitsUi(
    val hero: TodayItemUi,
    val others: List<TodayItemUi> = emptyList(),
    val allClear: Boolean = false,
)

@Immutable
sealed interface TodayItemUi {
    val level: StatusLevel

    data class Limit(
        val kind: TodayLimitKind,
        override val level: StatusLevel,
        val limitDays: Int,
        val daysUsed: Int,
        val daysLeft: Int,
        val countryCode: String? = null,
        val countryName: String? = null,
        val visaId: Long? = null,
        val entryEpochMs: Long? = null,
        val chart: TodayChartUi? = null,
        val forecast: TodayForecastUi? = null,
    ) : TodayItemUi

    data class Document(
        val kind: TodayDocumentKind,
        val id: Long,
        override val level: StatusLevel,
        val daysLeft: Int,
        val countryCode: String,
        val countryName: String,
        val documentType: PersonalDocumentType? = null,
        val validUntilEpochMs: Long? = null,
    ) : TodayItemUi
}

@Immutable
data class TodayChartUi(
    val points: List<TodayChartPointUi>,
    val limit: Int,
    val windowStart: LocalDate,
    val windowEnd: LocalDate,
    val today: LocalDate,
    /** The Schengen forecast line, from today to the expected limit day; empty when no forecast. */
    val forecastPoints: List<TodayChartPointUi> = emptyList(),
)

/** The Schengen forecast shown on Today; never part of the recorded counts or the status level. */
@Immutable
sealed interface TodayForecastUi {
    data class Estimate(
        val limitDate: LocalDate,
        val straightLineDate: LocalDate,
        val today: LocalDate,
    ) : TodayForecastUi

    data class Unavailable(
        val reason: NoSchengenForecastReason,
        val recordedDays: Int,
    ) : TodayForecastUi
}

@Immutable
data class TodayChartPointUi(
    val date: LocalDate,
    val count: Int,
)

@Immutable
data class CountryDaysUi(
    val countryCode: String,
    val countryName: String,
    val days: Int,
)

@Immutable
data class DocumentCardUi(
    val id: Long,
    val type: PersonalDocumentType,
    val countryCode: String,
    val countryName: String,
    val validUntilEpochMs: Long?,
    val daysRemaining: Int?,
    val isExpired: Boolean,
)

@Immutable
data class BackupStatusUi(
    /** Whole days since the last backup; null when the user never backed up. */
    val ageDays: Int?,
    val severity: BackupSeverity,
)

enum class BackupSeverity { FRESH, AGING, STALE, NEVER }

@Immutable
data class GapUi(
    val startEpochMs: Long,
    val endEpochMs: Long,
    val dayCount: Int,
)

@Immutable
data class PendingStayUi(
    val countryCode: String,
    val countryName: String,
    val pingCount: Int,
    val minPings: Int,
    val elapsedMs: Long,
    val minDurationMs: Long,
)

@Immutable
data class VisaPromptUi(
    val countryCode: String,
    val countryName: String,
)

@Immutable
data class CurrentStayUi(
    val countryCode: String,
    val countryName: String,
    val cityLabel: String?,
    val sinceEpochMs: Long,
    val daysInCountry: Int,
    val lastPingEpochMs: Long?,
)

@Immutable
data class Rule183Ui(
    val countryCode: String,
    val daysInWindow: Int,
    val threshold: Int = THRESHOLD_DAYS,
    /** Structured window descriptor — the screen localises it at composition. */
    val window: Rule183WindowUi = Rule183WindowUi.Empty,
    /** Structured 183-day projection. Null when there's no presence to project
     *  from; the screen hides the AlreadyOver/NoData arms itself. */
    val projection: ResidencyProjection? = null,
) {
    val ratio: Float get() = (daysInWindow.toFloat() / threshold).coerceIn(0f, 1f)

    companion object {
        const val THRESHOLD_DAYS = 183
    }
}

/** What the 183-day card's window caption describes. */
@Immutable
sealed interface Rule183WindowUi {
    /** "DE · home · 2026"-style descriptor, formatted by the screen. */
    data class Country(
        val countryCode: String,
        val isHome: Boolean,
        val period: StatsPeriod,
    ) : Rule183WindowUi

    /** No current stay and no home country configured — prompt to set one. */
    data object NoHomeCountry : Rule183WindowUi

    /** Initial/loading state — render a placeholder. */
    data object Empty : Rule183WindowUi
}

@Immutable
data class SchengenUi(
    val daysInWindow: Int,
    val threshold: Int = THRESHOLD_DAYS,
    /** Earliest day for a re-entry that gets the full 90-day allowance, or
     *  null when full headroom is already available today. */
    val nextFullAllowanceEpochMs: Long? = null,
) {
    val ratio: Float get() = (daysInWindow.toFloat() / threshold).coerceIn(0f, 1f)

    companion object {
        const val THRESHOLD_DAYS = 90
    }
}

@Immutable
data class RecentStayUi(
    val id: Long,
    val countryCode: String,
    val countryName: String,
    val entryEpochMs: Long,
    val exitEpochMs: Long?,
    val durationDays: Int,
    val confidence: StayConfidence = StayConfidence.MEDIUM,
)

object OverviewSampleData {
    private const val NOW_EPOCH_MS = 1_716_700_000_000L

    /** Fixed "today" for the sample, so previews and screenshot goldens never drift. */
    val now: Instant = Instant.fromEpochMilliseconds(NOW_EPOCH_MS)

    val clock: Clock = object : Clock {
        override fun now(): Instant = now
    }

    private val today: LocalDate = now.toLocalDateTime(TimeZone.UTC).date

    private val recentStays = listOf(
        RecentStayUi(1, "FR", "France", NOW_EPOCH_MS - 24 * MS_PER_DAY, NOW_EPOCH_MS - 12 * MS_PER_DAY, 12, StayConfidence.HIGH),
        RecentStayUi(2, "IT", "Italy", NOW_EPOCH_MS - 36 * MS_PER_DAY, NOW_EPOCH_MS - 24 * MS_PER_DAY, 12, StayConfidence.MEDIUM),
        RecentStayUi(3, "ES", "Spain", NOW_EPOCH_MS - 51 * MS_PER_DAY, NOW_EPOCH_MS - 36 * MS_PER_DAY, 15, StayConfidence.LOW),
        RecentStayUi(4, "PT", "Portugal", NOW_EPOCH_MS - 72 * MS_PER_DAY, NOW_EPOCH_MS - 51 * MS_PER_DAY, 21, StayConfidence.HIGH),
        RecentStayUi(5, "MA", "Morocco", NOW_EPOCH_MS - 87 * MS_PER_DAY, NOW_EPOCH_MS - 72 * MS_PER_DAY, 15, StayConfidence.MEDIUM),
    )

    private val documents = listOf(
        DocumentCardUi(1, PersonalDocumentType.PASSPORT, "DE", "Germany", NOW_EPOCH_MS + 900 * MS_PER_DAY, 900, false),
        DocumentCardUi(2, PersonalDocumentType.RESIDENCE_PERMIT, "PT", "Portugal", NOW_EPOCH_MS + 700 * MS_PER_DAY, 700, false),
    )

    val insideState = OverviewUiState(
        currentStay = CurrentStayUi(
            countryCode = "DE",
            countryName = "Germany",
            cityLabel = "Berlin",
            sinceEpochMs = NOW_EPOCH_MS - 12 * MS_PER_DAY,
            daysInCountry = 13,
            lastPingEpochMs = NOW_EPOCH_MS - 3 * 60_000L,
        ),
        recentStays = recentStays,
        recordedDays = 106,
        period = StatsPeriod.CalendarYear(today.year),
        daysByCountry = listOf(
            CountryDaysUi("DE", "Germany", 142),
            CountryDaysUi("PT", "Portugal", 58),
            CountryDaysUi("ES", "Spain", 41),
            CountryDaysUi("IT", "Italy", 33),
        ),
        todayLimits = TodayLimitsUi(
            hero = TodayItemUi.Limit(
                kind = TodayLimitKind.SCHENGEN,
                level = StatusLevel.WARNING,
                limitDays = 90,
                daysUsed = 78,
                daysLeft = 12,
                chart = schengenChart(
                    today,
                    endCount = 78,
                    forecastPoints = forecastWindowPoints(today, used = 78, limitOffset = 28),
                ),
                forecast = TodayForecastUi.Estimate(
                    limitDate = today.plus(28, DateTimeUnit.DAY),
                    straightLineDate = today.plus(12, DateTimeUnit.DAY),
                    today = today,
                ),
            ),
            others = listOf(
                TodayItemUi.Limit(
                    kind = TodayLimitKind.RULE_183,
                    level = StatusLevel.WARNING,
                    limitDays = 183,
                    daysUsed = 150,
                    daysLeft = 32,
                    countryCode = "DE",
                    countryName = "Germany",
                    chart = rule183Chart(today, endCount = 150),
                ),
            ),
        ),
        documents = documents,
    )

    val outsideState = OverviewUiState(
        currentStay = CurrentStayUi(
            countryCode = "TH",
            countryName = "Thailand",
            cityLabel = "Bangkok",
            sinceEpochMs = NOW_EPOCH_MS - 24 * MS_PER_DAY,
            daysInCountry = 25,
            lastPingEpochMs = NOW_EPOCH_MS - 5 * 60_000L,
        ),
        recentStays = listOf(
            RecentStayUi(1, "DE", "Germany", NOW_EPOCH_MS - 70 * MS_PER_DAY, NOW_EPOCH_MS - 24 * MS_PER_DAY, 47, StayConfidence.HIGH),
            RecentStayUi(2, "PT", "Portugal", NOW_EPOCH_MS - 92 * MS_PER_DAY, NOW_EPOCH_MS - 70 * MS_PER_DAY, 23, StayConfidence.HIGH),
        ),
        recordedDays = 87,
        period = StatsPeriod.CalendarYear(today.year),
        daysByCountry = listOf(
            CountryDaysUi("DE", "Germany", 47),
            CountryDaysUi("TH", "Thailand", 25),
            CountryDaysUi("PT", "Portugal", 22),
            CountryDaysUi("ES", "Spain", 16),
        ),
        todayLimits = TodayLimitsUi(
            hero = TodayItemUi.Limit(
                kind = TodayLimitKind.STAY_PERMISSION,
                level = StatusLevel.WARNING,
                limitDays = 30,
                daysUsed = 25,
                daysLeft = 5,
                countryCode = "TH",
                countryName = "Thailand",
                visaId = 1,
                entryEpochMs = NOW_EPOCH_MS - 24 * MS_PER_DAY,
            ),
            others = listOf(
                TodayItemUi.Limit(
                    kind = TodayLimitKind.RULE_183,
                    level = StatusLevel.NORMAL,
                    limitDays = 183,
                    daysUsed = 41,
                    daysLeft = 141,
                    countryCode = "TH",
                    countryName = "Thailand",
                    chart = rule183Chart(today, endCount = 41),
                ),
            ),
        ),
        documents = documents,
    )

    val clearState = OverviewUiState(
        currentStay = CurrentStayUi(
            countryCode = "DE",
            countryName = "Germany",
            cityLabel = "Berlin",
            sinceEpochMs = NOW_EPOCH_MS - 12 * MS_PER_DAY,
            daysInCountry = 13,
            lastPingEpochMs = NOW_EPOCH_MS - 3 * 60_000L,
        ),
        recentStays = recentStays,
        recordedDays = 106,
        period = StatsPeriod.CalendarYear(today.year),
        daysByCountry = listOf(
            CountryDaysUi("DE", "Germany", 142),
            CountryDaysUi("PT", "Portugal", 58),
            CountryDaysUi("ES", "Spain", 41),
            CountryDaysUi("IT", "Italy", 33),
        ),
        todayLimits = TodayLimitsUi(
            hero = TodayItemUi.Limit(
                kind = TodayLimitKind.SCHENGEN,
                level = StatusLevel.NORMAL,
                limitDays = 90,
                daysUsed = 41,
                daysLeft = 49,
                chart = schengenChart(today, endCount = 41),
                forecast = TodayForecastUi.Unavailable(
                    reason = NoSchengenForecastReason.NOT_WITHIN_HORIZON,
                    recordedDays = 106,
                ),
            ),
            others = listOf(
                TodayItemUi.Limit(
                    kind = TodayLimitKind.RULE_183,
                    level = StatusLevel.NORMAL,
                    limitDays = 183,
                    daysUsed = 80,
                    daysLeft = 102,
                    countryCode = "DE",
                    countryName = "Germany",
                    chart = rule183Chart(today, endCount = 80),
                ),
            ),
            allClear = true,
        ),
        documents = documents,
    )

    val forecastSimpleState = clearState.copy(
        todayLimits = clearState.todayLimits!!.copy(
            hero = TodayItemUi.Limit(
                kind = TodayLimitKind.SCHENGEN,
                level = StatusLevel.NORMAL,
                limitDays = 90,
                daysUsed = 50,
                daysLeft = 40,
                chart = schengenChart(
                    today,
                    endCount = 50,
                    forecastPoints = forecastStraightPoints(today, used = 50, limitOffset = 40),
                ),
                forecast = TodayForecastUi.Estimate(
                    limitDate = today.plus(40, DateTimeUnit.DAY),
                    straightLineDate = today.plus(40, DateTimeUnit.DAY),
                    today = today,
                ),
            ),
        ),
    )

    val forecastLimitReachedState = insideState.copy(
        todayLimits = insideState.todayLimits!!.copy(
            hero = TodayItemUi.Limit(
                kind = TodayLimitKind.SCHENGEN,
                level = StatusLevel.DANGER,
                limitDays = 90,
                daysUsed = 90,
                daysLeft = 0,
                chart = schengenChart(today, endCount = 90),
                forecast = TodayForecastUi.Unavailable(
                    reason = NoSchengenForecastReason.LIMIT_ALREADY_REACHED,
                    recordedDays = 106,
                ),
            ),
        ),
    )

    val littleDataState = OverviewUiState(
        currentStay = CurrentStayUi(
            countryCode = "DE",
            countryName = "Germany",
            cityLabel = "Berlin",
            sinceEpochMs = NOW_EPOCH_MS - 8 * MS_PER_DAY,
            daysInCountry = 9,
            lastPingEpochMs = NOW_EPOCH_MS - 3 * 60_000L,
        ),
        recordedDays = 9,
        period = StatsPeriod.CalendarYear(today.year),
        daysByCountry = listOf(CountryDaysUi("DE", "Germany", 9)),
        todayLimits = TodayLimitsUi(
            hero = TodayItemUi.Limit(
                kind = TodayLimitKind.SCHENGEN,
                level = StatusLevel.NORMAL,
                limitDays = 90,
                daysUsed = 9,
                daysLeft = 81,
                forecast = TodayForecastUi.Unavailable(
                    reason = NoSchengenForecastReason.TOO_FEW_RECORDED_DAYS,
                    recordedDays = 9,
                ),
            ),
            others = listOf(
                TodayItemUi.Limit(
                    kind = TodayLimitKind.RULE_183,
                    level = StatusLevel.NORMAL,
                    limitDays = 183,
                    daysUsed = 9,
                    daysLeft = 173,
                    countryCode = "DE",
                    countryName = "Germany",
                ),
            ),
            allClear = true,
        ),
        documents = listOf(
            DocumentCardUi(1, PersonalDocumentType.PASSPORT, "DE", "Germany", NOW_EPOCH_MS + 900 * MS_PER_DAY, 900, false),
        ),
    )

    val emptyState = OverviewUiState(
        currentStay = null,
        recentStays = emptyList(),
        recordedDays = 0,
        isTrackingEnabled = true,
    )

    val loadingState = OverviewUiState(
        currentStay = null,
        isLoading = true,
    )

    val state: OverviewUiState get() = insideState

    private fun schengenChart(
        today: LocalDate,
        endCount: Int,
        forecastPoints: List<TodayChartPointUi> = emptyList(),
    ): TodayChartUi {
        val start = today.minus(89, DateTimeUnit.DAY)
        val points = (0..89).map { offset ->
            val date = start.plus(offset, DateTimeUnit.DAY)
            val progress = offset.toFloat() / 89f
            TodayChartPointUi(date, (endCount * progress).toInt())
        }
        return TodayChartUi(
            points = points,
            limit = 90,
            windowStart = start,
            windowEnd = today.plus(60, DateTimeUnit.DAY),
            today = today,
            forecastPoints = forecastPoints,
        )
    }

    /** The DESIGN.md sample shape: 78 used, 87 on day 9, flat until old days leave, 90 on day 28. */
    private fun forecastWindowPoints(today: LocalDate, used: Int, limitOffset: Int): List<TodayChartPointUi> =
        (0..limitOffset).map { offset ->
            val count = when {
                offset <= 9 -> used + offset
                offset <= limitOffset - 3 -> used + 9
                else -> used + 9 + (offset - (limitOffset - 3))
            }
            TodayChartPointUi(today.plus(offset, DateTimeUnit.DAY), count)
        }

    private fun forecastStraightPoints(today: LocalDate, used: Int, limitOffset: Int): List<TodayChartPointUi> =
        (0..limitOffset).map { offset ->
            TodayChartPointUi(today.plus(offset, DateTimeUnit.DAY), used + offset)
        }

    private fun rule183Chart(today: LocalDate, endCount: Int): TodayChartUi {
        val start = LocalDate(today.year, 1, 1)
        val end = LocalDate(today.year, 12, 31)
        val daySpan = (today.toEpochDays() - start.toEpochDays()).coerceAtLeast(1)
        val points = (0..daySpan).map { offset ->
            val date = start.plus(offset, DateTimeUnit.DAY)
            val progress = offset.toFloat() / daySpan.toFloat()
            TodayChartPointUi(date, (endCount * progress).toInt())
        }
        return TodayChartUi(
            points = points,
            limit = 183,
            windowStart = start,
            windowEnd = end,
            today = today,
        )
    }
}
