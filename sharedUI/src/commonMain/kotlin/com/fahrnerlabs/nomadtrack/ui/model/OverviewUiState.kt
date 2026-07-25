package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.ui.util.MS_PER_DAY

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
)

@Immutable
data class BackupStatusUi(
    val label: String,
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
    val windowLabel: String,
    /** Pre-formatted projection sublabel, e.g. "Projected 183 d: 12 Aug" or
     *  "Won't reach 183 d in 2026". Null when the user has no presence to
     *  project from or is already over the threshold. */
    val projectionLabel: String? = null,
) {
    val ratio: Float get() = (daysInWindow.toFloat() / threshold).coerceIn(0f, 1f)

    companion object {
        const val THRESHOLD_DAYS = 183
    }
}

@Immutable
data class SchengenUi(
    val daysInWindow: Int,
    val threshold: Int = THRESHOLD_DAYS,
    val windowLabel: String = "Rolling 180-day window",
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
    private val now = 1_716_700_000_000L

    val state = OverviewUiState(
        currentStay = CurrentStayUi(
            countryCode = "DE",
            countryName = "Germany",
            cityLabel = "Berlin",
            sinceEpochMs = now - 12 * MS_PER_DAY,
            daysInCountry = 12,
            lastPingEpochMs = now - 3 * 60_000L,
        ),
        rule183 = Rule183Ui(
            countryCode = "DE",
            daysInWindow = 42,
            windowLabel = "DE · tax year 2026",
        ),
        schengen = SchengenUi(
            daysInWindow = 28,
        ),
        recentStays = listOf(
            RecentStayUi(1, "FR", "France", now - 24 * MS_PER_DAY, now - 12 * MS_PER_DAY, 12, StayConfidence.HIGH),
            RecentStayUi(2, "IT", "Italy", now - 36 * MS_PER_DAY, now - 24 * MS_PER_DAY, 12, StayConfidence.MEDIUM),
            RecentStayUi(3, "ES", "Spain", now - 51 * MS_PER_DAY, now - 36 * MS_PER_DAY, 15, StayConfidence.LOW),
            RecentStayUi(4, "PT", "Portugal", now - 72 * MS_PER_DAY, now - 51 * MS_PER_DAY, 21, StayConfidence.HIGH),
            RecentStayUi(5, "MA", "Morocco", now - 87 * MS_PER_DAY, now - 72 * MS_PER_DAY, 15, StayConfidence.MEDIUM),
        ),
    )
}
