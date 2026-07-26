package com.fahrnerlabs.nomadtrack.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceOwner
import com.fahrnerlabs.nomadtrack.notifications.TripVisaReminderTriggers
import com.fahrnerlabs.nomadtrack.ui.viewmodel.SUBSCRIPTION_TIMEOUT_MS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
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

    init {
        viewModelScope.launch {
            _initial.value = if (tripId == null) {
                PlannedTripInitial(
                    countryCode = "",
                    startDate = null,
                    endDate = null,
                    status = PlannedTripStatus.TENTATIVE,
                    notes = "",
                )
            } else {
                repository.getById(tripId)?.let { trip ->
                    PlannedTripInitial(
                        countryCode = trip.countryCode,
                        startDate = trip.startDate,
                        endDate = trip.endDate,
                        status = trip.status,
                        notes = trip.notes.orEmpty(),
                    )
                } ?: PlannedTripInitial("", null, null, PlannedTripStatus.TENTATIVE, "")
            }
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
                _result.value = SaveResult.InvalidInput(error.message ?: "Save failed")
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
