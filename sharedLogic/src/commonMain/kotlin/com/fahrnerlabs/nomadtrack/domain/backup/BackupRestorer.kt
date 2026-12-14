package com.fahrnerlabs.nomadtrack.domain.backup

import com.fahrnerlabs.nomadtrack.domain.integrity.SealedDay
import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PingChainRepository
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentEvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaEvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * Restore is destructive: clears stays, evidence, pings, visas, and visa evidence, then
 * re-inserts from the manifest. New stay/visa IDs are assigned during insert; the
 * file-resolver callbacks are called per evidence/visa-evidence row and should return the
 * new on-disk relative path the file landed at (or null to skip that row if extraction
 * failed).
 *
 * Accepts any manifest with format_version in 1..[BACKUP_FORMAT_VERSION]. v1 manifests
 * predate visa tracking — kotlinx-serialization fills the new fields with the default
 * empty lists, so older backups still restore cleanly.
 */
class BackupRestorer(
    private val stayRepository: CountryStayRepository,
    private val evidenceRepository: EvidenceRepository,
    private val pingRepository: LocationPingRepository,
    private val visaRepository: VisaRepository,
    private val visaEvidenceRepository: VisaEvidenceRepository,
    private val personalDocumentRepository: PersonalDocumentRepository,
    private val personalDocumentEvidenceRepository: PersonalDocumentEvidenceRepository,
    private val crossingsRepository: BorderCrossingRepository,
    private val chainRepository: PingChainRepository,
    private val plannedTripRepository: PlannedTripRepository,
) {
    @Suppress("LongParameterList")
    suspend fun restore(
        manifest: BackupManifest,
        stayEvidenceFileResolver: suspend (newStayId: Long, backupEvidence: BackupEvidence) -> String?,
        visaEvidenceFileResolver: suspend (newVisaId: Long, backupEvidence: BackupVisaEvidence) -> String?,
        personalDocumentEvidenceFileResolver: suspend (
            newDocumentId: Long,
            backupEvidence: BackupPersonalDocumentEvidence,
        ) -> String?,
        plannedTripEvidenceFileResolver: suspend (
            newTripId: Long,
            backupEvidence: BackupPlannedTripEvidence,
        ) -> String? = { _, _ -> null },
    ): RestoreResult {
        require(manifest.formatVersion in 1..BACKUP_FORMAT_VERSION) {
            "Unsupported backup format ${manifest.formatVersion}"
        }
        // Only wipe sections the backup format actually carries: a v1 backup knows
        // nothing about visas (v2+) or personal documents (v3+); wiping those would
        // silently destroy data the restore cannot put back.
        val hasVisaSections = manifest.formatVersion >= FORMAT_WITH_VISAS
        val hasDocumentSections = manifest.formatVersion >= FORMAT_WITH_PERSONAL_DOCUMENTS
        val hasPlannedTrips = manifest.formatVersion >= FORMAT_WITH_PLANNED_TRIPS
        if (hasPlannedTrips) {
            // CASCADE clears planned_trip_evidence, but delete it explicitly for
            // symmetry with the other sections and clarity.
            plannedTripRepository.deleteAllEvidence()
            plannedTripRepository.deleteAll()
        }
        if (hasDocumentSections) {
            personalDocumentEvidenceRepository.deleteAll()
            personalDocumentRepository.deleteAll()
        }
        if (hasVisaSections) {
            visaEvidenceRepository.deleteAll()
            visaRepository.deleteAll()
        }
        evidenceRepository.deleteAll()
        stayRepository.deleteAll()
        crossingsRepository.deleteAll()
        pingRepository.deleteAll()
        // The chain is wiped with the pings regardless of backup version — a
        // stale chain contradicting restored pings is worse than no chain.
        // Pre-v6 backups restore chainless; history reseals from the restored
        // pings on the next pass.
        chainRepository.deleteAll()

        // v4+: crossings are the source of truth — restore them verbatim (transit
        // spans, notes, provenance) and let stays derive; the stays section is
        // ignored. Older formats rebuild synthetic crossings from the stays list.
        val crossingIdMap = HashMap<Long, Long>(manifest.crossings.size)
        val stayIdMap = HashMap<Long, Long>(manifest.stays.size)
        if (manifest.formatVersion >= FORMAT_WITH_CROSSINGS) {
            // Bulk insert (§3.5) — one transaction instead of one per crossing.
            val newIds = crossingsRepository.insertAll(
                manifest.crossings.map { backup ->
                    BorderCrossing(
                        id = 0L, // assigned on insert
                        departureAt = Instant.fromEpochMilliseconds(backup.departureAtEpochMs),
                        arrivalAt = Instant.fromEpochMilliseconds(backup.arrivalAtEpochMs),
                        fromCountryCode = backup.fromCountryCode,
                        toCountryCode = backup.toCountryCode,
                        notes = backup.notes,
                        source = CrossingSource.fromDbValue(backup.source),
                        createdAt = Instant.fromEpochMilliseconds(backup.createdAtEpochMs),
                        tz = backup.tz,
                        previousEntryAt = backup.previousEntryAtEpochMs?.let(Instant::fromEpochMilliseconds),
                        previousExitAt = backup.previousExitAtEpochMs?.let(Instant::fromEpochMilliseconds),
                    )
                },
            )
            manifest.crossings.forEachIndexed { i, backup -> crossingIdMap[backup.id] = newIds[i] }
        } else {
            for (backup in manifest.stays) {
                val newId = insertStay(backup)
                stayIdMap[backup.id] = newId
            }
        }

        var evidenceRestored = 0
        for (backup in manifest.evidence) {
            // Plan 7 commit 7: evidence is anchored by (country, date) or by
            // crossing_id. Older backups carry stayId — map it back to a
            // country_code via the freshly-restored stays so the row lands
            // somewhere defensible. Newer backups carry countryCode +
            // crossingId directly.
            val resolvedCountry = backup.countryCode
                ?: backup.stayId?.let { stayIdMap[it] }?.let { newStayId ->
                    manifest.stays.firstOrNull { it.id == backup.stayId }?.countryCode
                }
            val resolverStayId = backup.stayId?.let { stayIdMap[it] } ?: 0L
            val newFilePath = stayEvidenceFileResolver(resolverStayId, backup) ?: continue
            evidenceRepository.insert(
                type = EvidenceType.fromDbValue(backup.type),
                filePath = newFilePath,
                createdAt = Instant.fromEpochMilliseconds(backup.createdAtEpochMs),
                latitude = backup.latitude,
                longitude = backup.longitude,
                geotagCountryCode = backup.geotagCountryCode,
                startDate = backup.startDateEpochDays?.let(LocalDate::fromEpochDays),
                endDate = backup.endDateEpochDays?.let(LocalDate::fromEpochDays),
                countryCode = resolvedCountry,
                // v4+: crossing-attached evidence keeps its anchor through the id
                // remap; pre-v4 backups had no crossings section, so null.
                crossingId = backup.crossingId?.let { crossingIdMap[it] },
            )
            evidenceRestored++
        }

        // Bulk insert (§3.5): pings dominate a real backup by count — per-row
        // transactions meant one fsync each and minutes of restore time.
        pingRepository.insertAll(
            manifest.pings.map { backup ->
                LocationPing(
                    id = 0L, // assigned on insert
                    timestamp = Instant.fromEpochMilliseconds(backup.timestampEpochMs),
                    latitude = backup.latitude,
                    longitude = backup.longitude,
                    accuracyMeters = backup.accuracyMeters,
                    countryCode = backup.countryCode,
                    source = PingSource.fromDbValue(backup.source),
                    isMock = backup.isMock,
                    tz = backup.tz,
                )
            },
        )

        if (manifest.formatVersion >= FORMAT_WITH_CHAIN) {
            chainRepository.appendAll(
                manifest.pingChain.map { backup ->
                    SealedDay(
                        dayEpoch = backup.dayEpoch,
                        digest = backup.digest,
                        prevHash = backup.prevHash,
                        chainHash = backup.chainHash,
                        pingCount = backup.pingCount,
                        sealedAt = Instant.fromEpochMilliseconds(backup.sealedAtEpochMs),
                    )
                },
            )
        }

        val visaIdMap = HashMap<Long, Long>(manifest.visas.size)
        for (backup in manifest.visas) {
            val newId = insertVisa(backup)
            visaIdMap[backup.id] = newId
        }

        var visaEvidenceRestored = 0
        for (backup in manifest.visaEvidence) {
            val newVisaId = visaIdMap[backup.visaId] ?: continue
            val newFilePath = visaEvidenceFileResolver(newVisaId, backup) ?: continue
            visaEvidenceRepository.insert(
                visaId = newVisaId,
                type = VisaEvidenceType.fromDbValue(backup.type),
                filePath = newFilePath,
                createdAt = Instant.fromEpochMilliseconds(backup.createdAtEpochMs),
            )
            visaEvidenceRestored++
        }

        val documentIdMap = HashMap<Long, Long>(manifest.personalDocuments.size)
        for (backup in manifest.personalDocuments) {
            val newId = insertPersonalDocument(backup)
            documentIdMap[backup.id] = newId
        }

        var personalDocumentEvidenceRestored = 0
        for (backup in manifest.personalDocumentEvidence) {
            val newDocumentId = documentIdMap[backup.documentId] ?: continue
            val newFilePath = personalDocumentEvidenceFileResolver(newDocumentId, backup) ?: continue
            personalDocumentEvidenceRepository.insert(
                documentId = newDocumentId,
                type = PersonalDocumentEvidenceType.fromDbValue(backup.type),
                filePath = newFilePath,
                createdAt = Instant.fromEpochMilliseconds(backup.createdAtEpochMs),
            )
            personalDocumentEvidenceRestored++
        }

        val plannedTripIdMap = HashMap<Long, Long>(manifest.plannedTrips.size)
        for (backup in manifest.plannedTrips) {
            val newId = plannedTripRepository.insert(
                countryCode = backup.countryCode,
                startDate = LocalDate.fromEpochDays(backup.startDateEpochDays.toInt()),
                endDate = LocalDate.fromEpochDays(backup.endDateEpochDays.toInt()),
                status = PlannedTripStatus.fromDbValue(backup.status),
                notes = backup.notes,
                createdAt = Instant.fromEpochMilliseconds(backup.createdAtEpochMs),
            )
            plannedTripIdMap[backup.id] = newId
        }

        var plannedTripEvidenceRestored = 0
        for (backup in manifest.plannedTripEvidence) {
            val newTripId = plannedTripIdMap[backup.plannedTripId] ?: continue
            val newFilePath = plannedTripEvidenceFileResolver(newTripId, backup) ?: continue
            plannedTripRepository.insertEvidence(
                tripId = newTripId,
                type = EvidenceType.fromDbValue(backup.type),
                filePath = newFilePath,
                createdAt = Instant.fromEpochMilliseconds(backup.createdAtEpochMs),
            )
            plannedTripEvidenceRestored++
        }

        val staysRestored = if (manifest.formatVersion >= FORMAT_WITH_CROSSINGS) {
            stayRepository.count().toInt() // derived from the restored crossings
        } else {
            stayIdMap.size
        }
        return RestoreResult(
            staysRestored = staysRestored,
            evidenceRestored = evidenceRestored,
            pingsRestored = manifest.pings.size,
            visasRestored = visaIdMap.size,
            visaEvidenceRestored = visaEvidenceRestored,
            personalDocumentsRestored = documentIdMap.size,
            personalDocumentEvidenceRestored = personalDocumentEvidenceRestored,
            crossingsRestored = crossingIdMap.size,
            plannedTripsRestored = plannedTripIdMap.size,
            plannedTripEvidenceRestored = plannedTripEvidenceRestored,
        )
    }

    private suspend fun insertStay(backup: BackupStay): Long {
        val entry = Instant.fromEpochMilliseconds(backup.entryAtEpochMs)
        val confidence = StayConfidence.fromDbValue(backup.confidence)
        val source = StaySource.fromDbValue(backup.source)
        return if (backup.exitAtEpochMs == null) {
            stayRepository.insertOpenStay(
                countryCode = backup.countryCode,
                entryAt = entry,
                entryLat = backup.entryLat,
                entryLng = backup.entryLng,
                confidence = confidence,
                source = source,
                notes = backup.notes,
            )
        } else {
            stayRepository.insertClosedStay(
                countryCode = backup.countryCode,
                entryAt = entry,
                exitAt = Instant.fromEpochMilliseconds(backup.exitAtEpochMs),
                entryLat = backup.entryLat,
                entryLng = backup.entryLng,
                exitLat = backup.exitLat,
                exitLng = backup.exitLng,
                confidence = confidence,
                source = source,
                notes = backup.notes,
            )
        }
    }

    private suspend fun insertVisa(backup: BackupVisa): Long = visaRepository.insert(
        countryCode = backup.countryCode,
        type = VisaType.fromDbValue(backup.type),
        scope = VisaScope.fromDbValue(backup.scope),
        documentNumber = backup.documentNumber,
        issuedAt = backup.issuedAtEpochMs?.let(Instant::fromEpochMilliseconds),
        validFrom = Instant.fromEpochMilliseconds(backup.validFromEpochMs),
        validUntil = Instant.fromEpochMilliseconds(backup.validUntilEpochMs),
        maxStayDays = backup.maxStayDays,
        multiEntry = backup.multiEntry,
        notes = backup.notes,
        createdAt = Instant.fromEpochMilliseconds(backup.createdAtEpochMs),
    )

    private suspend fun insertPersonalDocument(backup: BackupPersonalDocument): Long =
        personalDocumentRepository.insert(
            type = PersonalDocumentType.fromDbValue(backup.type),
            countryCode = backup.countryCode,
            documentNumber = backup.documentNumber,
            fullName = backup.fullName,
            nationality = backup.nationality,
            issuedAt = backup.issuedAtEpochMs?.let(Instant::fromEpochMilliseconds),
            validUntil = backup.validUntilEpochMs?.let(Instant::fromEpochMilliseconds),
            notes = backup.notes,
            createdAt = Instant.fromEpochMilliseconds(backup.createdAtEpochMs),
        )

    private companion object {
        /** Backup format version that introduced the visa sections. */
        const val FORMAT_WITH_VISAS = 2

        /** Backup format version that introduced the personal-document sections. */
        const val FORMAT_WITH_PERSONAL_DOCUMENTS = 3

        /** Backup format version that serializes border_crossings directly. */
        const val FORMAT_WITH_CROSSINGS = 4

        /** Backup format version that carries the ping integrity chain. */
        const val FORMAT_WITH_CHAIN = 6

        /** Backup format version that carries planned trips + their evidence. */
        const val FORMAT_WITH_PLANNED_TRIPS = 7
    }
}

data class RestoreResult(
    val staysRestored: Int,
    val evidenceRestored: Int,
    val pingsRestored: Int,
    val visasRestored: Int = 0,
    val visaEvidenceRestored: Int = 0,
    val personalDocumentsRestored: Int = 0,
    val personalDocumentEvidenceRestored: Int = 0,
    val crossingsRestored: Int = 0,
    val plannedTripsRestored: Int = 0,
    val plannedTripEvidenceRestored: Int = 0,
)
