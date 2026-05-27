package com.fahrnerlabs.nomadtrack.domain.backup

import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import kotlin.time.Instant

/**
 * Restore is destructive: clears all stays, evidence, and pings, then re-inserts from the
 * manifest. New stay IDs are assigned during insert; [evidenceFileResolver] is called per
 * evidence row with (newStayId, oldFilePath) and should return the new on-disk relative
 * path the file landed at (or null to skip that row if extraction failed).
 */
class BackupRestorer(
    private val stayRepository: CountryStayRepository,
    private val evidenceRepository: EvidenceRepository,
    private val pingRepository: LocationPingRepository,
) {
    suspend fun restore(
        manifest: BackupManifest,
        evidenceFileResolver: suspend (newStayId: Long, backupEvidence: BackupEvidence) -> String?,
    ): RestoreResult {
        require(manifest.formatVersion == BACKUP_FORMAT_VERSION) {
            "Unsupported backup format ${manifest.formatVersion}"
        }
        evidenceRepository.deleteAll()
        stayRepository.deleteAll()
        pingRepository.deleteAll()

        val stayIdMap = HashMap<Long, Long>(manifest.stays.size)
        for (backup in manifest.stays) {
            val newId = insertStay(backup)
            stayIdMap[backup.id] = newId
        }

        var evidenceRestored = 0
        for (backup in manifest.evidence) {
            val newStayId = stayIdMap[backup.stayId] ?: continue
            val newFilePath = evidenceFileResolver(newStayId, backup) ?: continue
            evidenceRepository.insert(
                stayId = newStayId,
                type = EvidenceType.fromDbValue(backup.type),
                filePath = newFilePath,
                createdAt = Instant.fromEpochMilliseconds(backup.createdAtEpochMs),
            )
            evidenceRestored++
        }

        for (backup in manifest.pings) {
            pingRepository.insert(
                timestamp = Instant.fromEpochMilliseconds(backup.timestampEpochMs),
                latitude = backup.latitude,
                longitude = backup.longitude,
                accuracyMeters = backup.accuracyMeters,
                countryCode = backup.countryCode,
                source = PingSource.fromDbValue(backup.source),
            )
        }
        return RestoreResult(
            staysRestored = stayIdMap.size,
            evidenceRestored = evidenceRestored,
            pingsRestored = manifest.pings.size,
        )
    }

    private suspend fun insertStay(backup: BackupStay): Long {
        val entry = Instant.fromEpochMilliseconds(backup.entryAtEpochMs)
        val confidence = StayConfidence.fromDbValue(backup.confidence)
        return if (backup.exitAtEpochMs == null) {
            stayRepository.insertOpenStay(
                countryCode = backup.countryCode,
                entryAt = entry,
                entryLat = backup.entryLat,
                entryLng = backup.entryLng,
                confidence = confidence,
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
            )
        }
    }
}

data class RestoreResult(
    val staysRestored: Int,
    val evidenceRestored: Int,
    val pingsRestored: Int,
)
