package com.fahrnerlabs.nomadtrack.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.ui.viewmodel.SUBSCRIPTION_TIMEOUT_MS
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.DayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.covers
import com.fahrnerlabs.nomadtrack.data.geocoding.ReverseGeocoder
import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateDayConfidence
import com.fahrnerlabs.nomadtrack.domain.usecase.scoreToBand
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceOwner
import com.fahrnerlabs.nomadtrack.evidence.ExifReader
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class StayDetailViewModel(
    private val stayId: Long,
    private val stayRepository: CountryStayRepository,
    private val evidenceRepository: EvidenceRepository,
    private val visaRepository: VisaRepository,
    private val pingRepository: LocationPingRepository,
    private val crossingsRepository: BorderCrossingRepository,
    private val evidenceFileStore: EvidenceFileStore,
    private val exifReader: ExifReader,
    private val reverseGeocoder: ReverseGeocoder,
    observeCitizenships: ObserveCitizenships,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val log = Logger.withTag(TAG)
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    /** Derived citizenship set — drives the "no visa needed" transparency line. */
    val citizenships: StateFlow<Set<String>> = observeCitizenships()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val stayFlow = MutableStateFlow<CountryStay?>(null)

    init {
        viewModelScope.launch { stayFlow.value = stayRepository.getById(stayId) }
    }

    val state: StateFlow<StayDetailState?> = stayFlow
        .flatMapLatest { stay ->
            if (stay == null) {
                flowOf<StayDetailState?>(null)
            } else {
                combine(
                    // Plan 7 commit 9: subscribe to ALL evidence + ALL crossings
                    // so we can split the list into stay-evidence (date+country
                    // anchor) and crossing-evidence (crossing_id anchor) in one
                    // pass. The five-arg combine is the typed overload — going
                    // wider would need a vararg combine that drops type info.
                    evidenceRepository.observeAll(),
                    visaRepository.observeAll(),
                    stayRepository.observeAll(),
                    // Closed stays get a bounded window: day confidence only reads
                    // pings inside [entryAt, exitAt], and observeSince on a years-old
                    // stay would stream every ping recorded since — tens of
                    // thousands of rows re-loaded on every combine emission. Open
                    // stays keep the unbounded tail (new pings must stream in live).
                    stay.exitAt?.let { exit -> pingRepository.observeInRange(stay.entryAt, exit) }
                        ?: pingRepository.observeSince(stay.entryAt),
                    crossingsRepository.observeAll(),
                ) { allEvidence, visas, allStays, pings, allCrossings ->
                    val tz = TimeZone.currentSystemDefault()
                    val now = clock.now()
                    val stayEnd = stay.exitAt ?: now
                    val stayEvidence = allEvidence.filter { it.matchesStayWindow(stay, stayEnd, tz) }
                    val entryCrossing = allCrossings.firstOrNull { it.id == stay.id }
                    // The stay's exit crossing is the next crossing in chronological
                    // order after the entry crossing. Same convention deriveStays uses.
                    val exitCrossing = entryCrossing?.let { entry ->
                        allCrossings
                            .filter { it.departureAt > entry.arrivalAt }
                            .minByOrNull { it.departureAt }
                    }
                    val entryCrossingEvidence = entryCrossing?.let { entry ->
                        allEvidence.filter { it.crossingId == entry.id }
                    } ?: emptyList()
                    val exitCrossingEvidence = exitCrossing?.let { exit ->
                        allEvidence.filter { it.crossingId == exit.id }
                    } ?: emptyList()
                    val days = calculateDayConfidence(stay, pings, stayEvidence, now)
                    val derived = derivedBandFor(days)
                    val sameCountry = allStays.filter {
                        it.countryCode == stay.countryCode && it.id != stay.id
                    }
                    // Only offer candidates with no OTHER stay in between: merging
                    // across an intermediate stay would corrupt derivation, and the
                    // repository rejects it (see mergeStays). "In between" means any
                    // stay — same-country included — whose entry falls inside the gap.
                    fun isAdjacent(candidate: CountryStay): Boolean {
                        val gapStart = minOf(candidate.entryAt, stay.entryAt)
                        val gapEnd = maxOf(candidate.entryAt, stay.entryAt)
                        return allStays.none { other ->
                            other.id != stay.id && other.id != candidate.id &&
                                other.entryAt > gapStart && other.entryAt < gapEnd
                        }
                    }
                    val previous = sameCountry
                        .filter { it.entryAt < stay.entryAt }
                        .maxByOrNull { it.entryAt }
                        ?.takeIf(::isAdjacent)
                    val next = sameCountry
                        .filter { it.entryAt > stay.entryAt }
                        .minByOrNull { it.entryAt }
                        ?.takeIf(::isAdjacent)
                    StayDetailState(
                        stay = stay,
                        evidence = stayEvidence,
                        applicableVisas = visas.filter { it.overlapsStay(stay) },
                        mergeCandidates = MergeCandidates(previous = previous, next = next),
                        dayConfidences = days,
                        derivedConfidence = derived,
                        entryCrossing = entryCrossing,
                        exitCrossing = exitCrossing,
                        entryCrossingEvidence = entryCrossingEvidence,
                        exitCrossingEvidence = exitCrossingEvidence,
                    )
                }
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = null,
        )

    /**
     * In-memory replica of `selectByCountryAndDateRange` — we read all
     * evidence in one stream now (so the same list can yield both stay-
     * window and crossing-attached evidence) and filter at the consumer.
     */
    private fun Evidence.matchesStayWindow(stay: CountryStay, stayEnd: Instant, tz: TimeZone): Boolean {
        if (crossingId != null) return false
        if (countryCode != stay.countryCode) return false
        val fromDay = stay.entryAt.toLocalDateTime(tz).date
        val toDay = stayEnd.toLocalDateTime(tz).date
        val start = startDate ?: return true
        val end = endDate ?: start
        return start <= toDay && end >= fromDay
    }

    private fun Visa.overlapsStay(stay: CountryStay): Boolean {
        if (!covers(stay.countryCode)) return false
        val stayEnd = stay.exitAt ?: clock.now()
        return validFrom <= stayEnd && validUntil >= stay.entryAt
    }

    private fun derivedBandFor(days: List<DayConfidence>): StayConfidence {
        if (days.isEmpty()) return StayConfidence.LOW
        val avg = days.sumOf { it.score } / days.size
        return scoreToBand(avg)
    }

    fun addEvidence(
        uri: Uri,
        type: EvidenceType,
        startDate: LocalDate? = null,
        endDate: LocalDate? = null,
    ) {
        viewModelScope.launch {
            _busy.value = true
            runCatching {
                // Read EXIF *before* the copy so the original URI is still readable
                // (the copy strips the source's content-resolver grant). Only photos
                // carry useful geotags; skipping the read for other types keeps the
                // common path fast.
                val exif = if (type == EvidenceType.VISUAL) exifReader.read(uri) else null
                val geotagCountry = exif?.latLng?.let { (lat, lng) ->
                    runCatching { reverseGeocoder.resolveCountryCode(lat, lng) }.getOrNull()
                }
                val effectiveStart = startDate ?: exif?.captureDate
                val stay = stayRepository.getById(stayId)
                    ?: error("Stay $stayId disappeared mid-addEvidence")
                val relPath = evidenceFileStore.copyFromUri(uri, EvidenceOwner.Stay(stayId))
                evidenceRepository.insert(
                    type = type,
                    filePath = relPath,
                    createdAt = clock.now(),
                    latitude = exif?.latLng?.first,
                    longitude = exif?.latLng?.second,
                    geotagCountryCode = geotagCountry,
                    startDate = effectiveStart,
                    endDate = endDate,
                    countryCode = stay.countryCode,
                )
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
                stayFlow.value = stayRepository.getById(stayId)
            }.onFailure { error -> log.e(error) { "removeEvidence failed for ${evidence.id}" } }
        }
    }

    /**
     * Edits the departure + arrival instants of a crossing. Used by the
     * entry/exit "edit dates" dialog to widen a same-day crossing into a
     * multi-day transit (long-haul flight, date-line skip, etc.). The
     * derivation engine reads the new departure/arrival into the adjacent
     * stays — extending the previous stay's exit and shrinking the
     * following stay's entry — without any further plumbing.
     */
    fun updateCrossingDates(crossingId: Long, departureAt: Instant, arrivalAt: Instant) {
        viewModelScope.launch {
            _busy.value = true
            runCatching {
                val existing = crossingsRepository.getById(crossingId)
                    ?: error("Crossing $crossingId not found")
                val nextSource = when (existing.source) {
                    com.fahrnerlabs.nomadtrack.domain.model.CrossingSource.AUTO,
                    com.fahrnerlabs.nomadtrack.domain.model.CrossingSource.BASELINE ->
                        com.fahrnerlabs.nomadtrack.domain.model.CrossingSource.EDITED
                    else -> existing.source
                }
                crossingsRepository.update(
                    id = crossingId,
                    departureAt = departureAt,
                    arrivalAt = arrivalAt,
                    fromCountryCode = existing.fromCountryCode,
                    toCountryCode = existing.toCountryCode,
                    notes = existing.notes,
                    source = nextSource,
                )
                stayFlow.value = stayRepository.getById(stayId)
            }.onFailure { error -> log.e(error) { "updateCrossingDates failed for $crossingId" } }
            _busy.value = false
        }
    }

    /**
     * Attaches evidence directly to a [BorderCrossing] event (entry or exit).
     * Differs from [addEvidence] in that the new evidence row carries
     * `crossing_id` instead of `country_code` / `start_date` — it documents
     * the border event itself (the flight, the stamp), not presence on a
     * specific calendar day inside the stay window.
     */
    fun addCrossingEvidence(crossingId: Long, uri: Uri, type: EvidenceType) {
        viewModelScope.launch {
            _busy.value = true
            runCatching {
                val exif = if (type == EvidenceType.VISUAL) exifReader.read(uri) else null
                val geotagCountry = exif?.latLng?.let { (lat, lng) ->
                    runCatching { reverseGeocoder.resolveCountryCode(lat, lng) }.getOrNull()
                }
                val relPath = evidenceFileStore.copyFromUri(uri, EvidenceOwner.Stay(stayId))
                evidenceRepository.insert(
                    type = type,
                    filePath = relPath,
                    createdAt = clock.now(),
                    latitude = exif?.latLng?.first,
                    longitude = exif?.latLng?.second,
                    geotagCountryCode = geotagCountry,
                    crossingId = crossingId,
                )
                stayFlow.value = stayRepository.getById(stayId)
            }.onFailure { error -> log.e(error) { "addCrossingEvidence failed for $uri" } }
            _busy.value = false
        }
    }

    fun mergeWith(otherStayId: Long, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val result = runCatching {
                val survivorId = stayRepository.mergeStays(stayId, otherStayId)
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
                stayFlow.value = stayRepository.getById(stayId)
            }
            result.onFailure { error -> log.e(error) { "saveEdit failed for stay $stayId" } }
            _busy.value = false
            onResult(result)
        }
    }

    fun fileStore(): EvidenceFileStore = evidenceFileStore

    private companion object {
        const val TAG = "StayDetailVM"
    }
}

data class StayDetailState(
    val stay: CountryStay,
    val evidence: List<Evidence>,
    val applicableVisas: List<Visa> = emptyList(),
    val mergeCandidates: MergeCandidates = MergeCandidates(),
    val dayConfidences: List<DayConfidence> = emptyList(),
    val derivedConfidence: StayConfidence = StayConfidence.LOW,
    /** The crossing that opened this stay. NULL for legacy stays with no
     *  matching crossing row (shouldn't happen post-Plan-7-migration). */
    val entryCrossing: BorderCrossing? = null,
    /** The crossing that closes this stay (the next chronological crossing).
     *  NULL for the open stay. */
    val exitCrossing: BorderCrossing? = null,
    val entryCrossingEvidence: List<Evidence> = emptyList(),
    val exitCrossingEvidence: List<Evidence> = emptyList(),
)

data class MergeCandidates(
    val previous: CountryStay? = null,
    val next: CountryStay? = null,
)
