package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.usecase.ResidencyProjection
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.ui.util.MS_PER_DAY
import kotlin.time.Clock
import kotlin.time.Instant

@Immutable
data class OverviewUiState(
    val currentStay: CurrentStayUi?,
    val rule183: Rule183Ui,
    val schengen: SchengenUi,
    val recentStays: List<RecentStayUi>,
    val visaPrompt: VisaPromptUi? = null,
    val pendingStay: PendingStayUi? = null,
    val gaps: List<GapUi> = emptyList(),
    val coveredDayMillisUtc: Set<Long> = emptySet(),
    val backupStatus: BackupStatusUi? = null,
    val weakDaysCount: Int = 0,
    val weakDaysLookbackDays: Int = WEAK_DAYS_LOOKBACK_DAYS,
    val expiringVisa: ExpiringVisaUi? = null,
    /** False for EU/EEA/CH citizens — the 90/180 rule is a category error for them. */
    val schengenApplies: Boolean = true,
    /**
     * True only for the initial placeholder value, before the DB flows have
     * emitted. Lets the screen show a skeleton instead of the "waiting for the
     * first ping" empty state during the brief load after launch/onboarding —
     * an empty flash reads as data loss on a proof-of-residence app.
     */
    val isLoading: Boolean = false,
) {
    companion object {
        const val WEAK_DAYS_LOOKBACK_DAYS = 90
    }
}

/**
 * The most urgent visa expiring within the warning window (review §6.3.1 —
 * expiry previously surfaced only as a tab badge and a notification).
 * [moreCount] = additional visas also inside the window.
 */
@Immutable
data class ExpiringVisaUi(
    val visaId: Long,
    val countryName: String,
    val daysRemaining: Int,
    val moreCount: Int,
    val level: StatusLevel,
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

    val state = OverviewUiState(
        currentStay = CurrentStayUi(
            countryCode = "DE",
            countryName = "Germany",
            cityLabel = "Berlin",
            sinceEpochMs = NOW_EPOCH_MS - 12 * MS_PER_DAY,
            daysInCountry = 12,
            lastPingEpochMs = NOW_EPOCH_MS - 3 * 60_000L,
        ),
        rule183 = Rule183Ui(
            countryCode = "DE",
            daysInWindow = 42,
            window = Rule183WindowUi.Country(
                countryCode = "DE",
                isHome = false,
                period = StatsPeriod.CalendarYear(2024),
            ),
        ),
        schengen = SchengenUi(
            daysInWindow = 28,
        ),
        recentStays = listOf(
            RecentStayUi(1, "FR", "France", NOW_EPOCH_MS - 24 * MS_PER_DAY, NOW_EPOCH_MS - 12 * MS_PER_DAY, 12, StayConfidence.HIGH),
            RecentStayUi(2, "IT", "Italy", NOW_EPOCH_MS - 36 * MS_PER_DAY, NOW_EPOCH_MS - 24 * MS_PER_DAY, 12, StayConfidence.MEDIUM),
            RecentStayUi(3, "ES", "Spain", NOW_EPOCH_MS - 51 * MS_PER_DAY, NOW_EPOCH_MS - 36 * MS_PER_DAY, 15, StayConfidence.LOW),
            RecentStayUi(4, "PT", "Portugal", NOW_EPOCH_MS - 72 * MS_PER_DAY, NOW_EPOCH_MS - 51 * MS_PER_DAY, 21, StayConfidence.HIGH),
            RecentStayUi(5, "MA", "Morocco", NOW_EPOCH_MS - 87 * MS_PER_DAY, NOW_EPOCH_MS - 72 * MS_PER_DAY, 15, StayConfidence.MEDIUM),
        ),
    )
}
