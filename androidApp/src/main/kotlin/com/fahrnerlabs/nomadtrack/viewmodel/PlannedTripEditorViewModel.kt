package com.fahrnerlabs.nomadtrack.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.matchRealizedTrips
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceOwner
import com.fahrnerlabs.nomadtrack.notifications.TripVisaReminderTriggers
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.viewmodel.SUBSCRIPTION_TIMEOUT_MS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Add/edit a single planned trip, plus its booking-confirmation evidence.
 * Validation lives in the screen (so error text stays localized); [save] just
 * persists. Evidence can only be attached to an already-saved trip — it needs
 * a trip id to own the files.
 */
class PlannedTripEditorViewModel(
    private val tripId: Long?,
    private val repository: PlannedTripRepository,
    private val evidenceFileStore: EvidenceFileStore,
    private val reminderTriggers: TripVisaReminderTriggers,
    private val stayRepository: CountryStayRepository,
    private val evidenceRepository: EvidenceRepository,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val log = Logger.withTag(TAG)

    val isEditing: Boolean get() = tripId != null

    private val _initial = MutableStateFlow<PlannedTripInitial?>(null)
    val initial: StateFlow<PlannedTripInitial?> = _initial.asStateFlow()

    private val _result = MutableStateFlow<SaveResult>(SaveResult.Idle)
    val result: StateFlow<SaveResult> = _result.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    val evidence: StateFlow<List<PlannedTripEvidence>> =
        (if (tripId != null) repository.observeEvidence(tripId) else flowOf(emptyList()))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
                initialValue = emptyList(),
            )

    // The loaded domain trip, kept for the realized-trip match (phase 3b).
    private val _trip = MutableStateFlow<PlannedTrip?>(null)

    /**
     * Non-null when this trip has begun, has attachments, and overlaps a
     * recorded stay — i.e. its booking evidence can graduate onto the stay.
     */
    val graduation: StateFlow<GraduationInfo?> = combine(
        _trip,
        evidence,
        stayRepository.observeAll(),
    ) { trip, ev, stays ->
        if (trip == null || ev.isEmpty()) return@combine null
        val now = clock.now()
        val today = now.toLocalDateTime(TimeZone.currentSystemDefault()).date
        val match = matchRealizedTrips(listOf(trip), stays, today, now).firstOrNull()
            ?: return@combine null
        GraduationInfo(stayId = match.stayId, evidenceCount = ev.size)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = null,
    )

    init {
        viewModelScope.launch {
            if (tripId == null) {
                _initial.value = PlannedTripInitial(
                    countryCode = "",
                    startDate = null,
                    endDate = null,
                    status = PlannedTripStatus.TENTATIVE,
                    notes = "",
                )
            } else {
                val trip = repository.getById(tripId)
                _trip.value = trip
                _initial.value = trip?.let {
                    PlannedTripInitial(
                        countryCode = it.countryCode,
                        startDate = it.startDate,
                        endDate = it.endDate,
                        status = it.status,
                        notes = it.notes.orEmpty(),
                    )
                } ?: PlannedTripInitial("", null, null, PlannedTripStatus.TENTATIVE, "")
            }
        }
    }

    /**
     * Move this trip's booking evidence onto the matching recorded stay
     * (plan 9, phase 3b): re-anchor each file to the stay's country+dates so it
     * shows as presence corroboration, then remove the now-realized plan.
     * Suggest-and-confirm — the screen gates this behind an explicit tap.
     */
    fun graduateEvidence() {
        val trip = _trip.value ?: return
        val info = graduation.value ?: return
        viewModelScope.launch {
            _busy.value = true
            runCatching {
                val items = repository.observeEvidence(trip.id).first()
                for (item in items) {
                    val newPath = evidenceFileStore.copyExisting(
                        item.filePath,
                        EvidenceOwner.Stay(info.stayId),
                    )
                    evidenceRepository.insert(
                        type = item.type,
                        filePath = newPath,
                        createdAt = item.createdAt,
                        countryCode = trip.countryCode,
                        startDate = trip.startDate,
                        endDate = trip.endDate,
                    )
                    repository.deleteEvidenceById(item.id)
                    evidenceFileStore.delete(item.filePath)
                }
                reminderTriggers.onTripDeleted(trip.id)
                repository.deleteById(trip.id)
            }.onFailure { error -> log.e(error) { "graduateEvidence failed" } }
            _busy.value = false
            _deleted.value = true
        }
    }

    fun save(
        countryCode: String,
        startDate: LocalDate,
        endDate: LocalDate,
        status: PlannedTripStatus,
        notes: String,
    ) {
        viewModelScope.launch {
            _result.value = SaveResult.Saving
            val cleanNotes = notes.trim().ifBlank { null }
            runCatching {
                if (tripId == null) {
                    repository.insert(countryCode, startDate, endDate, status, cleanNotes)
                } else {
                    repository.update(tripId, countryCode, startDate, endDate, status, cleanNotes)
                    tripId
                }
            }.onSuccess { savedId ->
                // Re-arm the visa reminder: dates/country may have moved, so the
                // dedupe marker is cleared and a fresh scan runs.
                reminderTriggers.onTripSaved(savedId)
                _result.value = SaveResult.Saved
            }.onFailure { error ->
                log.e(error) { "planned-trip save failed" }
                _result.value = SaveResult.InvalidInput(R.string.comp_save_failed)
            }
        }
    }

    fun delete() {
        val id = tripId ?: return
        viewModelScope.launch {
            // Files first: evidence rows cascade with the trip via FK, files never do.
            evidenceFileStore.deleteAllFor(EvidenceOwner.PlannedTrip(id))
            repository.deleteById(id)
            reminderTriggers.onTripDeleted(id)
            _deleted.value = true
        }
    }

    fun addEvidence(uri: Uri, type: EvidenceType) {
        val id = tripId ?: return
        viewModelScope.launch {
            _busy.value = true
            runCatching {
                val relPath = evidenceFileStore.copyFromUri(uri, EvidenceOwner.PlannedTrip(id))
                repository.insertEvidence(id, type, relPath, clock.now())
            }.onFailure { error -> log.e(error) { "addEvidence failed for $uri" } }
            _busy.value = false
        }
    }

    fun removeEvidence(evidence: PlannedTripEvidence) {
        viewModelScope.launch {
            runCatching {
                repository.deleteEvidenceById(evidence.id)
                evidenceFileStore.delete(evidence.filePath)
            }.onFailure { error -> log.e(error) { "removeEvidence failed for ${evidence.id}" } }
        }
    }

    fun fileStore(): EvidenceFileStore = evidenceFileStore

    private companion object {
        const val TAG = "PlannedTripEditorVM"
    }
}

data class PlannedTripInitial(
    val countryCode: String,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val status: PlannedTripStatus,
    val notes: String,
)

data class GraduationInfo(
    val stayId: Long,
    val evidenceCount: Int,
)
