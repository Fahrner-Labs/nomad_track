package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.attributionZone
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.AddManualStayUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.findWeakDays
import com.fahrnerlabs.nomadtrack.domain.usecase.withCalculatedConfidence
import com.fahrnerlabs.nomadtrack.ui.model.OverviewUiState
import com.fahrnerlabs.nomadtrack.ui.model.toRecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.StaysUiState
import com.fahrnerlabs.nomadtrack.ui.model.weakDaysByStay
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class StaysViewModel(
    private val stayRepository: CountryStayRepository,
    private val addManualStayUseCase: AddManualStayUseCase,
    private val pingRepository: LocationPingRepository,
    private val evidenceRepository: EvidenceRepository,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    val state: StateFlow<StaysUiState> = stayRepository.observeAll()
        .flatMapLatest { stays ->
            // The list needs every stay's day scores, which need the pings in
            // that stay's window. Bound the subscription at the earliest entry
            // rather than pulling all history; open stays keep streaming.
            val earliestEntry = stays.minOfOrNull { it.entryAt }
            val pings = if (earliestEntry == null) {
                flowOf(emptyList<LocationPing>())
            } else {
                pingRepository.observeSince(earliestEntry)
            }
            combine(pings, evidenceRepository.observeAll()) { allPings, allEvidence ->
                val now = clock.now()
                val timeZone = TimeZone.currentSystemDefault()
                // Derivation has no pings/evidence and writes LOW on every row,
                // so recompute here. Cost is O(stays × pings + stay-days ×
                // evidence); old pings are thinned, which keeps it bounded.
                val enriched = stays.withCalculatedConfidence(allPings, allEvidence, now)
                val today = now.toLocalDateTime(timeZone).date
                val weakWindowStart = today.minus(
                    OverviewUiState.WEAK_DAYS_LOOKBACK_DAYS,
                    DateTimeUnit.DAY,
                )
                // Only stays overlapping the lookback window can contribute weak
                // days; skip the rest before the per-stay scoring pass.
                val weakWindowStays = enriched.filter { stay ->
                    val zone = stay.attributionZone()
                    val entryDate = stay.entryAt.toLocalDateTime(zone).date
                    val exitDate = (stay.exitAt ?: now).toLocalDateTime(zone).date
                    exitDate >= weakWindowStart && entryDate <= today
                }
                val weakDays = findWeakDays(
                    stays = weakWindowStays,
                    pings = allPings,
                    evidence = allEvidence,
                    windowStart = weakWindowStart,
                    windowEnd = today,
                    now = now,
                )
                StaysUiState(
                    stays = enriched.sortedByDescending { it.entryAt }
                        .map { it.toRecentStayUi(now) },
                    coveredDayMillisUtc = computeCoveredDays(
                        stays = enriched,
                        timeZone = timeZone,
                        now = now,
                    ),
                    weakDaysByStay = weakDaysByStay(weakDays),
                )
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = StaysUiState(emptyList(), isLoading = true),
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

}
