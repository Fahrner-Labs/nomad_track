package com.fahrnerlabs.nomadtrack.domain.backup

import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import kotlin.time.Clock
import kotlin.time.Instant

class BackupBuilder(
    private val stayRepository: CountryStayRepository,
    private val evidenceRepository: EvidenceRepository,
    private val pingRepository: LocationPingRepository,
    private val clock: Clock = Clock.System,
) {
    suspend fun build(now: Instant = clock.now()): BackupManifest {
        val stays = stayRepository.getAll().map {
            BackupStay(
                id = it.id,
                countryCode = it.countryCode,
                entryAtEpochMs = it.entryAt.toEpochMilliseconds(),
                exitAtEpochMs = it.exitAt?.toEpochMilliseconds(),
                entryLat = it.entryLat,
                entryLng = it.entryLng,
                exitLat = it.exitLat,
                exitLng = it.exitLng,
                confidence = it.confidence.dbValue,
                notes = it.notes,
            )
        }
        val evidence = evidenceRepository.getAll().map {
            BackupEvidence(
                id = it.id,
                stayId = it.stayId,
                type = it.type.dbValue,
                filePath = it.filePath,
                createdAtEpochMs = it.createdAt.toEpochMilliseconds(),
            )
        }
        val pings = pingRepository.getAll().map {
            BackupPing(
                id = it.id,
                timestampEpochMs = it.timestamp.toEpochMilliseconds(),
                latitude = it.latitude,
                longitude = it.longitude,
                accuracyMeters = it.accuracyMeters,
                countryCode = it.countryCode,
                source = it.source.dbValue,
            )
        }
        return BackupManifest(
            exportedAtEpochMs = now.toEpochMilliseconds(),
            stays = stays,
            evidence = evidence,
            pings = pings,
        )
    }
}
