package com.fahrnerlabs.nomadtrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.ui.viewmodel.SUBSCRIPTION_TIMEOUT_MS
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import kotlinx.datetime.LocalDate
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import com.fahrnerlabs.nomadtrack.domain.repository.PingChainRepository
import com.fahrnerlabs.nomadtrack.domain.integrity.VerifyPingChainUseCase
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainVerification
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
    private val chainRepository: PingChainRepository,
    private val verifyPingChain: VerifyPingChainUseCase,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val _integrity = MutableStateFlow(IntegrityUi())
    val integrity: StateFlow<IntegrityUi> = _integrity.asStateFlow()

    init {
        viewModelScope.launch { refreshSealStatus() }
    }

    private suspend fun refreshSealStatus() {
        val last = chainRepository.lastSealed()
        _integrity.update {
            it.copy(
                sealedDays = chainRepository.count(),
                sealedThrough = last?.let { sealed ->
                    LocalDate.fromEpochDays(sealed.dayEpoch.toInt())
                },
            )
        }
    }

    /** Full on-demand re-verification of the chain from the surviving pings. */
    fun verifyChain() {
        viewModelScope.launch {
            _integrity.update { it.copy(verifying = true) }
            val result = runCatching { verifyPingChain() }.getOrNull()
            refreshSealStatus()
            _integrity.update { it.copy(verifying = false, result = result) }
        }
    }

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

data class IntegrityUi(
    val sealedDays: Long = 0,
    val sealedThrough: LocalDate? = null,
    val verifying: Boolean = false,
    val result: ChainVerification? = null,
)

data class TrackingHealthState(
    val isTracking: Boolean = false,
    val lastPing: LocationPing? = null,
    val pings24h: Int = 0,
    val pings7d: Int = 0,
    val pingsTotal: Long = 0,
)
