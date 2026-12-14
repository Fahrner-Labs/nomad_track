package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel

@Immutable
data class StatsUiState(
    val isLoading: Boolean = false,
    /** Structured period — the screen localises the label. */
    val period: StatsPeriod? = null,
    /** Recorded Days across the whole history (glossary); charts need 14. */
    val recordedDays: Int = 0,
    val totalDaysTracked: Int = 0,
    val countriesVisited: Int = 0,
    val borderCrossings: Int = 0,
    val longestStayDays: Int = 0,
    val countries: List<CountryStatUi> = emptyList(),
    /** Twelve months of the period, starting at the period's first month. */
    val daysByMonth: List<MonthStatUi> = emptyList(),
    /** Mean recorded days over the elapsed months, rounded. */
    val averageDaysByMonth: Int = 0,
    val currentOpenStayCountry: String? = null,
)

@Immutable
data class CountryStatUi(
    val countryCode: String,
    val countryName: String,
    val days: Int,
    val threshold: Int = THRESHOLD_DAYS,
    val level: StatusLevel = StatusLevel.NORMAL,
    /** The one figure allowed to draw the loud warning card on the screen. */
    val isLoud: Boolean = false,
) {
    val ratio: Float get() = (days.toFloat() / threshold).coerceIn(0f, 1f)

    companion object {
        const val THRESHOLD_DAYS = 183
    }
}

@Immutable
data class MonthStatUi(
    val month: Int,
    val days: Int,
)
