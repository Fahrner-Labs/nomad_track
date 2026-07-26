package com.fahrnerlabs.nomadtrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.PlanSegment
import com.fahrnerlabs.nomadtrack.domain.usecase.TripSimulation
import com.fahrnerlabs.nomadtrack.domain.usecase.resolveAgainst
import com.fahrnerlabs.nomadtrack.domain.usecase.simulateTrips
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceOwner
import com.fahrnerlabs.nomadtrack.notifications.TripVisaReminderTriggers
import com.fahrnerlabs.nomadtrack.ui.viewmodel.SUBSCRIPTION_TIMEOUT_MS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * The what-if planner as an editable working copy of the planned future
 * (plan 9). On open it seeds from the saved planned trips; add / edit / remove
 * happen only in memory, with overlaps resolved by [resolveAgainst] (the edited
 * trip is authoritative, neighbours yield). The projection runs live over the
 * fixed recorded stays + the working copy. "Save changes" diffs the working copy
 * against what's saved and persists (insert / update / delete) — nothing touches
 * the database until then, and recorded stays are never touched at all.
 */
class WhatIfViewModel(
    private val plannedTripRepository: PlannedTripRepository,
    stayRepository: CountryStayRepository,
    visaRepository: VisaRepository,
    observeCitizenships: ObserveCitizenships,
    userPreferences: UserPreferences,
    private val reminderTriggers: TripVisaReminderTriggers,
    private val evidenceFileStore: EvidenceFileStore,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val working = MutableStateFlow<List<WorkingTrip>>(emptyList())
    private var savedSnapshot: List<WorkingTrip> = emptyList()
    private var nextDraftKey = -1L

    private val _pendingResolution = MutableStateFlow<ResolvePreview?>(null)
    val pendingResolution: StateFlow<ResolvePreview?> = _pendingResolution.asStateFlow()

    private val _committed = MutableStateFlow(false)
    val committed: StateFlow<Boolean> = _committed.asStateFlow()

    private data class Baseline(
        val stays: List<CountryStay>,
        val visas: List<Visa>,
        val citizenships: Set<String>,
        val taxYearStartMonth: Int,
    )

    private val baseline = combine(
        stayRepository.observeAll(),
        visaRepository.observeAll(),
        observeCitizenships(),
        userPreferences.taxYearStartMonth,
    ) { stays, visas, citizenships, taxYearStartMonth ->
        Baseline(stays, visas, citizenships, taxYearStartMonth)
    }

    val state: StateFlow<WhatIfUiState> = combine(working, baseline) { trips, base ->
        val now = clock.now()
        val today = now.toLocalDateTime(TimeZone.currentSystemDefault()).date
        val sorted = trips.sortedBy { it.startDate }
        val simulation = simulateTrips(
            realStays = base.stays,
            plannedTrips = sorted.map { it.toPlannedTrip(now) },
            visas = base.visas,
            citizenships = base.citizenships,
            today = today,
            taxYearStartMonth = base.taxYearStartMonth,
            now = now,
        )
        WhatIfUiState(
            timeline = buildTimeline(sorted),
            dirty = trips.sortedBy { it.startDate } != savedSnapshot.sortedBy { it.startDate },
            hasTrips = trips.isNotEmpty(),
            simulation = simulation.takeUnless { it.isEmpty },
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = WhatIfUiState(),
        )

    init {
        viewModelScope.launch {
            val trips = plannedTripRepository.getAll()
            val evidenceTripIds = plannedTripRepository.getAllEvidence().map { it.plannedTripId }.toSet()
            val seeded = trips.map { t ->
                WorkingTrip(
                    key = t.id,
                    savedId = t.id,
                    countryCode = t.countryCode,
                    startDate = t.startDate,
                    endDate = t.endDate,
                    status = t.status,
                    hasEvidence = t.id in evidenceTripIds,
                )
            }
            savedSnapshot = seeded
            working.value = seeded
        }
    }

    /** Add a new hypothetical trip; resolves conflicts against the working set. */
    fun addTrip(countryCode: String, startDate: LocalDate, endDate: LocalDate) {
        val trip = WorkingTrip(
            key = nextDraftKey--,
            savedId = null,
            countryCode = countryCode,
            startDate = startDate,
            endDate = endDate,
            status = PlannedTripStatus.TENTATIVE,
            hasEvidence = false,
        )
        apply(working.value + trip, edited = trip)
    }

    /** Edit an existing working entry's country/dates. */
    fun editTrip(key: Long, countryCode: String, startDate: LocalDate, endDate: LocalDate) {
        val existing = working.value.firstOrNull { it.key == key } ?: return
        val edited = existing.copy(countryCode = countryCode, startDate = startDate, endDate = endDate)
        apply(working.value.map { if (it.key == key) edited else it }, edited = edited)
    }

    fun removeTrip(key: Long) {
        working.value = working.value.filterNot { it.key == key }
    }

    fun tripFor(key: Long): WorkingTrip? = working.value.firstOrNull { it.key == key }

    /**
     * Resolves [candidateSet] with [edited] authoritative. If neighbours have to
     * yield, stashes a before/after preview for the UI to confirm; otherwise
     * applies straight away.
     */
    private fun apply(candidateSet: List<WorkingTrip>, edited: WorkingTrip) {
        val result = resolveAgainst(candidateSet.map { it.toSegment() }, edited.toSegment())
        val resolved = mapSegments(result.segments, candidateSet)
        if (result.changes.isEmpty()) {
            working.value = resolved
        } else {
            _pendingResolution.value = ResolvePreview(
                before = working.value.sortedBy { it.startDate },
                after = resolved.sortedBy { it.startDate },
            )
        }
    }

    fun confirmPending() {
        _pendingResolution.value?.let { working.value = it.after }
        _pendingResolution.value = null
    }

    fun cancelPending() {
        _pendingResolution.value = null
    }

    /** Map resolver output back to working trips, preserving metadata by key and
     *  minting fresh entries for split tails ([PlanSegment.NEW_KEY]). */
    private fun mapSegments(segments: List<PlanSegment>, source: List<WorkingTrip>): List<WorkingTrip> =
        segments.map { seg ->
            if (seg.key == PlanSegment.NEW_KEY) {
                // A split tail inherits the parent's country; parent is whichever
                // source trip shares this country and abuts the tail.
                val parent = source.firstOrNull { it.countryCode == seg.countryCode }
                WorkingTrip(
                    key = nextDraftKey--,
                    savedId = null,
                    countryCode = seg.countryCode,
                    startDate = seg.start,
                    endDate = seg.end,
                    status = parent?.status ?: PlannedTripStatus.TENTATIVE,
                    hasEvidence = false,
                )
            } else {
                val original = source.first { it.key == seg.key }
                original.copy(startDate = seg.start, endDate = seg.end)
            }
        }

    /** Persist the working copy: update changed, insert new, delete dropped. */
    fun commit() {
        viewModelScope.launch {
            val current = working.value
            val savedById = savedSnapshot.associateBy { it.savedId }
            val survivingSavedIds = current.mapNotNull { it.savedId }.toSet()

            // Deletes: saved trips no longer present.
            savedSnapshot.forEach { saved ->
                val id = saved.savedId ?: return@forEach
                if (id !in survivingSavedIds) {
                    if (saved.hasEvidence) {
                        evidenceFileStore.deleteAllFor(EvidenceOwner.PlannedTrip(id))
                    }
                    plannedTripRepository.deleteById(id)
                }
            }
            // Updates + inserts.
            current.forEach { trip ->
                val savedId = trip.savedId
                if (savedId == null) {
                    plannedTripRepository.insert(
                        countryCode = trip.countryCode,
                        startDate = trip.startDate,
                        endDate = trip.endDate,
                        status = trip.status,
                        notes = null,
                    )
                } else {
                    val prior = savedById[savedId]
                    if (prior != null && prior.differsFrom(trip)) {
                        plannedTripRepository.update(
                            id = savedId,
                            countryCode = trip.countryCode,
                            startDate = trip.startDate,
                            endDate = trip.endDate,
                            status = trip.status,
                            notes = null,
                        )
                    }
                }
            }
            reminderTriggers.onForeground() // re-scan visa reminders for the revised set
            _committed.value = true
        }
    }

    private fun WorkingTrip.toSegment() = PlanSegment(key, countryCode, startDate, endDate)

    private fun WorkingTrip.toPlannedTrip(now: kotlin.time.Instant) = PlannedTrip(
        id = key,
        countryCode = countryCode,
        startDate = startDate,
        endDate = endDate,
        status = status,
        notes = null,
        createdAt = now,
    )

    private fun WorkingTrip.differsFrom(other: WorkingTrip): Boolean =
        countryCode != other.countryCode || startDate != other.startDate ||
            endDate != other.endDate || status != other.status

    private fun buildTimeline(sorted: List<WorkingTrip>): List<TimelineItem> {
        val items = mutableListOf<TimelineItem>()
        sorted.forEachIndexed { i, trip ->
            if (i > 0) {
                val prevEnd = sorted[i - 1].endDate
                val gapDays = prevEnd.daysUntil(trip.startDate) - 1
                if (gapDays > 0) {
                    items += TimelineItem.Gap(
                        days = gapDays,
                        start = prevEnd.plus(1, DateTimeUnit.DAY),
                        end = trip.startDate.plus(-1, DateTimeUnit.DAY),
                    )
                }
            }
            items += TimelineItem.Trip(trip)
        }
        return items
    }
}

data class WorkingTrip(
    val key: Long,
    val savedId: Long?,
    val countryCode: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val status: PlannedTripStatus,
    val hasEvidence: Boolean,
)

sealed interface TimelineItem {
    data class Trip(val trip: WorkingTrip) : TimelineItem
    data class Gap(val days: Int, val start: LocalDate, val end: LocalDate) : TimelineItem
}

data class ResolvePreview(
    val before: List<WorkingTrip>,
    val after: List<WorkingTrip>,
)

data class WhatIfUiState(
    val timeline: List<TimelineItem> = emptyList(),
    val dirty: Boolean = false,
    val hasTrips: Boolean = false,
    val simulation: TripSimulation? = null,
)
