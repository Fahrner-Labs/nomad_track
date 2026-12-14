package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.usecase.isLoud
import com.fahrnerlabs.nomadtrack.domain.usecase.visaStatusLevel
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock

/**
 * App-global counts surfaced as nav-bar badges. Currently visas at Warning or
 * Danger; can grow to e.g. unattended stays or unread anything.
 */
class BottomNavBadgesViewModel(
    visaRepository: VisaRepository,
    userPreferences: UserPreferences,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    val visasExpiringSoon: StateFlow<Int> = combine(
        visaRepository.observeAll(),
        userPreferences.warningLeads,
    ) { visas, thresholds ->
        val now = clock.now()
        visas.count { visa ->
            val days = visa.daysRemaining(now)
            days >= 0 && visaStatusLevel(
                type = visa.type,
                maxStayDays = visa.maxStayDays,
                daysUntilExpiry = days,
                thresholds = thresholds,
            ).isLoud
        }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = 0,
        )
}
