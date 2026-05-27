package com.fahrnerlabs.nomadtrack.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.covers
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateManualStayConfidence
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

class StayDetailViewModel(
    private val stayId: Long,
    private val stayRepository: CountryStayRepository,
    private val evidenceRepository: EvidenceRepository,
    private val visaRepository: VisaRepository,
    private val evidenceFileStore: EvidenceFileStore,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val log = Logger.withTag(TAG)
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val stayFlow = MutableStateFlow<CountryStay?>(null)

    init {
        viewModelScope.launch { stayFlow.value = stayRepository.getById(stayId) }
    }

    val state: StateFlow<StayDetailState?> = combine(
        stayFlow,
        evidenceRepository.observeForStay(stayId),
        visaRepository.observeAll(),
        stayRepository.observeAll(),
    ) { stay, evidence, visas, allStays ->
        stay?.let { current ->
            val sameCountry = allStays.filter {
                it.countryCode == current.countryCode && it.id != current.id
            }
            val previous = sameCountry
                .filter { it.entryAt < current.entryAt }
                .maxByOrNull { it.entryAt }
            val next = sameCountry
                .filter { it.entryAt > current.entryAt }
                .minByOrNull { it.entryAt }
            StayDetailState(
                stay = current,
                evidence = evidence,
                applicableVisas = visas.filter { visa -> visa.overlapsStay(current) },
                mergeCandidates = MergeCandidates(previous = previous, next = next),
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = null,
    )

    private fun Visa.overlapsStay(stay: CountryStay): Boolean {
        if (!covers(stay.countryCode)) return false
        val stayEnd = stay.exitAt ?: clock.now()
        return validFrom <= stayEnd && validUntil >= stay.entryAt
    }

    fun addEvidence(uri: Uri, type: EvidenceType) {
        viewModelScope.launch {
            _busy.value = true
            runCatching {
                val relPath = evidenceFileStore.copyFromUri(uri, EvidenceOwner.Stay(stayId))
                evidenceRepository.insert(
                    stayId = stayId,
                    type = type,
                    filePath = relPath,
                    createdAt = clock.now(),
                )
                refreshConfidence(stayId)
                stayFlow.value = stayRepository.getById(stayId)
            }.onFailure { error -> log.e(error) { "addEvidence failed for $uri" } }
            _busy.value = false
        }
    }

    fun removeEvidence(evidence: Evidence) {
        viewModelScope.launch {
            runCatching {
                evidenceRepository.deleteById(evidence.id)
                evidenceFileStore.delete(evidence.filePath)
                refreshConfidence(stayId)
                stayFlow.value = stayRepository.getById(stayId)
            }.onFailure { error -> log.e(error) { "removeEvidence failed for ${evidence.id}" } }
        }
    }

    fun mergeWith(otherStayId: Long, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val result = runCatching {
                val survivorId = stayRepository.mergeStays(stayId, otherStayId)
                refreshConfidence(survivorId)
                Unit
            }
            result.onFailure { error -> log.e(error) { "mergeWith $otherStayId failed" } }
            _busy.value = false
            onResult(result)
        }
    }

    fun splitStay(atInstant: Instant, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val result = runCatching {
                val newSecondHalfId = stayRepository.splitStay(stayId, atInstant)
                // Both halves switch from AUTO to EDITED (if applicable); the new
                // row has no evidence and the original keeps whatever was attached.
                refreshConfidence(stayId)
                refreshConfidence(newSecondHalfId)
                stayFlow.value = stayRepository.getById(stayId)
            }
            result.onFailure { error -> log.e(error) { "splitStay failed for stay $stayId" } }
            _busy.value = false
            onResult(result)
        }
    }

    fun deleteStay(onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val result = runCatching {
                val evidenceToRemove = state.value?.evidence.orEmpty()
                for (item in evidenceToRemove) {
                    evidenceRepository.deleteById(item.id)
                    evidenceFileStore.delete(item.filePath)
                }
                stayRepository.deleteById(stayId)
            }
            result.onFailure { error -> log.e(error) { "deleteStay failed for stay $stayId" } }
            _busy.value = false
            onResult(result)
        }
    }

    fun saveEdit(
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        notes: String?,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        if (exitAt != null && exitAt < entryAt) {
            onResult(Result.failure(IllegalArgumentException("Exit must be on or after entry")))
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val result = runCatching {
                // Preserve the existing confidence on the row — the repo's updateStay
                // requires it, but the evidence-based recompute below will overwrite
                // for MANUAL/EDITED rows where the user-set value no longer applies.
                val existing = stayRepository.getById(stayId)
                    ?: error("Stay $stayId disappeared mid-edit")
                stayRepository.updateStay(
                    id = stayId,
                    countryCode = countryCode,
                    entryAt = entryAt,
                    exitAt = exitAt,
                    confidence = existing.confidence,
                    notes = notes,
                )
                refreshConfidence(stayId)
                stayFlow.value = stayRepository.getById(stayId)
            }
            result.onFailure { error -> log.e(error) { "saveEdit failed for stay $stayId" } }
            _busy.value = false
            onResult(result)
        }
    }

    private suspend fun refreshConfidence(targetStayId: Long) {
        val stay = stayRepository.getById(targetStayId) ?: return
        if (stay.source == StaySource.AUTO) return
        val evidenceTypes = evidenceRepository.getForStay(targetStayId).map { it.type }
        val newConfidence = calculateManualStayConfidence(evidenceTypes)
        if (newConfidence != stay.confidence) {
            stayRepository.updateConfidence(targetStayId, newConfidence)
        }
    }

    fun fileStore(): EvidenceFileStore = evidenceFileStore

    private companion object {
        const val TAG = "StayDetailVM"
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}

data class StayDetailState(
    val stay: CountryStay,
    val evidence: List<Evidence>,
    val applicableVisas: List<Visa> = emptyList(),
    val mergeCandidates: MergeCandidates = MergeCandidates(),
)

data class MergeCandidates(
    val previous: CountryStay? = null,
    val next: CountryStay? = null,
)
