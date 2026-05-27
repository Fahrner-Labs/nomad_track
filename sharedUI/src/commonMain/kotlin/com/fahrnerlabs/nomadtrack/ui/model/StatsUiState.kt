package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable

@Immutable
data class StatsUiState(
    val periodLabel: String,
    val totalDaysTracked: Int,
    val countriesVisited: Int,
    val schengen: SchengenUi,
    val countries: List<CountryStatUi>,
)

@Immutable
data class CountryStatUi(
    val countryCode: String,
    val countryName: String,
    val days: Int,
    val threshold: Int = THRESHOLD_DAYS,
) {
    val ratio: Float get() = (days.toFloat() / threshold).coerceIn(0f, 1f)

    companion object {
        const val THRESHOLD_DAYS = 183
    }
}
