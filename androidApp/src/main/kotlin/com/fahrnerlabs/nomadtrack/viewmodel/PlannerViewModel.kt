package com.fahrnerlabs.nomadtrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.TripProjection
import com.fahrnerlabs.nomadtrack.domain.usecase.TripSimulation
import com.fahrnerlabs.nomadtrack.domain.usecase.TripVisaStatus
import com.fahrnerlabs.nomadtrack.domain.usecase.selectTripLoudElement
import com.fahrnerlabs.nomadtrack.domain.usecase.simulateTrips
import com.fahrnerlabs.nomadtrack.ui.model.PlannedTripUi
import com.fahrnerlabs.nomadtrack.ui.model.PlannerUiState
import com.fahrnerlabs.nomadtrack.ui.model.TripLineUi
import com.fahrnerlabs.nomadtrack.ui.model.TripLoudUi
import com.fahrnerlabs.nomadtrack.ui.model.TripOverlapUi
import com.fahrnerlabs.nomadtrack.ui.model.TripRefUi
import com.fahrnerlabs.nomadtrack.ui.viewmodel.SUBSCRIPTION_TIMEOUT_MS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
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

    private val preferences = combine(
        userPreferences.taxYearStartMonth,
        userPreferences.warningLeads,
    ) { taxYearStartMonth, warningLeads -> taxYearStartMonth to warningLeads }

    val state: StateFlow<PlannerUiState> = combine(
        plannedTripRepository.observeAll(),
        stayRepository.observeAll(),
        visaRepository.observeAll(),
        observeCitizenships(),
        preferences,
    ) { trips, stays, visas, citizenships, prefs ->
        val (taxYearStartMonth, warningLeads) = prefs
        PlannerInputs(
            trips = trips,
            stays = stays,
            visas = visas,
            citizenships = citizenships,
            taxYearStartMonth = taxYearStartMonth,
            warningLeads = warningLeads,
        )
    }
        .distinctUntilChanged()
        .map { inputs ->
            val now = clock.now()
            val today = now.toLocalDateTime(TimeZone.currentSystemDefault()).date
            val simulation = simulateTrips(
                realStays = inputs.stays,
                plannedTrips = inputs.trips,
                visas = inputs.visas,
                citizenships = inputs.citizenships,
                today = today,
                taxYearStartMonth = inputs.taxYearStartMonth,
                now = now,
                thresholds = inputs.warningLeads,
            )
            // Upcoming/ongoing first (soonest next trip at the top), past trips below
            // (most recent first). The repo returns start-ascending, which otherwise
            // buries the next trip under old ones.
            val (past, upcoming) = inputs.trips.partition { it.endDate < today }
            val ordered = upcoming.sortedBy { it.startDate } + past.sortedByDescending { it.startDate }
            val tripsById = inputs.trips.associateBy { it.id }
            PlannerUiState(
                isLoading = false,
                trips = ordered.map { trip -> trip.toUi(simulation, tripsById) },
                loud = selectTripLoudElement(simulation.projections)?.toLoudUi(ordered),
                noRecordedDays = inputs.stays.isEmpty(),
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = PlannerUiState(isLoading = true),
        )

    private fun PlannedTrip.toUi(
        simulation: TripSimulation,
        tripsById: Map<Long, PlannedTrip>,
    ): PlannedTripUi {
        val name = CountryCatalog.nameFor(countryCode)
        val projections = simulation.projections
            .filter { it.tripId == id }
            .sortedBy { it.lineOrder() }
            .map { it.toLineUi() }
        val overlapLines = simulation.overlaps
            .filter { it.tripId == id }
            .sortedBy { it.otherStartDate }
            .map { overlap ->
                TripLineUi.Overlap(
                    thisCountryName = name,
                    overlap = overlap.toUi(this, tripsById),
                )
            }
        val countingFirst = overlapLines.filter { it.overlap.thisTripCountsOverlap }
        val yieldedLast = overlapLines.filterNot { it.overlap.thisTripCountsOverlap }
        return PlannedTripUi(
            id = id,
            countryCode = countryCode,
            countryName = name,
            startDate = startDate,
            endDate = endDate,
            lines = countingFirst + projections + yieldedLast,
        )
    }

    private fun com.fahrnerlabs.nomadtrack.domain.usecase.TripOverlap.toUi(
        trip: PlannedTrip,
        tripsById: Map<Long, PlannedTrip>,
    ): TripOverlapUi {
        val other = tripsById[otherTripId]
        return TripOverlapUi(
            otherCountryName = CountryCatalog.nameFor(otherCountryCode),
            otherStartDate = otherStartDate,
            otherEndDate = otherEndDate,
            overlapStart = overlapStart,
            overlapEnd = overlapEnd,
            overlapDays = overlapDays,
            thisTripCountsOverlap = thisTripCountsOverlap,
            thisTripStartsLater = trip.startDate > (other?.startDate ?: otherStartDate),
            thisTripDays = thisTripDays,
        )
    }

    private fun TripProjection.lineOrder(): Int = when (this) {
        is TripProjection.Visa -> 0
        is TripProjection.Schengen -> 1
        is TripProjection.Residency -> 2
    }

    private fun TripProjection.toLineUi(): TripLineUi = when (this) {
        is TripProjection.Visa -> TripLineUi.Visa(level, status, visaId, visaValidUntil)
        is TripProjection.Schengen -> TripLineUi.Schengen(level, projectedDays, limit, daysLeft, daysOver)
        is TripProjection.Residency -> TripLineUi.Residency(
            level = level,
            countryName = CountryCatalog.nameFor(countryCode),
            projectedDays = projectedDays,
            threshold = threshold,
        )
    }

    private fun TripProjection.toLoudUi(trips: List<PlannedTrip>): TripLoudUi? {
        val trip = trips.firstOrNull { it.id == tripId } ?: return null
        val ref = trip.toRefUi()
        return when (this) {
            is TripProjection.Visa -> when (status) {
                TripVisaStatus.EXPIRES_BEFORE_TRIP -> TripLoudUi.VisaBeforeTrip(
                    level = level,
                    trip = ref,
                    visaId = visaId,
                    visaValidUntil = visaValidUntil ?: trip.startDate,
                    daysTooLate = daysTooLate,
                )
                TripVisaStatus.NEEDS_VISA -> TripLoudUi.VisaNeeded(
                    level = level,
                    trip = ref,
                    daysUntilStart = daysUntilStart,
                )
                TripVisaStatus.COVERED, TripVisaStatus.NO_VISA_NEEDED -> null
            }
            is TripProjection.Schengen -> TripLoudUi.SchengenAfterTrips(
                level = level,
                trip = ref,
                projectedDays = projectedDays,
                limit = limit,
                daysLeft = daysLeft,
                daysOver = daysOver,
                breachDate = consequenceDate.takeIf { daysOver > 0 },
            )
            is TripProjection.Residency -> TripLoudUi.ResidencyLimit(
                level = level,
                trip = ref,
                projectedDays = projectedDays,
                threshold = threshold,
                daysLeft = daysLeft,
                reached = projectedDays >= threshold,
            )
        }
    }

    private fun PlannedTrip.toRefUi(): TripRefUi = TripRefUi(
        tripId = id,
        countryCode = countryCode,
        countryName = CountryCatalog.nameFor(countryCode),
        startDate = startDate,
        endDate = endDate,
    )
}

private data class PlannerInputs(
    val trips: List<PlannedTrip>,
    val stays: List<CountryStay>,
    val visas: List<Visa>,
    val citizenships: Set<String>,
    val taxYearStartMonth: Int,
    val warningLeads: StatusThresholds,
)
