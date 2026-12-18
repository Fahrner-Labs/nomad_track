package com.fahrnerlabs.nomadtrack.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.ui.viewmodel.SUBSCRIPTION_TIMEOUT_MS
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidenceType
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentEvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceOwner
import com.fahrnerlabs.nomadtrack.notifications.DocumentReminderTriggers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock

class PersonalDocumentDetailViewModel(
    private val documentId: Long,
    private val repository: PersonalDocumentRepository,
    private val evidenceRepository: PersonalDocumentEvidenceRepository,
    private val evidenceFileStore: EvidenceFileStore,
    private val reminderTriggers: DocumentReminderTriggers,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val log = Logger.withTag(TAG)

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    val document: StateFlow<PersonalDocument?> = repository.observeAll()
        .onEach { _loaded.value = true }
        .map { documents -> documents.firstOrNull { it.id == documentId } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = null,
        )

    val evidence: StateFlow<List<PersonalDocumentEvidence>> = evidenceRepository
        .observeForDocument(documentId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    fun delete() {
        viewModelScope.launch {
            // Files first: rows cascade with the parent via FK, files never do.
            // The delete dialog promises "document and any attached evidence".
            evidenceFileStore.deleteAllFor(EvidenceOwner.PersonalDocument(documentId))
            repository.deleteById(documentId)
            reminderTriggers.onDocumentDeleted(documentId)
            _deleted.value = true
        }
    }

    fun addEvidence(uri: Uri, type: PersonalDocumentEvidenceType) {
        viewModelScope.launch {
            _busy.value = true
            runCatching {
                val relPath = evidenceFileStore.copyFromUri(
                    uri,
                    EvidenceOwner.PersonalDocument(documentId),
                )
                evidenceRepository.insert(
                    documentId = documentId,
                    type = type,
                    filePath = relPath,
                    createdAt = clock.now(),
                )
            }.onFailure { error -> log.e(error) { "addEvidence failed for $uri" } }
            _busy.value = false
        }
    }

    fun removeEvidence(evidence: PersonalDocumentEvidence) {
        viewModelScope.launch {
            runCatching {
                evidenceRepository.deleteById(evidence.id)
                evidenceFileStore.delete(evidence.filePath)
            }.onFailure { error -> log.e(error) { "removeEvidence failed for ${evidence.id}" } }
        }
    }

    fun fileStore(): EvidenceFileStore = evidenceFileStore

    private companion object {
        const val TAG = "PersonalDocDetailVM"
    }
}
