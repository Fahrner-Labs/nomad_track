package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.ui.model.RecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.StaysUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock

private const val MS_PER_DAY = 86_400_000L

class StaysViewModel(
    stayRepository: CountryStayRepository,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    val state: StateFlow<StaysUiState> = stayRepository.observeAll()
        .map { stays ->
            StaysUiState(
                stays = stays.sortedByDescending { it.entryAt }.map(::toUi),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = StaysUiState(emptyList()),
        )

    private fun toUi(stay: CountryStay): RecentStayUi {
        val entry = stay.entryAt.toEpochMilliseconds()
        val exit = stay.exitAt?.toEpochMilliseconds()
        val effectiveExit = exit ?: clock.now().toEpochMilliseconds()
        val durationDays = ((effectiveExit - entry) / MS_PER_DAY).toInt().coerceAtLeast(1)
        return RecentStayUi(
            id = stay.id,
            countryCode = stay.countryCode,
            countryName = CountryCatalog.nameFor(stay.countryCode),
            entryEpochMs = entry,
            exitEpochMs = exit,
            durationDays = durationDays,
        )
    }

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}
