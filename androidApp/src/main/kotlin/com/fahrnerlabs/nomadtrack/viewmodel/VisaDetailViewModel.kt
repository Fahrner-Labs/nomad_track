package com.fahrnerlabs.nomadtrack.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.ui.viewmodel.SUBSCRIPTION_TIMEOUT_MS
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidence
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidenceType
import com.fahrnerlabs.nomadtrack.domain.repository.VisaEvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.notifications.LimitReminderTriggers
import com.fahrnerlabs.nomadtrack.notifications.VisaReminderTriggers
import com.fahrnerlabs.nomadtrack.evidence.EvidenceOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock

class VisaDetailViewModel(
    private val visaId: Long,
    private val visaRepository: VisaRepository,
    private val visaEvidenceRepository: VisaEvidenceRepository,
    private val evidenceFileStore: EvidenceFileStore,
    private val reminderTriggers: VisaReminderTriggers,
    private val limitReminderTriggers: LimitReminderTriggers,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val log = Logger.withTag(TAG)

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    val visa: StateFlow<Visa?> = visaRepository.observeAll()
        .onEach { _loaded.value = true }
        .map { visas -> visas.firstOrNull { it.id == visaId } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = null,
        )

    val evidence: StateFlow<List<VisaEvidence>> = visaEvidenceRepository
        .observeForVisa(visaId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    fun delete() {
        viewModelScope.launch {
            // Files first: rows cascade with the parent via FK, files never do.
            evidenceFileStore.deleteAllFor(EvidenceOwner.Visa(visaId))
            visaRepository.deleteById(visaId)
            reminderTriggers.onVisaDeleted(visaId)
            limitReminderTriggers.onVisaDeleted(visaId)
            _deleted.value = true
        }
    }

    fun addEvidence(uri: Uri, type: VisaEvidenceType) {
        viewModelScope.launch {
            _busy.value = true
            runCatching {
                val relPath = evidenceFileStore.copyFromUri(uri, EvidenceOwner.Visa(visaId))
                visaEvidenceRepository.insert(
                    visaId = visaId,
                    type = type,
                    filePath = relPath,
                    createdAt = clock.now(),
                )
            }.onFailure { error -> log.e(error) { "addEvidence failed for $uri" } }
            _busy.value = false
        }
    }

    fun removeEvidence(evidence: VisaEvidence) {
        viewModelScope.launch {
            runCatching {
                visaEvidenceRepository.deleteById(evidence.id)
                evidenceFileStore.delete(evidence.filePath)
            }.onFailure { error -> log.e(error) { "removeEvidence failed for ${evidence.id}" } }
        }
    }

    fun fileStore(): EvidenceFileStore = evidenceFileStore

    private companion object {
        const val TAG = "VisaDetailVM"
    }
}
