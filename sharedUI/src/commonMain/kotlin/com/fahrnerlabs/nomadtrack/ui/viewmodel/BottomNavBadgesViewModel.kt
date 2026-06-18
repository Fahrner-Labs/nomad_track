package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock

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
            visas.count { visa -> visa.daysRemaining(now) in 0..URGENT_THRESHOLD_DAYS }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = 0,
        )

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
        const val URGENT_THRESHOLD_DAYS = 30
    }
}
