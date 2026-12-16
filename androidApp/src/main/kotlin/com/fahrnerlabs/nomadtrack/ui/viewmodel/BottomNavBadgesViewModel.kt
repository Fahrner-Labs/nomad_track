package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.isLoud
import com.fahrnerlabs.nomadtrack.domain.usecase.visaStatusLevel
import com.fahrnerlabs.nomadtrack.ui.model.NavigationBadgeLevel
import com.fahrnerlabs.nomadtrack.ui.model.NavigationBadgeUi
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

    val visasBadge: StateFlow<NavigationBadgeUi?> = combine(
        visaRepository.observeAll(),
        userPreferences.warningLeads,
    ) { visas, thresholds ->
        val now = clock.now()
        val levels = visas.mapNotNull { visa ->
            val days = visa.daysRemaining(now)
            if (days < 0) return@mapNotNull null
            visaStatusLevel(
                type = visa.type,
                maxStayDays = visa.maxStayDays,
                daysUntilExpiry = days,
                thresholds = thresholds,
            ).takeIf { it.isLoud }
        }
        if (levels.isEmpty()) {
            null
        } else {
            NavigationBadgeUi(
                count = levels.size,
                level = if (levels.any { it == StatusLevel.DANGER }) {
                    NavigationBadgeLevel.Danger
                } else {
                    NavigationBadgeLevel.Warning
                },
            )
        }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = null,
        )
}
