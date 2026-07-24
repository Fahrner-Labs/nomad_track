package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.AddManualStayUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.inclusiveStayDays
import com.fahrnerlabs.nomadtrack.ui.model.RecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.StaysUiState
import kotlinx.datetime.TimeZone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

class StaysViewModel(
    private val stayRepository: CountryStayRepository,
    private val addManualStayUseCase: AddManualStayUseCase,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    val state: StateFlow<StaysUiState> = stayRepository.observeAll()
        .map { stays ->
            StaysUiState(
                stays = stays.sortedByDescending { it.entryAt }.map(::toUi),
                coveredDayMillisUtc = computeCoveredDays(
                    stays = stays,
                    timeZone = TimeZone.currentSystemDefault(),
                    now = clock.now(),
                ),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = StaysUiState(emptyList()),
        )

    fun addManualStay(
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        notes: String?,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = addManualStayUseCase(countryCode, entryAt, exitAt, notes)
            _busy.value = false
            onResult(result)
        }
    }

    private fun toUi(stay: CountryStay): RecentStayUi {
        return RecentStayUi(
            id = stay.id,
            countryCode = stay.countryCode,
            countryName = CountryCatalog.nameFor(stay.countryCode),
            entryEpochMs = stay.entryAt.toEpochMilliseconds(),
            exitEpochMs = stay.exitAt?.toEpochMilliseconds(),
            durationDays = inclusiveStayDays(stay, clock.now()),
            confidence = stay.confidence,
        )
    }

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}
