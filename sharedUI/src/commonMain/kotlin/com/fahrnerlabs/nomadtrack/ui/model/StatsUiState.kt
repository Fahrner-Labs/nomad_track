package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable
import com.fahrnerlabs.nomadtrack.domain.usecase.ResidencyProjection
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod

@Immutable
data class StatsUiState(
    /** Structured period — the screen localises the label. Null while loading. */
    val period: StatsPeriod?,
    val totalDaysTracked: Int,
    val countriesVisited: Int,
    val schengen: SchengenUi,
    val schengenApplies: Boolean = true,
    val countries: List<CountryStatUi>,
)

@Immutable
data class CountryStatUi(
    val countryCode: String,
    val countryName: String,
    val days: Int,
    val threshold: Int = THRESHOLD_DAYS,
    /** Structured forward projection for this country's 183-day rule within the
     *  current tax-year window — the screen localises the sublabel. */
    val projection: ResidencyProjection? = null,
) {
    val ratio: Float get() = (days.toFloat() / threshold).coerceIn(0f, 1f)

    companion object {
        const val THRESHOLD_DAYS = 183
    }
}
