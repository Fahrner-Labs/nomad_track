package com.fahrnerlabs.nomadtrack.domain.backup

import com.fahrnerlabs.nomadtrack.domain.integrity.SealedDay
import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidence
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * Restore is destructive: clears stays, evidence, pings, visas, and visa evidence, then
 * re-inserts from the manifest. Wipe and inserts run inside one
 * [BackupRestoreTransaction], so a failure rolls the database back to the previous
 * state. New stay/visa IDs are assigned during insert; the file-resolver callbacks are
 * called per evidence/visa-evidence row and should return the new on-disk relative path
 * the file landed at (or null to skip that row). Callers that write the files should
 * stage them outside their final location and promote only after [restore] returns, so
 * a rolled-back restore leaves no orphaned evidence files.
 *
 * Accepts any manifest with format_version in 1..[BACKUP_FORMAT_VERSION]. v1 manifests
 * predate visa tracking — kotlinx-serialization fills the new fields with the default
 * empty lists, so older backups still restore cleanly.
 */
class BackupRestorer(
    private val transaction: BackupRestoreTransaction,
) {
    @Suppress("LongParameterList")
    suspend fun restore(
        manifest: BackupManifest,
        stayEvidenceFileResolver: (newStayId: Long, backupEvidence: BackupEvidence) -> String?,
        visaEvidenceFileResolver: (newVisaId: Long, backupEvidence: BackupVisaEvidence) -> String?,
        personalDocumentEvidenceFileResolver: (
            newDocumentId: Long,
            backupEvidence: BackupPersonalDocumentEvidence,
        ) -> String?,
        plannedTripEvidenceFileResolver: (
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
        val hasCrossings = manifest.formatVersion >= FORMAT_WITH_CROSSINGS
        val hasChain = manifest.formatVersion >= FORMAT_WITH_CHAIN
        return transaction.run {
            deleteSections(hasVisaSections, hasDocumentSections, hasPlannedTrips)
            val crossingIdMap = if (hasCrossings) restoreCrossings(manifest) else emptyMap()
            val stayIdMap = if (hasCrossings) emptyMap() else restoreStays(manifest)
            val evidenceRestored = restoreEvidence(
                manifest = manifest,
                stayIdMap = stayIdMap,
                crossingIdMap = crossingIdMap,
                resolver = stayEvidenceFileResolver,
            )
            restorePingsAndChain(manifest, hasChain)
            val visaIdMap = restoreVisas(manifest)
            val visaEvidenceRestored = restoreVisaEvidence(manifest, visaIdMap, visaEvidenceFileResolver)
            val documentIdMap = restorePersonalDocuments(manifest)
            val documentEvidenceRestored = restorePersonalDocumentEvidence(
                manifest = manifest,
                documentIdMap = documentIdMap,
                resolver = personalDocumentEvidenceFileResolver,
            )
            val plannedTripIdMap = restorePlannedTrips(manifest)
            val plannedTripEvidenceRestored = restorePlannedTripEvidence(
                manifest = manifest,
                tripIdMap = plannedTripIdMap,
                resolver = plannedTripEvidenceFileResolver,
            )
            RestoreResult(
                staysRestored = if (hasCrossings) countStays().toInt() else stayIdMap.size,
                evidenceRestored = evidenceRestored,
                pingsRestored = manifest.pings.size,
                visasRestored = visaIdMap.size,
                visaEvidenceRestored = visaEvidenceRestored,
                personalDocumentsRestored = documentIdMap.size,
                personalDocumentEvidenceRestored = documentEvidenceRestored,
                crossingsRestored = crossingIdMap.size,
                plannedTripsRestored = plannedTripIdMap.size,
                plannedTripEvidenceRestored = plannedTripEvidenceRestored,
            )
        }
    }

    private fun BackupRestoreTransactionScope.deleteSections(
        hasVisaSections: Boolean,
        hasDocumentSections: Boolean,
        hasPlannedTrips: Boolean,
    ) {
        // Only wipe sections the backup format actually carries: a v1 backup knows
        // nothing about visas (v2+) or personal documents (v3+); wiping those would
        // silently destroy data the restore cannot put back.
        if (hasPlannedTrips) {
            // CASCADE clears planned_trip_evidence, but delete it explicitly for
            // symmetry with the other sections and clarity.
            deletePlannedTripEvidence()
            deletePlannedTrips()
        }
        if (hasDocumentSections) {
            deletePersonalDocumentEvidence()
            deletePersonalDocuments()
        }
        if (hasVisaSections) {
            deleteVisaEvidence()
            deleteVisas()
        }
        deleteEvidence()
        deleteCrossings()
        deletePings()
        // The chain is wiped with the pings regardless of backup version — a
        // stale chain contradicting restored pings is worse than no chain.
        // Pre-v6 backups restore chainless; history reseals from the restored
        // pings on the next pass.
        deleteChain()
    }

    private fun BackupRestoreTransactionScope.restoreCrossings(manifest: BackupManifest): Map<Long, Long> {
        // v4+: crossings are the source of truth — restore them verbatim (transit
        // spans, notes, provenance) and let stays derive; the stays section is
        // ignored.
        val crossingIdMap = HashMap<Long, Long>(manifest.crossings.size)
        val newIds = insertCrossings(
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
        return crossingIdMap
    }

    private fun BackupRestoreTransactionScope.restoreStays(manifest: BackupManifest): Map<Long, Long> {
        // Older formats rebuild synthetic crossings from the stays list.
        val stayIdMap = HashMap<Long, Long>(manifest.stays.size)
        for (backup in manifest.stays) {
            stayIdMap[backup.id] = insertStay(backup)
        }
        return stayIdMap
    }

    private fun BackupRestoreTransactionScope.restoreEvidence(
        manifest: BackupManifest,
        stayIdMap: Map<Long, Long>,
        crossingIdMap: Map<Long, Long>,
        resolver: (newStayId: Long, backupEvidence: BackupEvidence) -> String?,
    ): Int {
        var evidenceRestored = 0
        for (backup in manifest.evidence) {
            // Plan 7 commit 7: evidence is anchored by (country, date) or by
            // crossing_id. Older backups carry stayId — map it back to a
            // country_code via the freshly-restored stays so the row lands
            // somewhere defensible. Newer backups carry countryCode +
            // crossingId directly.
            val resolvedCountry = backup.countryCode
                ?: backup.stayId?.let { stayIdMap[it] }?.let { _ ->
                    manifest.stays.firstOrNull { it.id == backup.stayId }?.countryCode
                }
            val resolverStayId = backup.stayId?.let { stayIdMap[it] } ?: 0L
            val newFilePath = resolver(resolverStayId, backup) ?: continue
            insertEvidence(
                Evidence(
                    id = 0L,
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
                ),
            )
            evidenceRestored++
        }
        return evidenceRestored
    }

    private fun BackupRestoreTransactionScope.restorePingsAndChain(
        manifest: BackupManifest,
        hasChain: Boolean,
    ) {
        // Bulk insert: pings dominate a real backup by count.
        insertPings(
            manifest.pings.sortedBy { it.id }.map { backup ->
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
        if (hasChain) {
            appendPingChain(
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
    }

    private fun BackupRestoreTransactionScope.restoreVisas(manifest: BackupManifest): Map<Long, Long> {
        val visaIdMap = HashMap<Long, Long>(manifest.visas.size)
        for (backup in manifest.visas) {
            visaIdMap[backup.id] = insertVisa(backup)
        }
        return visaIdMap
    }

    private fun BackupRestoreTransactionScope.restoreVisaEvidence(
        manifest: BackupManifest,
        visaIdMap: Map<Long, Long>,
        resolver: (newVisaId: Long, backupEvidence: BackupVisaEvidence) -> String?,
    ): Int {
        var restored = 0
        for (backup in manifest.visaEvidence) {
            val newVisaId = visaIdMap[backup.visaId] ?: continue
            val newFilePath = resolver(newVisaId, backup) ?: continue
            insertVisaEvidence(
                VisaEvidence(
                    id = 0L,
                    visaId = newVisaId,
                    type = VisaEvidenceType.fromDbValue(backup.type),
                    filePath = newFilePath,
                    createdAt = Instant.fromEpochMilliseconds(backup.createdAtEpochMs),
                ),
            )
            restored++
        }
        return restored
    }

    private fun BackupRestoreTransactionScope.restorePersonalDocuments(manifest: BackupManifest): Map<Long, Long> {
        val documentIdMap = HashMap<Long, Long>(manifest.personalDocuments.size)
        for (backup in manifest.personalDocuments) {
            documentIdMap[backup.id] = insertPersonalDocument(backup)
        }
        return documentIdMap
    }

    private fun BackupRestoreTransactionScope.restorePersonalDocumentEvidence(
        manifest: BackupManifest,
        documentIdMap: Map<Long, Long>,
        resolver: (newDocumentId: Long, backupEvidence: BackupPersonalDocumentEvidence) -> String?,
    ): Int {
        var restored = 0
        for (backup in manifest.personalDocumentEvidence) {
            val newDocumentId = documentIdMap[backup.documentId] ?: continue
            val newFilePath = resolver(newDocumentId, backup) ?: continue
            insertPersonalDocumentEvidence(
                PersonalDocumentEvidence(
                    id = 0L,
                    documentId = newDocumentId,
                    type = PersonalDocumentEvidenceType.fromDbValue(backup.type),
                    filePath = newFilePath,
                    createdAt = Instant.fromEpochMilliseconds(backup.createdAtEpochMs),
                ),
            )
            restored++
        }
        return restored
    }

    private fun BackupRestoreTransactionScope.restorePlannedTrips(manifest: BackupManifest): Map<Long, Long> {
        val plannedTripIdMap = HashMap<Long, Long>(manifest.plannedTrips.size)
        for (backup in manifest.plannedTrips) {
            plannedTripIdMap[backup.id] = insertPlannedTrip(backup)
        }
        return plannedTripIdMap
    }

    private fun BackupRestoreTransactionScope.restorePlannedTripEvidence(
        manifest: BackupManifest,
        tripIdMap: Map<Long, Long>,
        resolver: (newTripId: Long, backupEvidence: BackupPlannedTripEvidence) -> String?,
    ): Int {
        var restored = 0
        for (backup in manifest.plannedTripEvidence) {
            val newTripId = tripIdMap[backup.plannedTripId] ?: continue
            val newFilePath = resolver(newTripId, backup) ?: continue
            insertPlannedTripEvidence(
                PlannedTripEvidence(
                    id = 0L,
                    plannedTripId = newTripId,
                    type = EvidenceType.fromDbValue(backup.type),
                    filePath = newFilePath,
                    createdAt = Instant.fromEpochMilliseconds(backup.createdAtEpochMs),
                ),
            )
            restored++
        }
        return restored
    }

    private fun BackupRestoreTransactionScope.insertStay(backup: BackupStay): Long =
        insertStay(
            CountryStay(
                id = 0L,
                countryCode = backup.countryCode,
                entryAt = Instant.fromEpochMilliseconds(backup.entryAtEpochMs),
                exitAt = backup.exitAtEpochMs?.let(Instant::fromEpochMilliseconds),
                entryLat = backup.entryLat,
                entryLng = backup.entryLng,
                exitLat = backup.exitLat,
                exitLng = backup.exitLng,
                confidence = StayConfidence.fromDbValue(backup.confidence),
                notes = backup.notes,
                source = StaySource.fromDbValue(backup.source),
            ),
        )

    private fun BackupRestoreTransactionScope.insertVisa(backup: BackupVisa): Long =
        insertVisa(
            Visa(
                id = 0L,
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
            ),
        )

    private fun BackupRestoreTransactionScope.insertPersonalDocument(backup: BackupPersonalDocument): Long =
        insertPersonalDocument(
            PersonalDocument(
                id = 0L,
                type = PersonalDocumentType.fromDbValue(backup.type),
                countryCode = backup.countryCode,
                documentNumber = backup.documentNumber,
                fullName = backup.fullName,
                nationality = backup.nationality,
                issuedAt = backup.issuedAtEpochMs?.let(Instant::fromEpochMilliseconds),
                validUntil = backup.validUntilEpochMs?.let(Instant::fromEpochMilliseconds),
                notes = backup.notes,
                createdAt = Instant.fromEpochMilliseconds(backup.createdAtEpochMs),
            ),
        )

    private fun BackupRestoreTransactionScope.insertPlannedTrip(backup: BackupPlannedTrip): Long =
        insertPlannedTrip(
            PlannedTrip(
                id = 0L,
                countryCode = backup.countryCode,
                startDate = LocalDate.fromEpochDays(backup.startDateEpochDays.toInt()),
                endDate = LocalDate.fromEpochDays(backup.endDateEpochDays.toInt()),
                status = PlannedTripStatus.fromDbValue(backup.status),
                notes = backup.notes,
                createdAt = Instant.fromEpochMilliseconds(backup.createdAtEpochMs),
            ),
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
