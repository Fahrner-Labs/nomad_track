package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.isSchengenExempt
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.computePeriodStats
import com.fahrnerlabs.nomadtrack.domain.usecase.projectResidencyThreshold
import kotlinx.datetime.atStartOfDayIn
import com.fahrnerlabs.nomadtrack.ui.model.CountryStatUi
import com.fahrnerlabs.nomadtrack.ui.model.SchengenUi
import com.fahrnerlabs.nomadtrack.ui.model.StatsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class StatsViewModel(
    stayRepository: CountryStayRepository,
    userPreferences: UserPreferences,
    observeCitizenships: ObserveCitizenships,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    val state: StateFlow<StatsUiState> = combine(
        stayRepository.observeAll(),
        userPreferences.taxYearStartMonth,
        userPreferences.useSimplifiedProjection,
        observeCitizenships(),
    ) { stays, taxYearStartMonth, simplified, citizenships ->
        compute(stays, taxYearStartMonth, citizenships = citizenships, simplified = simplified)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = emptyState(),
        )

    private fun compute(
        stays: List<CountryStay>,
        taxYearStartMonth: Int,
        citizenships: Set<String> = emptySet(),
        simplified: Boolean,
    ): StatsUiState {
        val now = clock.now()
        val tz = TimeZone.currentSystemDefault()
        val periodStats = computePeriodStats(
            stays = stays,
            taxYearStartMonth = taxYearStartMonth,
            now = now,
            todayZone = tz,
        )
        val today = periodStats.today
        val window = periodStats.window
        val daysByCountry = periodStats.daysByCountry
        val schengenDays = periodStats.schengenDays
        val schengenReentry = periodStats.schengenReentry
        val schengenNextFullEpochMs = schengenReentry.fullAllowance
            .takeIf { it > today }
            ?.atStartOfDayIn(tz)
            ?.toEpochMilliseconds()
        val countries = daysByCountry.entries
            .sortedByDescending { it.value }
            .map { (code, days) ->
                val projection = projectResidencyThreshold(
                    stays = stays,
                    countryCode = code,
                    today = today,
                    taxYearWindow = window,
                    now = now,
                    simplified = simplified,
                )
                CountryStatUi(
                    countryCode = code,
                    countryName = CountryCatalog.nameFor(code),
                    days = days,
                    projection = projection,
                )
            }
        return StatsUiState(
            period = periodStats.period,
            totalDaysTracked = daysByCountry.values.sum(),
            countriesVisited = daysByCountry.size,
            schengen = SchengenUi(
                daysInWindow = schengenDays,
                nextFullAllowanceEpochMs = schengenNextFullEpochMs,
            ),
            schengenApplies = !isSchengenExempt(citizenships),
            countries = countries,
        )
    }

    private fun emptyState(): StatsUiState = StatsUiState(
        period = null,
        totalDaysTracked = 0,
        countriesVisited = 0,
        schengen = SchengenUi(daysInWindow = 0),
        countries = emptyList(),
    )

}
