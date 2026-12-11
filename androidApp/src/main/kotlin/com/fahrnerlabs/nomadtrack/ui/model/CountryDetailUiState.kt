package com.fahrnerlabs.nomadtrack.ui.model

import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.usecase.ResidencyProjection
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import androidx.compose.runtime.Immutable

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
    val isSchengen: Boolean = false,
    /** Days in the trailing 180-day window across all Schengen countries — only
     *  meaningful when [isSchengen] is true. */
    val schengenDaysInWindow: Int? = null,
    /** Day-millis (UTC) when the user could next re-enter Schengen with full
     *  90-day allowance, or null when they already have headroom today. */
    val schengenNextFullAllowanceEpochMs: Long? = null,
    val activeVisa: CountryVisaSummaryUi? = null,
    val pastVisas: List<CountryVisaSummaryUi> = emptyList(),
    val stays: List<RecentStayUi> = emptyList(),
    val evidenceCount: Int = 0,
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
