package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.usecase.ResidencyProjection
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.StayDateChange

@Immutable
data class CountryDetailUiState(
    val citizenships: Set<String> = emptySet(),
    val countryCode: String,
    val countryName: String,
    val daysThisPeriod: Int = 0,
    val daysLifetime: Int = 0,
    /** Structured period — the screen localises the label. Null while loading. */
    val period: StatsPeriod? = null,
    /** Structured 183-day projection — the screen localises the sublabel. */
    val projection: ResidencyProjection? = null,
    /** Status level of the 183-day tax-type limit, capped at Warning. */
    val limitStatus: StatusLevel = StatusLevel.NORMAL,
    /** Cumulative days-counted chart; null before 14 recorded days and while loading. */
    val chart: TodayChartUi? = null,
    val recordedDays: Int = 0,
    val isSchengen: Boolean = false,
    /** Days in the trailing 180-day window across all Schengen countries — only
     *  meaningful when [isSchengen] is true. */
    val schengenDaysInWindow: Int? = null,
    /** Day-millis (UTC) when the user could next re-enter Schengen with full
     *  90-day allowance, or null when they already have headroom today. */
    val schengenNextFullAllowanceEpochMs: Long? = null,
    val activeVisa: CountryVisaSummaryUi? = null,
    val pastVisas: List<CountryVisaSummaryUi> = emptyList(),
    val stays: List<CountryDetailStayUi> = emptyList(),
    val evidenceCount: Int = 0,
    /** True only for the initial placeholder value, before the DB flows emit. */
    val isLoading: Boolean = true,
) {
    val isEmpty: Boolean
        get() = !isLoading &&
            stays.isEmpty() &&
            activeVisa == null &&
            pastVisas.isEmpty() &&
            evidenceCount == 0
}

@Immutable
data class CountryDetailStayUi(
    val id: Long,
    val entryEpochMs: Long,
    val exitEpochMs: Long?,
    val durationDays: Int,
    val confidence: StayConfidence,
    val changes: List<StayDateChange> = emptyList(),
    val isEdited: Boolean = false,
)

@Immutable
data class CountryVisaSummaryUi(
    val id: Long,
    val type: VisaType,
    val isSchengenScope: Boolean,
    val validFromEpochMs: Long,
    val validUntilEpochMs: Long,
    val isActiveNow: Boolean,
    val daysRemaining: Int,
)
