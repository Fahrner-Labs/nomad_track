package com.fahrnerlabs.nomadtrack.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.domain.backup.BackupBuilder
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.backup.BackupEvidence
import com.fahrnerlabs.nomadtrack.domain.backup.BackupManifest
import com.fahrnerlabs.nomadtrack.domain.backup.BackupPersonalDocumentEvidence
import com.fahrnerlabs.nomadtrack.domain.backup.BackupPlannedTripEvidence
import com.fahrnerlabs.nomadtrack.domain.backup.BackupInspection
import com.fahrnerlabs.nomadtrack.domain.backup.BackupRestorer
import com.fahrnerlabs.nomadtrack.domain.backup.BackupSettingsStore
import com.fahrnerlabs.nomadtrack.domain.backup.applySettingsTo
import com.fahrnerlabs.nomadtrack.domain.backup.InspectBackup
import com.fahrnerlabs.nomadtrack.data.database.InMemoryDatabase
import com.fahrnerlabs.nomadtrack.domain.backup.BackupVisaEvidence
import com.fahrnerlabs.nomadtrack.domain.backup.RestoreResult
import com.fahrnerlabs.nomadtrack.domain.usecase.DocumentReminderStore
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderStore
import com.fahrnerlabs.nomadtrack.domain.usecase.TripVisaReminderStore
import com.fahrnerlabs.nomadtrack.domain.usecase.VisaReminderStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.time.Clock
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

private const val MANIFEST_NAME = "manifest.json"
private const val EVIDENCE_PREFIX = "evidence/"
private const val VISA_EVIDENCE_PREFIX = "visa_evidence/"
private const val PERSONAL_DOCUMENT_EVIDENCE_PREFIX = "personal_document_evidence/"
private const val PLANNED_TRIP_EVIDENCE_PREFIX = "planned_trip_evidence/"
private const val BUFFER_SIZE = 8 * 1024

data class BackupOperations(
    val backupBuilder: BackupBuilder,
    val backupRestorer: BackupRestorer,
    val inspectBackup: InspectBackup,
    val evidenceFileStore: EvidenceFileStore,
    val backupSettings: BackupSettingsStore,
)

class ReminderStoresCleanup(
    private val visaReminderStore: VisaReminderStore,
    private val documentReminderStore: DocumentReminderStore,
    private val tripVisaReminderStore: TripVisaReminderStore,
    private val limitReminderStore: LimitReminderStore,
) {
    suspend fun clearAll() {
        visaReminderStore.clearAll()
        documentReminderStore.clearAll()
        tripVisaReminderStore.clearAll()
        limitReminderStore.clearAll()
    }
}

class BackupController(
    private val context: Context,
    private val contentResolver: ContentResolver,
    private val operations: BackupOperations,
    private val userPreferences: UserPreferences,
    private val reminderStores: ReminderStoresCleanup,
    private val clock: Clock = Clock.System,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val json = Json { prettyPrint = true; encodeDefaults = true }
    private val log = Logger.withTag(TAG)

    suspend fun export(uri: Uri): Result<BackupSummary> = withContext(ioDispatcher) {
        runCatching {
            val manifest = operations.backupBuilder.build(settings = operations.backupSettings.snapshot())
            val stream = contentResolver.openOutputStream(uri)
                ?: error("Could not open output stream for $uri")
            stream.use { output ->
                ZipOutputStream(output.buffered()).use { zip ->
                    zip.putNextEntry(ZipEntry(MANIFEST_NAME))
                    zip.write(json.encodeToString(manifest).toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                    for (evidence in manifest.evidence) {
                        addFileEntry(zip, evidence.filePath)
                    }
                    for (visaEvidence in manifest.visaEvidence) {
                        addFileEntry(zip, visaEvidence.filePath)
                    }
                    for (documentEvidence in manifest.personalDocumentEvidence) {
                        addFileEntry(zip, documentEvidence.filePath)
                    }
                    for (tripEvidence in manifest.plannedTripEvidence) {
                        addFileEntry(zip, tripEvidence.filePath)
                    }
                }
            }
            userPreferences.setLastBackupAt(clock.now())
            BackupSummary(
                stays = manifest.stays.size,
                evidence = manifest.evidence.size,
                pings = manifest.pings.size,
                visas = manifest.visas.size,
                visaEvidence = manifest.visaEvidence.size,
                personalDocuments = manifest.personalDocuments.size,
                personalDocumentEvidence = manifest.personalDocumentEvidence.size,
                plannedTrips = manifest.plannedTrips.size,
            )
        }
    }

    suspend fun import(uri: Uri): Result<RestoreResult> = withContext(ioDispatcher) {
        runCatching {
            val cacheFile = stageToCache(uri)
            try {
                ZipFile(cacheFile).use { zipFile ->
                    val manifestEntry = zipFile.getEntry(MANIFEST_NAME)
                        ?: error("manifest.json missing — not a NomadTrack backup")
                    val manifestText = zipFile.getInputStream(manifestEntry).use {
                        it.readBytes().toString(Charsets.UTF_8)
                    }
                    val manifest: BackupManifest = json.decodeFromString(manifestText)
                    val result = operations.backupRestorer.restore(
                        manifest = manifest,
                        stayEvidenceFileResolver = { newStayId, backupEvidence ->
                            extractStayEvidence(zipFile, backupEvidence, newStayId)
                        },
                        visaEvidenceFileResolver = { newVisaId, backupEvidence ->
                            extractVisaEvidence(zipFile, backupEvidence, newVisaId)
                        },
                        personalDocumentEvidenceFileResolver = { newDocumentId, backupEvidence ->
                            extractPersonalDocumentEvidence(zipFile, backupEvidence, newDocumentId)
                        },
                        plannedTripEvidenceFileResolver = { newTripId, backupEvidence ->
                            extractPlannedTripEvidence(zipFile, backupEvidence, newTripId)
                        },
                    )
                    // Restore assigns fresh AUTOINCREMENT ids, so the reminder stores'
                    // per-id "last fired bucket" entries are stale: old keys leak
                    // forever and restored records would re-notify buckets the user
                    // already acknowledged. Start clean.
                    reminderStores.clearAll()
                    manifest.applySettingsTo(operations.backupSettings)
                    result
                }
            } finally {
                cacheFile.delete()
            }
        }
    }

    /**
     * Read-only dry run (backup checker): stages the archive, parses the
     * manifest with the same parser the restore uses, and hands it to
     * [InspectBackup], which replays the REAL restore into a throwaway
     * in-memory database. Nothing on the device changes.
     */
    suspend fun inspect(uri: Uri): Result<BackupInspection> = withContext(ioDispatcher) {
        runCatching {
            val cacheFile = stageToCache(uri)
            try {
                ZipFile(cacheFile).use { zipFile ->
                    val manifestEntry = zipFile.getEntry(MANIFEST_NAME)
                        ?: error("manifest.json missing — not a NomadTrack backup")
                    val manifestText = zipFile.getInputStream(manifestEntry).use {
                        it.readBytes().toString(Charsets.UTF_8)
                    }
                    val manifest: BackupManifest = json.decodeFromString(manifestText)
                    InMemoryDatabase(context).use { scratch ->
                        operations.inspectBackup.inspect(manifest, scratch.database) { path ->
                            zipFile.getEntry(path) != null
                        }
                    }
                }
            } finally {
                cacheFile.delete()
            }
        }
    }

    private fun stageToCache(uri: Uri): File {
        val cacheFile = File(context.cacheDir, "restore-${System.currentTimeMillis()}.zip")
        val input = contentResolver.openInputStream(uri)
            ?: error("Could not open input stream for $uri")
        input.use { src ->
            cacheFile.outputStream().use { dst ->
                src.copyTo(dst, BUFFER_SIZE)
            }
        }
        return cacheFile
    }

    private fun addFileEntry(zip: ZipOutputStream, relativePath: String) {
        val file = operations.evidenceFileStore.fileFor(relativePath)
        if (!file.exists()) return
        zip.putNextEntry(ZipEntry(relativePath))
        file.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
    }

    private fun extractStayEvidence(
        zipFile: ZipFile,
        backupEvidence: BackupEvidence,
        newStayId: Long,
    ): String? = extractFileEntry(
        zipFile = zipFile,
        backupFilePath = backupEvidence.filePath,
        newRelPath = "${EVIDENCE_PREFIX}$newStayId/${backupEvidence.filePath.substringAfterLast('/')}",
    )

    private fun extractVisaEvidence(
        zipFile: ZipFile,
        backupEvidence: BackupVisaEvidence,
        newVisaId: Long,
    ): String? = extractFileEntry(
        zipFile = zipFile,
        backupFilePath = backupEvidence.filePath,
        newRelPath = "${VISA_EVIDENCE_PREFIX}$newVisaId/${backupEvidence.filePath.substringAfterLast('/')}",
    )

    private fun extractPersonalDocumentEvidence(
        zipFile: ZipFile,
        backupEvidence: BackupPersonalDocumentEvidence,
        newDocumentId: Long,
    ): String? = extractFileEntry(
        zipFile = zipFile,
        backupFilePath = backupEvidence.filePath,
        newRelPath = "${PERSONAL_DOCUMENT_EVIDENCE_PREFIX}$newDocumentId/${backupEvidence.filePath.substringAfterLast('/')}",
    )

    private fun extractPlannedTripEvidence(
        zipFile: ZipFile,
        backupEvidence: BackupPlannedTripEvidence,
        newTripId: Long,
    ): String? = extractFileEntry(
        zipFile = zipFile,
        backupFilePath = backupEvidence.filePath,
        newRelPath = "${PLANNED_TRIP_EVIDENCE_PREFIX}$newTripId/${backupEvidence.filePath.substringAfterLast('/')}",
    )

    private fun extractFileEntry(
        zipFile: ZipFile,
        backupFilePath: String,
        newRelPath: String,
    ): String? {
        val entry = zipFile.getEntry(backupFilePath) ?: run {
            log.w { "evidence file missing in backup: $backupFilePath" }
            return null
        }
        val target = File(context.filesDir, newRelPath).apply { parentFile?.mkdirs() }
        zipFile.getInputStream(entry).use { src ->
            target.outputStream().use { dst ->
                src.copyTo(dst, BUFFER_SIZE)
            }
        }
        return newRelPath
    }

    private companion object {
        const val TAG = "Backup"
    }
}

data class BackupSummary(
    val stays: Int,
    val evidence: Int,
    val pings: Int,
    val visas: Int,
    val visaEvidence: Int,
    val personalDocuments: Int = 0,
    val personalDocumentEvidence: Int = 0,
    val plannedTrips: Int = 0,
)
