package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.AddManualStayUseCase
import com.fahrnerlabs.nomadtrack.notifications.LimitReminderTriggers
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.averageDaysByMonth
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateDaysByMonth
import com.fahrnerlabs.nomadtrack.domain.usecase.computePeriodStats
import com.fahrnerlabs.nomadtrack.domain.usecase.countBorderCrossings
import com.fahrnerlabs.nomadtrack.domain.usecase.countRecordedDays
import com.fahrnerlabs.nomadtrack.domain.usecase.longestStayDays
import com.fahrnerlabs.nomadtrack.domain.usecase.selectWarningCountry
import com.fahrnerlabs.nomadtrack.domain.usecase.taxLimitStatusLevel
import com.fahrnerlabs.nomadtrack.ui.model.CountryStatUi
import com.fahrnerlabs.nomadtrack.ui.model.MonthStatUi
import com.fahrnerlabs.nomadtrack.ui.model.StatsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

class StatsViewModel(
    private val stayRepository: CountryStayRepository,
    private val crossingRepository: BorderCrossingRepository,
    private val userPreferences: UserPreferences,
    private val addManualStayUseCase: AddManualStayUseCase,
    private val limitReminderTriggers: LimitReminderTriggers,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun addManualStay(
        countryCode: String,
        entryAt: kotlin.time.Instant,
        exitAt: kotlin.time.Instant?,
        notes: String?,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = addManualStayUseCase(countryCode, entryAt, exitAt, notes)
            if (result.isSuccess) limitReminderTriggers.onStaysChanged()
            _busy.value = false
            onResult(result)
        }
    }

    val state: StateFlow<StatsUiState> = combine(
        stayRepository.observeAll(),
        crossingRepository.observeAll(),
        userPreferences.taxYearStartMonth,
        userPreferences.warningLeads,
    ) { stays, crossings, taxYearStartMonth, warningThresholds ->
        compute(
            stays = stays,
            crossings = crossings,
            taxYearStartMonth = taxYearStartMonth,
            warningThresholds = warningThresholds,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = StatsUiState(isLoading = true),
        )

    private fun compute(
        stays: List<CountryStay>,
        crossings: List<BorderCrossing>,
        taxYearStartMonth: Int,
        warningThresholds: StatusThresholds,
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
        val warningCountry = selectWarningCountry(
            daysByCountry = daysByCountry,
            thresholds = warningThresholds,
        )
        val countries = daysByCountry.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key },
            )
            .map { (code, days) ->
                CountryStatUi(
                    countryCode = code,
                    countryName = CountryCatalog.nameFor(code),
                    days = days,
                    level = taxLimitStatusLevel(days, thresholds = warningThresholds),
                    isLoud = code == warningCountry,
                )
            }
        val monthTotals = calculateDaysByMonth(stays, window, today, now)
        return StatsUiState(
            isLoading = false,
            period = periodStats.period,
            recordedDays = countRecordedDays(stays, today, now),
            totalDaysTracked = daysByCountry.values.sum(),
            countriesVisited = daysByCountry.size,
            borderCrossings = countBorderCrossings(crossings, window, tz),
            longestStayDays = longestStayDays(stays, window, today, now),
            countries = countries,
            daysByMonth = monthTotals.map { MonthStatUi(month = it.monthNumber, days = it.days) },
            averageDaysByMonth = averageDaysByMonth(monthTotals),
            currentOpenStayCountry = stays.firstOrNull { it.exitAt == null }?.countryCode,
        )
    }
}
