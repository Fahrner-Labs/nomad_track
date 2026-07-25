package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable

@Immutable
data class StatsUiState(
    val periodLabel: String,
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
    /** Pre-formatted forward projection sublabel for this country's 183-day rule
     *  within the current tax-year window. Null when the user has no presence to
     *  project from or is already over. */
    val projectionLabel: String? = null,
) {
    val ratio: Float get() = (days.toFloat() / threshold).coerceIn(0f, 1f)

    companion object {
        const val THRESHOLD_DAYS = 183
    }
}
