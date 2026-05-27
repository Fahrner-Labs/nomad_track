package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateDaysInCountries
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateSchengenDays
import com.fahrnerlabs.nomadtrack.domain.usecase.calendarYearWindow
import com.fahrnerlabs.nomadtrack.ui.model.CountryStatUi
import com.fahrnerlabs.nomadtrack.ui.model.SchengenUi
import com.fahrnerlabs.nomadtrack.ui.model.StatsUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class StatsViewModel(
    stayRepository: CountryStayRepository,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    val state: StateFlow<StatsUiState> = stayRepository.observeAll()
        .map { stays -> compute(stays) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = emptyState(clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).year),
        )

    private fun compute(stays: List<CountryStay>): StatsUiState {
        val now = clock.now()
        val tz = TimeZone.currentSystemDefault()
        val today = now.toLocalDateTime(tz).date
        val daysByCountry = calculateDaysInCountries(
            stays = stays,
            window = calendarYearWindow(today.year),
            timeZone = tz,
            now = now,
        )
        val schengenDays = calculateSchengenDays(stays, today, tz, now)
        val countries = daysByCountry.entries
            .sortedByDescending { it.value }
            .map { (code, days) ->
                CountryStatUi(
                    countryCode = code,
                    countryName = CountryCatalog.nameFor(code),
                    days = days,
                )
            }
        return StatsUiState(
            year = today.year,
            totalDaysTracked = daysByCountry.values.sum(),
            countriesVisited = daysByCountry.size,
            schengen = SchengenUi(daysInWindow = schengenDays),
            countries = countries,
        )
    }

    private fun emptyState(year: Int): StatsUiState = StatsUiState(
        year = year,
        totalDaysTracked = 0,
        countriesVisited = 0,
        schengen = SchengenUi(daysInWindow = 0),
        countries = emptyList(),
    )

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}
