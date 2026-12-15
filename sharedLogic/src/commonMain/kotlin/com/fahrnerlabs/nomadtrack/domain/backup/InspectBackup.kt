package com.fahrnerlabs.nomadtrack.domain.backup

import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightBorderCrossingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightCountryStayRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightLocationPingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPersonalDocumentEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPingChainRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPlannedTripRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightVisaEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightVisaRepository
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainVerification
import com.fahrnerlabs.nomadtrack.domain.integrity.Hasher
import com.fahrnerlabs.nomadtrack.domain.integrity.VerifyPingChainUseCase
import kotlin.time.Instant

/**
 * What a backup contains and whether it would restore — WITHOUT touching
 * live data. Produced by [InspectBackup], which is deliberately not a
 * re-implementation of the parsing rules: it runs the REAL [BackupRestorer]
 * against a throwaway database, so "restorable" means this exact restore
 * succeeded, version gates, id remaps, foreign keys and all.
 */
data class BackupInspection(
    val formatVersion: Int,
    val supported: Boolean,
    val exportedAt: Instant,
    val crossings: Int,
    val staysDerived: Int,
    val pings: Int,
    val evidenceRows: Int,
    /** Evidence files (all three kinds) actually present in the archive. */
    val evidenceFilesPresent: Int,
    val evidenceFilesMissing: Int,
    val visas: Int,
    val personalDocuments: Int,
    val plannedTrips: Int,
    val chainDays: Int,
    val settingsIncluded: Boolean,
    /** Chain re-verified from the backup's own pings; null = no chain (pre-v6). */
    val chain: ChainVerification?,
    val firstCrossingAt: Instant?,
    val lastCrossingAt: Instant?,
    /** Non-null when the dry-run restore failed; the message is the reason. */
    val error: String? = null,
) {
    val restorable: Boolean get() = supported && error == null
}

class InspectBackup(private val hasher: Hasher) {

    /**
     * Dry-runs [manifest] into [scratchDatabase] (a fresh, throwaway DB the
     * caller creates and closes) and reports what happened. [fileExists]
     * answers whether an archive entry is present — files are never
     * extracted, only counted.
     */
    suspend fun inspect(
        manifest: BackupManifest,
        scratchDatabase: NomadTrackDatabase,
        fileExists: (String) -> Boolean,
    ): BackupInspection {
        val exportedAt = Instant.fromEpochMilliseconds(manifest.exportedAtEpochMs)
        val evidenceRows = manifest.evidence.size +
            manifest.visaEvidence.size +
            manifest.personalDocumentEvidence.size +
            manifest.plannedTripEvidence.size

        fun base(error: String? = null, supported: Boolean = true) = BackupInspection(
            formatVersion = manifest.formatVersion,
            supported = supported,
            exportedAt = exportedAt,
            crossings = manifest.crossings.size,
            staysDerived = 0,
            pings = manifest.pings.size,
            evidenceRows = evidenceRows,
            evidenceFilesPresent = 0,
            evidenceFilesMissing = 0,
            visas = manifest.visas.size,
            personalDocuments = manifest.personalDocuments.size,
            plannedTrips = manifest.plannedTrips.size,
            chainDays = manifest.pingChain.size,
            settingsIncluded = manifest.formatVersion >= BACKUP_SETTINGS_FORMAT_VERSION &&
                manifest.settings != null,
            chain = null,
            firstCrossingAt = null,
            lastCrossingAt = null,
            error = error,
        )

        if (manifest.formatVersion !in 1..BACKUP_FORMAT_VERSION) {
            return base(
                supported = false,
                error = "Format v${manifest.formatVersion} is newer than this app understands " +
                    "(up to v$BACKUP_FORMAT_VERSION) — update the app before restoring.",
            )
        }

        // The same repository stack the real restore uses, over the scratch DB.
        val crossings = SqlDelightBorderCrossingRepository(scratchDatabase)
        val stays = SqlDelightCountryStayRepository(scratchDatabase, crossings)
        val pings = SqlDelightLocationPingRepository(scratchDatabase)
        val chainRepo = SqlDelightPingChainRepository(scratchDatabase)
        val plannedTrips = SqlDelightPlannedTripRepository(scratchDatabase)
        val restorer = BackupRestorer(
            stayRepository = stays,
            evidenceRepository = SqlDelightEvidenceRepository(scratchDatabase),
            pingRepository = pings,
            visaRepository = SqlDelightVisaRepository(scratchDatabase),
            visaEvidenceRepository = SqlDelightVisaEvidenceRepository(scratchDatabase),
            personalDocumentRepository = SqlDelightPersonalDocumentRepository(scratchDatabase),
            personalDocumentEvidenceRepository = SqlDelightPersonalDocumentEvidenceRepository(scratchDatabase),
            crossingsRepository = crossings,
            chainRepository = chainRepo,
            plannedTripRepository = plannedTrips,
        )

        var present = 0
        var missing = 0
        val presence: (String) -> String? = { path ->
            if (fileExists(path)) {
                present++
                path // "extracted" to its own name — nothing is written
            } else {
                missing++
                null
            }
        }

        val result = runCatching {
            restorer.restore(
                manifest = manifest,
                stayEvidenceFileResolver = { _, e -> presence(e.filePath) },
                visaEvidenceFileResolver = { _, e -> presence(e.filePath) },
                personalDocumentEvidenceFileResolver = { _, e -> presence(e.filePath) },
                plannedTripEvidenceFileResolver = { _, e -> presence(e.filePath) },
            )
        }.getOrElse { failure ->
            return base(error = failure.message ?: "Restore failed").copy(
                evidenceFilesPresent = present,
                evidenceFilesMissing = missing,
            )
        }

        val restoredCrossings = crossings.getAll()
        val chainDays = chainRepo.count().toInt()
        return BackupInspection(
            formatVersion = manifest.formatVersion,
            supported = true,
            exportedAt = exportedAt,
            crossings = restoredCrossings.size,
            staysDerived = result.staysRestored,
            pings = result.pingsRestored,
            evidenceRows = evidenceRows,
            evidenceFilesPresent = present,
            evidenceFilesMissing = missing,
            visas = result.visasRestored,
            personalDocuments = result.personalDocumentsRestored,
            plannedTrips = result.plannedTripsRestored,
            chainDays = chainDays,
            settingsIncluded = manifest.formatVersion >= BACKUP_SETTINGS_FORMAT_VERSION &&
                manifest.settings != null,
            chain = if (chainDays > 0) {
                VerifyPingChainUseCase(pings, chainRepo, hasher)()
            } else {
                null
            },
            firstCrossingAt = restoredCrossings.minOfOrNull { it.departureAt },
            lastCrossingAt = restoredCrossings.maxOfOrNull { it.departureAt },
        )
    }
}
