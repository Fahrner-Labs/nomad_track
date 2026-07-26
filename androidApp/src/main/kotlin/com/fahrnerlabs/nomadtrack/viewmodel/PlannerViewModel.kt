package com.fahrnerlabs.nomadtrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.TripSimulation
import com.fahrnerlabs.nomadtrack.domain.usecase.simulateTrips
import com.fahrnerlabs.nomadtrack.ui.viewmodel.SUBSCRIPTION_TIMEOUT_MS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * The Planner list plus its "what-if" projection (plan 9, phase 2). The
 * simulation runs over the real stays + all saved planned trips and is diffed
 * against the real-only baseline — off the main thread, recomputed whenever any
 * input changes.
 */
class PlannerViewModel(
    plannedTripRepository: PlannedTripRepository,
    stayRepository: CountryStayRepository,
    visaRepository: VisaRepository,
    observeCitizenships: ObserveCitizenships,
    userPreferences: UserPreferences,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    val state: StateFlow<PlannerUiState> = combine(
        plannedTripRepository.observeAll(),
        stayRepository.observeAll(),
        visaRepository.observeAll(),
        observeCitizenships(),
        userPreferences.taxYearStartMonth,
    ) { trips, stays, visas, citizenships, taxYearStartMonth ->
        val now = clock.now()
        val today = now.toLocalDateTime(TimeZone.currentSystemDefault()).date
        val simulation = simulateTrips(
            realStays = stays,
            plannedTrips = trips,
            visas = visas,
            citizenships = citizenships,
            today = today,
            taxYearStartMonth = taxYearStartMonth,
            now = now,
        )
        // Upcoming/ongoing first (soonest next trip at the top), past trips below
        // (most recent first). The repo returns start-ascending, which otherwise
        // buries the next trip under old ones.
        val (past, upcoming) = trips.partition { it.endDate < today }
        val ordered = upcoming.sortedBy { it.startDate } + past.sortedByDescending { it.startDate }
        PlannerUiState(trips = ordered, simulation = simulation.takeUnless { it.isEmpty })
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = PlannerUiState(),
        )
}

data class PlannerUiState(
    val trips: List<PlannedTrip> = emptyList(),
    val simulation: TripSimulation? = null,
)
