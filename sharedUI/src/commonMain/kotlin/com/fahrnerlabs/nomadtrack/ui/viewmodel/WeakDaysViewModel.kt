package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.findWeakDays
import com.fahrnerlabs.nomadtrack.ui.model.WeakDayUi
import com.fahrnerlabs.nomadtrack.ui.model.WeakDaysUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val LOOKBACK_DAYS = 90

class WeakDaysViewModel(
    private val stayRepository: CountryStayRepository,
    private val pingRepository: LocationPingRepository,
    private val evidenceRepository: EvidenceRepository,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    val state: StateFlow<WeakDaysUiState> = combine(
        stayRepository.observeAll(),
        pingRepository.observeSince(windowStart()),
        evidenceRepository.observeAll(),
    ) { stays, pings, evidence ->
        val now = clock.now()
        val tz = TimeZone.currentSystemDefault()
        val today = now.toLocalDateTime(tz).date
        val start = today.minus(LOOKBACK_DAYS, DateTimeUnit.DAY)
        val weak = findWeakDays(
            stays = stays,
            pings = pings,
            // Plan 7 commit 5: stayId is nullable now; null-stay rows get
            // their proper anchor (country + date) in commit 6.
            evidenceByStayId = evidence.mapNotNull { e -> e.stayId?.let { it to e } }
                .groupBy({ it.first }, { it.second }),
            windowStart = start,
            windowEnd = today,
            tz = tz,
            now = now,
        )
        WeakDaysUiState(
            entries = weak.map { entry ->
                WeakDayUi(
                    stayId = entry.stayId,
                    date = entry.date.toString(),
                    countryCode = entry.countryCode,
                    countryName = CountryCatalog.nameFor(entry.countryCode),
                    coverageBuckets = entry.coverageBuckets,
                    pingCount = entry.pingCount,
                    docsCount = entry.evidenceTypes.size,
                )
            },
            lookbackDays = LOOKBACK_DAYS,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = WeakDaysUiState(entries = emptyList(), lookbackDays = LOOKBACK_DAYS),
    )

    private fun windowStart(): kotlin.time.Instant {
        val tz = TimeZone.currentSystemDefault()
        val today = clock.now().toLocalDateTime(tz).date
        return today.minus(LOOKBACK_DAYS, DateTimeUnit.DAY).atStartOfDayIn(tz)
    }

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}
