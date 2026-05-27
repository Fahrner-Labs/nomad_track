package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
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
        if (exitAt != null && exitAt < entryAt) {
            onResult(Result.failure(IllegalArgumentException("Exit must be on or after entry")))
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val result = runCatching {
                // Smart-extend: if "Still here" is on (exitAt == null) and an open
                // stay already exists, don't create a parallel open row.
                //   - Same country, new entry earlier → extend the existing stay
                //     backward (updateStay promotes auto→edited as needed).
                //   - Same country, new entry not earlier → no-op (already covers).
                //   - Different country → refuse; the user must close the existing
                //     open stay first.
                if (exitAt == null) {
                    val existingOpen = stayRepository.getCurrent()
                    if (existingOpen != null && existingOpen.countryCode == countryCode) {
                        if (entryAt < existingOpen.entryAt) {
                            stayRepository.updateStay(
                                id = existingOpen.id,
                                countryCode = countryCode,
                                entryAt = entryAt,
                                exitAt = null,
                                confidence = existingOpen.confidence,
                                notes = listOfNotNull(existingOpen.notes, notes)
                                    .filter { it.isNotBlank() }
                                    .joinToString("\n---\n")
                                    .ifBlank { null },
                            )
                        }
                        return@runCatching
                    } else if (existingOpen != null) {
                        error(
                            "An open stay already exists in ${existingOpen.countryCode}. " +
                                "Close it (set an exit date) before opening a new one.",
                        )
                    }
                }
                // New manual stays start with no evidence → confidence floor is LOW.
                // Adding evidence later recomputes via calculateManualStayConfidence.
                val initialConfidence = StayConfidence.LOW
                val newId = if (exitAt == null) {
                    stayRepository.insertOpenStay(
                        countryCode = countryCode,
                        entryAt = entryAt,
                        entryLat = null,
                        entryLng = null,
                        confidence = initialConfidence,
                        source = StaySource.MANUAL,
                    )
                } else {
                    stayRepository.insertClosedStay(
                        countryCode = countryCode,
                        entryAt = entryAt,
                        exitAt = exitAt,
                        entryLat = null,
                        entryLng = null,
                        exitLat = null,
                        exitLng = null,
                        confidence = initialConfidence,
                        source = StaySource.MANUAL,
                    )
                }
                if (notes != null) {
                    stayRepository.updateStay(
                        id = newId,
                        countryCode = countryCode,
                        entryAt = entryAt,
                        exitAt = exitAt,
                        confidence = initialConfidence,
                        notes = notes,
                    )
                }
            }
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
            durationDays = inclusiveStayDays(stay.entryAt, stay.exitAt, clock.now()),
            confidence = stay.confidence,
        )
    }

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}
