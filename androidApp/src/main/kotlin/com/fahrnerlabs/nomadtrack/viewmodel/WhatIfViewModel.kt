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
import com.fahrnerlabs.nomadtrack.domain.usecase.BreachFix
import com.fahrnerlabs.nomadtrack.domain.usecase.PlanSegment
import com.fahrnerlabs.nomadtrack.domain.usecase.SegmentChange
import com.fahrnerlabs.nomadtrack.domain.usecase.TripSimulation
import com.fahrnerlabs.nomadtrack.domain.usecase.resolveAgainst
import com.fahrnerlabs.nomadtrack.domain.usecase.simulateTrips
import com.fahrnerlabs.nomadtrack.domain.usecase.suggestBreachFixes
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
        val asPlanned = sorted.map { it.toPlannedTrip(now) }
        val simulation = simulateTrips(
            realStays = base.stays,
            plannedTrips = asPlanned,
            visas = base.visas,
            citizenships = base.citizenships,
            today = today,
            taxYearStartMonth = base.taxYearStartMonth,
            now = now,
        )
        val breaches = simulation.schengen?.breaches == true || simulation.residency.any { it.crosses }
        val fixes = if (breaches) {
            suggestBreachFixes(
                realStays = base.stays,
                plannedTrips = asPlanned,
                visas = base.visas,
                citizenships = base.citizenships,
                today = today,
                taxYearStartMonth = base.taxYearStartMonth,
                now = now,
            )
        } else {
            emptyList()
        }
        WhatIfUiState(
            timeline = buildTimeline(sorted),
            dirty = trips.sortedBy { it.startDate } != savedSnapshot.sortedBy { it.startDate },
            hasTrips = trips.isNotEmpty(),
            simulation = simulation.takeUnless { it.isEmpty },
            fixes = fixes,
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

    /** Apply an optimizer suggestion to the working copy (edits by trip key). */
    fun applyFix(fix: BreachFix) {
        when (fix) {
            is BreachFix.Shorten -> {
                val t = working.value.firstOrNull { it.key == fix.tripId } ?: return
                editTrip(fix.tripId, t.countryCode, t.startDate, fix.newEndDate)
            }
            is BreachFix.Remove -> removeTrip(fix.tripId)
        }
    }

    fun tripFor(key: Long): WorkingTrip? = working.value.firstOrNull { it.key == key }

    /** Resolves [candidateSet] with [edited] authoritative and applies it. The
     *  editor already showed the user any conflicts inline, so there's no
     *  separate confirm step. */
    private fun apply(candidateSet: List<WorkingTrip>, edited: WorkingTrip) {
        val result = resolveAgainst(candidateSet.map { it.toSegment() }, edited.toSegment())
        working.value = mapSegments(result.segments, candidateSet)
    }

    /**
     * Pure, side-effect-free preview of what editing/adding a trip would do,
     * for the live conflict panel in the editor. Returns null when there's no
     * clash. [editingKey] is null when adding.
     */
    fun previewChange(
        editingKey: Long?,
        countryCode: String,
        startDate: LocalDate,
        endDate: LocalDate,
    ): ConflictPreview? {
        if (startDate > endDate) return null
        val before = working.value
        val editedKey = editingKey ?: IN_PROGRESS_KEY
        val base = before.filterNot { it.key == editedKey }
        val template = before.firstOrNull { it.key == editedKey }
            ?: WorkingTrip(editedKey, null, countryCode, startDate, endDate, PlannedTripStatus.TENTATIVE, false)
        val edited = template.copy(countryCode = countryCode, startDate = startDate, endDate = endDate)
        val candidate = base + edited
        val result = resolveAgainst(candidate.map { it.toSegment() }, edited.toSegment())
        if (result.changes.isEmpty()) return null

        var tailKey = PREVIEW_TAIL_KEY_BASE
        val after = result.segments.map { seg ->
            if (seg.key == PlanSegment.NEW_KEY) {
                val parent = candidate.firstOrNull { it.countryCode == seg.countryCode }
                WorkingTrip(tailKey--, null, seg.countryCode, seg.start, seg.end, parent?.status ?: PlannedTripStatus.TENTATIVE, false)
            } else {
                candidate.first { it.key == seg.key }.copy(startDate = seg.start, endDate = seg.end)
            }
        }
        val changes = result.changes.map { ch ->
            val country = candidate.first { it.key == ch.key }.countryCode
            when (ch) {
                is SegmentChange.Removed -> ConflictChange(country, ConflictKind.REMOVED, null, null)
                is SegmentChange.Shrunk -> ConflictChange(country, ConflictKind.SHRUNK, ch.newStart, ch.newEnd)
                is SegmentChange.Split -> ConflictChange(country, ConflictKind.SPLIT, ch.firstEnd, ch.secondStart)
            }
        }
        return ConflictPreview(
            before = before,
            after = after,
            changes = changes,
            editedKey = editedKey,
        )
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

    private companion object {
        /** Key for the not-yet-added trip being drafted in the editor. */
        const val IN_PROGRESS_KEY = Long.MIN_VALUE

        /** Base for preview-only split-tail keys; distinct from everything else. */
        const val PREVIEW_TAIL_KEY_BASE = Long.MIN_VALUE + 1000
    }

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

data class ConflictPreview(
    val before: List<WorkingTrip>,
    val after: List<WorkingTrip>,
    val changes: List<ConflictChange>,
    /** The trip being edited/added — the UI colours it as authoritative. */
    val editedKey: Long,
)

enum class ConflictKind { REMOVED, SHRUNK, SPLIT }

data class ConflictChange(
    val countryCode: String,
    val kind: ConflictKind,
    val newStart: LocalDate?,
    val newEnd: LocalDate?,
)

data class WhatIfUiState(
    val timeline: List<TimelineItem> = emptyList(),
    val dirty: Boolean = false,
    val hasTrips: Boolean = false,
    val simulation: TripSimulation? = null,
    val fixes: List<BreachFix> = emptyList(),
)
