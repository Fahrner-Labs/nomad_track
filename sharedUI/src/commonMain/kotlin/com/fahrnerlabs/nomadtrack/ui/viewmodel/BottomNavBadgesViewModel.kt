package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/**
 * App-global counts surfaced as nav-bar badges. Currently just visas expiring within
 * 30 days; can grow to e.g. unattended stays or unread anything.
 */
class BottomNavBadgesViewModel(
    visaRepository: VisaRepository,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    val visasExpiringSoon: StateFlow<Int> = visaRepository.observeAll()
        .map { visas ->
            val now = clock.now()
            val cutoff = now + URGENT_THRESHOLD
            visas.count { visa -> visa.validUntil in now..cutoff }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = 0,
        )

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
        val URGENT_THRESHOLD = 30.days
    }
}
