package com.fahrnerlabs.nomadtrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.notifications.DocumentReminderTriggers
import com.fahrnerlabs.nomadtrack.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Instant

class PersonalDocumentEditorViewModel(
    private val documentId: Long?,
    private val repository: PersonalDocumentRepository,
    private val reminderTriggers: DocumentReminderTriggers,
) : ViewModel() {

    private val log = Logger.withTag(TAG)

    private val _initial = MutableStateFlow<PersonalDocumentFormFields?>(null)
    val initial: StateFlow<PersonalDocumentFormFields?> = _initial.asStateFlow()

    private val _result = MutableStateFlow<SaveResult>(SaveResult.Idle)
    val result: StateFlow<SaveResult> = _result.asStateFlow()

    val isEditing: Boolean get() = documentId != null

    init {
        viewModelScope.launch {
            _initial.value = if (documentId == null) {
                PersonalDocumentFormFields.empty()
            } else {
                repository.getById(documentId)?.let { doc ->
                    PersonalDocumentFormFields(
                        type = doc.type,
                        countryCode = doc.countryCode,
                        documentNumber = doc.documentNumber.orEmpty(),
                        fullName = doc.fullName.orEmpty(),
                        nationality = doc.nationality.orEmpty(),
                        issuedAtEpochMs = doc.issuedAt?.toEpochMilliseconds(),
                        validUntilEpochMs = doc.validUntil?.toEpochMilliseconds(),
                        notes = doc.notes.orEmpty(),
                    )
                } ?: PersonalDocumentFormFields.empty()
            }
        }
    }

    fun save(fields: PersonalDocumentFormFields) {
        val countryCode = fields.countryCode.takeIf { it.isNotBlank() }
        if (countryCode == null) {
            _result.value = SaveResult.InvalidInput(R.string.documents_issuing_country_required)
            return
        }
        viewModelScope.launch {
            _result.value = SaveResult.Saving
            runCatching {
                if (documentId == null) {
                    repository.insert(
                        type = fields.type,
                        countryCode = countryCode,
                        documentNumber = fields.documentNumber.takeIf { it.isNotBlank() },
                        fullName = fields.fullName.takeIf { it.isNotBlank() },
                        nationality = fields.nationality.takeIf { it.isNotBlank() },
                        issuedAt = fields.issuedAtEpochMs?.let(Instant::fromEpochMilliseconds),
                        validUntil = fields.validUntilEpochMs?.let(Instant::fromEpochMilliseconds),
                        notes = fields.notes.takeIf { it.isNotBlank() },
                    )
                } else {
                    repository.update(
                        id = documentId,
                        type = fields.type,
                        countryCode = countryCode,
                        documentNumber = fields.documentNumber.takeIf { it.isNotBlank() },
                        fullName = fields.fullName.takeIf { it.isNotBlank() },
                        nationality = fields.nationality.takeIf { it.isNotBlank() },
                        issuedAt = fields.issuedAtEpochMs?.let(Instant::fromEpochMilliseconds),
                        validUntil = fields.validUntilEpochMs?.let(Instant::fromEpochMilliseconds),
                        notes = fields.notes.takeIf { it.isNotBlank() },
                    )
                    documentId
                }
            }.fold(
                onSuccess = { savedId ->
                    reminderTriggers.onDocumentSaved(savedId)
                    _result.value = SaveResult.Saved
                },
                onFailure = { error ->
                    log.e(error) { "Save personal document failed" }
                    _result.value = SaveResult.InvalidInput(R.string.comp_save_failed)
                },
            )
        }
    }

    private companion object {
        const val TAG = "PersonalDocEditorVM"
    }
}

data class PersonalDocumentFormFields(
    val type: PersonalDocumentType,
    val countryCode: String,
    val documentNumber: String,
    val fullName: String,
    val nationality: String,
    val issuedAtEpochMs: Long?,
    val validUntilEpochMs: Long?,
    val notes: String,
) {
    companion object {
        fun empty(): PersonalDocumentFormFields = PersonalDocumentFormFields(
            type = PersonalDocumentType.PASSPORT,
            countryCode = "",
            documentNumber = "",
            fullName = "",
            nationality = "",
            issuedAtEpochMs = null,
            validUntilEpochMs = null,
            notes = "",
        )
    }
}
