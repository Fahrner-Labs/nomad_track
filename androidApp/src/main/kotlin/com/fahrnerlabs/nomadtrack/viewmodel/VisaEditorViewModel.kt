package com.fahrnerlabs.nomadtrack.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.notifications.LimitReminderTriggers
import com.fahrnerlabs.nomadtrack.notifications.VisaReminderTriggers
import com.fahrnerlabs.nomadtrack.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Instant

class VisaEditorViewModel(
    private val visaId: Long?,
    private val initialCountryCode: String?,
    private val visaRepository: VisaRepository,
    private val reminderTriggers: VisaReminderTriggers,
    private val limitReminderTriggers: LimitReminderTriggers,
) : ViewModel() {

    private val log = Logger.withTag(TAG)

    private val _initial = MutableStateFlow<VisaFormFields?>(null)
    val initial: StateFlow<VisaFormFields?> = _initial.asStateFlow()

    private val _result = MutableStateFlow<SaveResult>(SaveResult.Idle)
    val result: StateFlow<SaveResult> = _result.asStateFlow()

    val isEditing: Boolean get() = visaId != null

    init {
        viewModelScope.launch {
            _initial.value = if (visaId == null) {
                VisaFormFields.empty().copy(countryCode = initialCountryCode.orEmpty())
            } else {
                visaRepository.getById(visaId)?.let { visa ->
                    VisaFormFields(
                        countryCode = visa.countryCode,
                        type = visa.type,
                        scope = visa.scope,
                        documentNumber = visa.documentNumber.orEmpty(),
                        issuedAtEpochMs = visa.issuedAt?.toEpochMilliseconds(),
                        validFromEpochMs = visa.validFrom.toEpochMilliseconds(),
                        validUntilEpochMs = visa.validUntil.toEpochMilliseconds(),
                        maxStayDays = visa.maxStayDays?.toString().orEmpty(),
                        multiEntry = visa.multiEntry,
                        notes = visa.notes.orEmpty(),
                    )
                } ?: VisaFormFields.empty()
            }
        }
    }

    fun save(fields: VisaFormFields) {
        val countryCode = fields.countryCode.takeIf { it.isNotBlank() }
        val validFrom = fields.validFromEpochMs
        val validUntil = fields.validUntilEpochMs
        if (countryCode == null || validFrom == null || validUntil == null) {
            _result.value = SaveResult.Failed(R.string.visadetail_country_dates_required)
            return
        }
        if (validUntil < validFrom) {
            _result.value = SaveResult.Failed(R.string.visadetail_valid_until_before_valid_from)
            return
        }
        viewModelScope.launch {
            _result.value = SaveResult.Saving
            runCatching {
                if (visaId == null) {
                    visaRepository.insert(
                        countryCode = countryCode,
                        type = fields.type,
                        scope = fields.scope,
                        documentNumber = fields.documentNumber.takeIf { it.isNotBlank() },
                        issuedAt = fields.issuedAtEpochMs?.let(Instant::fromEpochMilliseconds),
                        validFrom = Instant.fromEpochMilliseconds(validFrom),
                        validUntil = Instant.fromEpochMilliseconds(validUntil),
                        maxStayDays = fields.maxStayDays.toIntOrNull(),
                        multiEntry = fields.multiEntry,
                        notes = fields.notes.takeIf { it.isNotBlank() },
                    )
                } else {
                    visaRepository.update(
                        id = visaId,
                        countryCode = countryCode,
                        type = fields.type,
                        scope = fields.scope,
                        documentNumber = fields.documentNumber.takeIf { it.isNotBlank() },
                        issuedAt = fields.issuedAtEpochMs?.let(Instant::fromEpochMilliseconds),
                        validFrom = Instant.fromEpochMilliseconds(validFrom),
                        validUntil = Instant.fromEpochMilliseconds(validUntil),
                        maxStayDays = fields.maxStayDays.toIntOrNull(),
                        multiEntry = fields.multiEntry,
                        notes = fields.notes.takeIf { it.isNotBlank() },
                    )
                    visaId
                }
            }.fold(
                onSuccess = { savedId ->
                    reminderTriggers.onVisaSaved(savedId)
                    limitReminderTriggers.onVisaSaved(savedId)
                    _result.value = SaveResult.Saved
                },
                onFailure = { error ->
                    log.e(error) { "Save visa failed" }
                    _result.value = SaveResult.Failed(R.string.comp_save_failed)
                },
            )
        }
    }

    private companion object {
        const val TAG = "VisaEditorVM"
    }
}

data class VisaFormFields(
    val countryCode: String,
    val type: VisaType,
    val scope: VisaScope,
    val documentNumber: String,
    val issuedAtEpochMs: Long?,
    val validFromEpochMs: Long?,
    val validUntilEpochMs: Long?,
    val maxStayDays: String,
    val multiEntry: Boolean,
    val notes: String,
) {
    companion object {
        fun empty(): VisaFormFields = VisaFormFields(
            countryCode = "",
            type = VisaType.TOURIST,
            scope = VisaScope.SINGLE,
            documentNumber = "",
            issuedAtEpochMs = null,
            validFromEpochMs = null,
            validUntilEpochMs = null,
            maxStayDays = "",
            multiEntry = false,
            notes = "",
        )
    }
}

sealed interface SaveResult {
    data object Idle : SaveResult
    data object Saving : SaveResult
    data object Saved : SaveResult
    data class Failed(@StringRes val message: Int) : SaveResult
}
