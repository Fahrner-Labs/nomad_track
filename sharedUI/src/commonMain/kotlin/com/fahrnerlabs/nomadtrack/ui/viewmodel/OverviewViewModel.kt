package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.data.seed.SampleDataSeeder
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.ui.model.CurrentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.OverviewUiState
import com.fahrnerlabs.nomadtrack.ui.model.RecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.Rule183Ui
import com.fahrnerlabs.nomadtrack.ui.model.SchengenUi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock

private const val RECENT_STAYS_LIMIT = 5
private const val MS_PER_DAY = 86_400_000L

class OverviewViewModel(
    private val stayRepository: CountryStayRepository,
    private val sampleDataSeeder: SampleDataSeeder,
    private val pingRepository: LocationPingRepository,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    init {
        viewModelScope.launch { sampleDataSeeder.seedIfEmpty() }
    }

    val state: StateFlow<OverviewUiState> = combine(
        stayRepository.observeCurrent(),
        stayRepository.observeAll(),
        pingRepository.observeRecent(limit = 1),
    ) { current, all, recentPings ->
        buildUiState(current, all, recentPings.firstOrNull())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = emptyState(),
    )

    private fun buildUiState(
        current: CountryStay?,
        all: List<CountryStay>,
        lastPing: LocationPing?,
    ): OverviewUiState {
        val now = clock.now().toEpochMilliseconds()
        return OverviewUiState(
            currentStay = current?.toCurrentUi(now, lastPing),
            rule183 = Rule183Ui(
                countryCode = current?.countryCode ?: "DE",
                daysInWindow = 0,
                windowLabel = "Calculation coming in Phase 3",
            ),
            schengen = SchengenUi(
                daysInWindow = 0,
                windowLabel = "Calculation coming in Phase 3",
            ),
            recentStays = all
                .filter { it.exitAt != null }
                .sortedByDescending { it.entryAt }
                .take(RECENT_STAYS_LIMIT)
                .map(::toRecentUi),
        )
    }

    private fun CountryStay.toCurrentUi(nowEpochMs: Long, lastPing: LocationPing?): CurrentStayUi {
        val entry = entryAt.toEpochMilliseconds()
        val days = ((nowEpochMs - entry) / MS_PER_DAY).toInt().coerceAtLeast(0)
        return CurrentStayUi(
            countryCode = countryCode,
            countryName = CountryCatalog.nameFor(countryCode),
            cityLabel = null,
            sinceEpochMs = entry,
            daysInCountry = days,
            lastPingEpochMs = lastPing?.timestamp?.toEpochMilliseconds(),
        )
    }

    private fun toRecentUi(stay: CountryStay): RecentStayUi {
        val entry = stay.entryAt.toEpochMilliseconds()
        val exit = stay.exitAt?.toEpochMilliseconds()
        val durationDays = exit?.let { ((it - entry) / MS_PER_DAY).toInt() } ?: 0
        return RecentStayUi(
            id = stay.id,
            countryCode = stay.countryCode,
            countryName = CountryCatalog.nameFor(stay.countryCode),
            entryEpochMs = entry,
            exitEpochMs = exit,
            durationDays = durationDays,
        )
    }

    private fun emptyState(): OverviewUiState = OverviewUiState(
        currentStay = null,
        rule183 = Rule183Ui(countryCode = "", daysInWindow = 0, windowLabel = "—"),
        schengen = SchengenUi(daysInWindow = 0, windowLabel = "—"),
        recentStays = emptyList(),
    )

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}
