package com.fahrnerlabs.nomadtrack.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.data.geocoding.ReverseGeocoder
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.IncomingShareItem
import com.fahrnerlabs.nomadtrack.domain.model.SuggestionConfidence
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.suggestStaysForShare
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceOwner
import com.fahrnerlabs.nomadtrack.evidence.ExifReader
import com.fahrnerlabs.nomadtrack.share.IncomingShare
import com.fahrnerlabs.nomadtrack.share.ShareIntakeHolder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.time.Clock

class ShareReceiverViewModel(
    private val shareIntake: ShareIntakeHolder,
    private val stayRepository: CountryStayRepository,
    private val evidenceRepository: EvidenceRepository,
    private val evidenceFileStore: EvidenceFileStore,
    private val exifReader: ExifReader,
    private val reverseGeocoder: ReverseGeocoder,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val log = Logger.withTag(TAG)

    private val _state = MutableStateFlow<ShareReceiverState>(ShareReceiverState.Loading)
    val state: StateFlow<ShareReceiverState> = _state.asStateFlow()

    init {
        viewModelScope.launch { initialise() }
    }

    private suspend fun initialise() {
        val incoming = shareIntake.consume()
        if (incoming == null) {
            _state.value = ShareReceiverState.Empty
            return
        }
        runCatching { analyse(incoming) }
            .onSuccess { _state.value = it }
            .onFailure { error ->
                log.e(error) { "share analysis failed for ${incoming.uri}" }
                _state.value = ShareReceiverState.Failed("Couldn't read the shared file.")
            }
    }

    private suspend fun analyse(incoming: IncomingShare): ShareReceiverState.Ready {
        val tz = TimeZone.currentSystemDefault()
        val now = clock.now()

        val exif = if (incoming.mimeType.startsWith("image/")) {
            exifReader.read(incoming.uri)
        } else {
            null
        }
        val exifLatLng = exif?.latLng
        val exifCaptureDate = exif?.captureDate
        val exifCountry = exifLatLng?.let { (lat, lng) ->
            runCatching { reverseGeocoder.resolveCountryCode(lat, lng) }.getOrNull()
        }

        val item = IncomingShareItem(
            mimeType = incoming.mimeType,
            exifTimestamp = exifCaptureDate?.atStartOfDayIn(tz),
            exifLatitude = exifLatLng?.first,
            exifLongitude = exifLatLng?.second,
            exifCountryCode = exifCountry,
        )

        val allStays = stayRepository.getAll()
        val suggestions = suggestStaysForShare(item, allStays, now, tz)
        val staysById = allStays.associateBy { it.id }
        val pickedStayId = suggestions.firstOrNull()?.stayId
        val defaultType = defaultEvidenceTypeFor(incoming.mimeType)

        return ShareReceiverState.Ready(
            uri = incoming.uri,
            mimeType = incoming.mimeType,
            isImage = incoming.mimeType.startsWith("image/"),
            geotagCountryCode = exifCountry,
            geotagLatitude = exifLatLng?.first,
            geotagLongitude = exifLatLng?.second,
            selectedStartDate = exifCaptureDate,
            selectedEndDate = null,
            suggestions = suggestions.map { suggestion ->
                val stay = staysById[suggestion.stayId]
                val (entryEpochMs, exitEpochMs) = stay?.let {
                    it.entryAt.toEpochMilliseconds() to it.exitAt?.toEpochMilliseconds()
                } ?: (0L to null)
                ShareSuggestionUi(
                    stayId = suggestion.stayId,
                    countryCode = suggestion.countryCode,
                    countryName = CountryCatalog.nameFor(suggestion.countryCode),
                    reason = suggestion.reason,
                    confidence = suggestion.confidence,
                    entryEpochMs = entryEpochMs,
                    exitEpochMs = exitEpochMs,
                )
            },
            selectedStayId = pickedStayId,
            selectedType = defaultType,
            busy = false,
        )
    }

    fun selectStay(stayId: Long) {
        _state.update { current ->
            if (current is ShareReceiverState.Ready) current.copy(selectedStayId = stayId) else current
        }
    }

    fun selectType(type: EvidenceType) {
        _state.update { current ->
            if (current is ShareReceiverState.Ready) current.copy(selectedType = type) else current
        }
    }

    fun selectStartDate(date: LocalDate?) {
        _state.update { current ->
            if (current is ShareReceiverState.Ready) current.copy(selectedStartDate = date) else current
        }
    }

    fun selectDateRange(start: LocalDate?, end: LocalDate?) {
        _state.update { current ->
            if (current is ShareReceiverState.Ready) {
                current.copy(selectedStartDate = start, selectedEndDate = end)
            } else {
                current
            }
        }
    }

    fun attach(onResult: (Result<Long>) -> Unit) {
        val ready = _state.value as? ShareReceiverState.Ready ?: return
        val stayId = ready.selectedStayId ?: return
        viewModelScope.launch {
            _state.update { if (it is ShareReceiverState.Ready) it.copy(busy = true) else it }
            val result = runCatching {
                val relPath = evidenceFileStore.copyFromUri(ready.uri, EvidenceOwner.Stay(stayId))
                val stay = stayRepository.getById(stayId)
                evidenceRepository.insert(
                    // Plan 7 commit 6: anchor by (country, date) instead of stayId.
                    stayId = null,
                    type = ready.selectedType,
                    filePath = relPath,
                    createdAt = clock.now(),
                    latitude = ready.geotagLatitude,
                    longitude = ready.geotagLongitude,
                    geotagCountryCode = ready.geotagCountryCode,
                    startDate = ready.selectedStartDate,
                    endDate = ready.selectedEndDate,
                    countryCode = stay?.countryCode,
                )
            }
            _state.update { if (it is ShareReceiverState.Ready) it.copy(busy = false) else it }
            result.onFailure { error -> log.e(error) { "attach failed for stay $stayId" } }
            onResult(result)
        }
    }

    private fun defaultEvidenceTypeFor(mimeType: String): EvidenceType = when {
        mimeType.startsWith("image/") -> EvidenceType.VISUAL
        mimeType == "application/pdf" -> EvidenceType.OTHER
        else -> EvidenceType.OTHER
    }

    private companion object {
        const val TAG = "ShareReceiverVM"
    }
}

sealed interface ShareReceiverState {
    data object Loading : ShareReceiverState
    data object Empty : ShareReceiverState
    data class Failed(val message: String) : ShareReceiverState
    data class Ready(
        val uri: Uri,
        val mimeType: String,
        val isImage: Boolean,
        val geotagCountryCode: String?,
        val geotagLatitude: Double?,
        val geotagLongitude: Double?,
        val selectedStartDate: LocalDate?,
        val selectedEndDate: LocalDate?,
        val suggestions: List<ShareSuggestionUi>,
        val selectedStayId: Long?,
        val selectedType: EvidenceType,
        val busy: Boolean,
    ) : ShareReceiverState
}

data class ShareSuggestionUi(
    val stayId: Long,
    val countryCode: String,
    val countryName: String,
    val reason: String,
    val confidence: SuggestionConfidence,
    val entryEpochMs: Long,
    val exitEpochMs: Long?,
)
