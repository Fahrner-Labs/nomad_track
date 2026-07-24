package com.fahrnerlabs.nomadtrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateDaysInCountries
import com.fahrnerlabs.nomadtrack.domain.usecase.taxYearLabel
import com.fahrnerlabs.nomadtrack.domain.usecase.taxYearWindow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class MapViewModel(
    stayRepository: CountryStayRepository,
    userPreferences: UserPreferences,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val _window = MutableStateFlow(MapWindow.TaxYear)
    val window: StateFlow<MapWindow> = _window.asStateFlow()

    fun setWindow(w: MapWindow) {
        _window.value = w
    }

    val state: StateFlow<MapState> = combine(
        stayRepository.observeAll(),
        userPreferences.taxYearStartMonth,
        _window,
    ) { stays, taxYearStartMonth, window ->
        val now = clock.now()
        val tz = TimeZone.currentSystemDefault()
        val today = now.toLocalDateTime(tz).date
        val periodLabel: String
        val range: ClosedRange<LocalDate> = when (window) {
            MapWindow.ThisYear -> {
                periodLabel = "${today.year}"
                LocalDate(today.year, 1, 1)..LocalDate(today.year, 12, 31)
            }
            MapWindow.TaxYear -> {
                val taxWindow = taxYearWindow(today, taxYearStartMonth)
                periodLabel = taxYearLabel(taxWindow, taxYearStartMonth)
                taxWindow
            }
            MapWindow.AllTime -> {
                periodLabel = "all time"
                LocalDate.fromEpochDays(0)..LocalDate(today.year + 1, 12, 31)
            }
        }
        val daysByCountry = calculateDaysInCountries(stays, range, tz, now)
        MapState(
            daysByCountry = daysByCountry,
            window = window,
            periodLabel = periodLabel,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = MapState(),
    )

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}

enum class MapWindow {
    ThisYear, TaxYear, AllTime;

    val label: String get() = when (this) {
        ThisYear -> "This year"
        TaxYear -> "Tax year"
        AllTime -> "All time"
    }
}

data class MapState(
    val daysByCountry: Map<String, Int> = emptyMap(),
    val window: MapWindow = MapWindow.TaxYear,
    val periodLabel: String = "",
)
