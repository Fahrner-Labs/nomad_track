package com.fahrnerlabs.nomadtrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.ui.viewmodel.SUBSCRIPTION_TIMEOUT_MS
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.tracking.TrackingController
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class TrackingHealthViewModel(
    private val pingRepository: LocationPingRepository,
    trackingController: TrackingController,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    val state: StateFlow<TrackingHealthState> = combine(
        pingRepository.observeSince(clock.now() - LOOKBACK),
        trackingController.isTracking,
    ) { recentPings, isTracking ->
        val now = clock.now()
        val dayCutoff = now - 24.hours
        TrackingHealthState(
            isTracking = isTracking,
            lastPing = recentPings.maxByOrNull { it.timestamp },
            pings24h = recentPings.count { it.timestamp >= dayCutoff },
            pings7d = recentPings.size,
            pingsTotal = pingRepository.count(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = TrackingHealthState(),
    )

    private companion object {
        val LOOKBACK = 7.days
    }
}

data class TrackingHealthState(
    val isTracking: Boolean = false,
    val lastPing: LocationPing? = null,
    val pings24h: Int = 0,
    val pings7d: Int = 0,
    val pingsTotal: Long = 0,
)
