package com.fahrnerlabs.nomadtrack.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.domain.backup.BackupBuilder
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.backup.BackupEvidence
import com.fahrnerlabs.nomadtrack.domain.backup.BackupFailure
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
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForDocumentExpiryRemindersUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForExpiryRemindersUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForLimitRemindersUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForTripVisaRemindersUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.TripVisaReminderStore
import com.fahrnerlabs.nomadtrack.domain.usecase.VisaReminderStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import kotlin.time.Clock
import java.util.zip.ZipEntry
import java.util.zip.ZipException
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

/**
 * After a restore the old markers are keyed by the pre-restore record ids and are
 * stale. Clear them, then re-seed one marker per item from the restored data using the
 * restored settings, so steps already passed at restore time are recorded as sent
 * without notifying and only later steps fire.
 */
class ReminderStores(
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

class ReminderReseeder(
    private val stores: ReminderStores,
    private val scanForLimitReminders: ScanForLimitRemindersUseCase,
    private val scanForExpiryReminders: ScanForExpiryRemindersUseCase,
    private val scanForDocumentExpiryReminders: ScanForDocumentExpiryRemindersUseCase,
    private val scanForTripVisaReminders: ScanForTripVisaRemindersUseCase,
) {
    suspend fun resetAfterRestore() {
        stores.clearAll()
        scanForLimitReminders.seedMarkers()
        scanForExpiryReminders.seedMarkers()
        scanForDocumentExpiryReminders.seedMarkers()
        scanForTripVisaReminders.seedMarkers()
    }
}

class BackupController(
    private val context: Context,
    private val contentResolver: ContentResolver,
    private val operations: BackupOperations,
    private val userPreferences: UserPreferences,
    private val reminderReseeder: ReminderReseeder,
    private val clock: Clock = Clock.System,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BackupGateway {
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

    override suspend fun import(uri: Uri): Result<RestoreResult> = withContext(ioDispatcher) {
        runCatching {
            val cacheFile = stageToCache(uri)
            // Evidence files are extracted into a cache staging directory while the
            // single DB restore transaction is running, then promoted into filesDir only
            // after restore returns (commit). A rollback therefore never leaves evidence
            // files orphaned in their live directories.
            val stagingDir = File(context.cacheDir, "restore-staging-${System.nanoTime()}")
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
                            extractStayEvidence(zipFile, backupEvidence, newStayId, stagingDir)
                        },
                        visaEvidenceFileResolver = { newVisaId, backupEvidence ->
                            extractVisaEvidence(zipFile, backupEvidence, newVisaId, stagingDir)
                        },
                        personalDocumentEvidenceFileResolver = { newDocumentId, backupEvidence ->
                            extractPersonalDocumentEvidence(zipFile, backupEvidence, newDocumentId, stagingDir)
                        },
                        plannedTripEvidenceFileResolver = { newTripId, backupEvidence ->
                            extractPlannedTripEvidence(zipFile, backupEvidence, newTripId, stagingDir)
                        },
                    )
                    promoteStagedEvidence(stagingDir)
                    manifest.applySettingsTo(operations.backupSettings)
                    reminderReseeder.resetAfterRestore()
                    result
                }
            } finally {
                stagingDir.deleteRecursively()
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
    override suspend fun inspect(uri: Uri): Result<BackupInspection> = withContext(ioDispatcher) {
        runCatching { inspectArchive(uri) }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { error ->
                if (error is CancellationException) throw error
                val failure = (error as? BackupInspectionException)?.failure
                    ?: BackupFailure.Unknown(technicalDetail = error.message)
                logFailure(failure)
                Result.failure(
                    if (error is BackupInspectionException) error
                    else BackupInspectionException(failure, error),
                )
            },
        )
    }

    private suspend fun inspectArchive(uri: Uri): BackupInspection {
        val cacheFile = try {
            stageToCache(uri)
        } catch (error: IOException) {
            fail(BackupFailure.UnreadableFile(technicalDetail = error.message), error)
        } catch (error: SecurityException) {
            fail(BackupFailure.UnreadableFile(technicalDetail = error.message), error)
        }
        try {
            return readInspection(cacheFile)
        } finally {
            cacheFile.delete()
        }
    }

    private suspend fun readInspection(cacheFile: File): BackupInspection {
        val zipFile = try {
            ZipFile(cacheFile)
        } catch (error: ZipException) {
            val failure = if (cacheFile.length() == 0L || error.message == "zip file is empty") {
                BackupFailure.EmptyFile(technicalDetail = error.message ?: error.toString())
            } else {
                BackupFailure.NotAnArchive(technicalDetail = error.message ?: error.toString())
            }
            fail(failure, error)
        } catch (error: IOException) {
            fail(BackupFailure.UnreadableFile(technicalDetail = error.message), error)
        }
        zipFile.use { zip ->
            val manifestEntry = zip.getEntry(MANIFEST_NAME)
                ?: fail(
                    BackupFailure.MissingManifest(
                        technicalDetail = "manifest.json missing — not a NomadTrack backup",
                    ),
                )
            val manifestText = try {
                zip.getInputStream(manifestEntry).use { it.readBytes().toString(Charsets.UTF_8) }
            } catch (error: IOException) {
                fail(
                    BackupFailure.NotAnArchive(technicalDetail = error.message ?: error.toString()),
                    error,
                )
            }
            val manifest: BackupManifest = try {
                json.decodeFromString(manifestText)
            } catch (error: SerializationException) {
                fail(BackupFailure.InvalidManifest(technicalDetail = error.message), error)
            } catch (error: IllegalArgumentException) {
                fail(BackupFailure.InvalidManifest(technicalDetail = error.message), error)
            }
            val inspection = InMemoryDatabase(context).use { scratch ->
                operations.inspectBackup.inspect(manifest, scratch.database) { path ->
                    zip.getEntry(path) != null
                }
            }
            inspection.failure?.let(::logFailure)
            return inspection
        }
    }

    private fun fail(failure: BackupFailure, cause: Throwable? = null): Nothing =
        throw BackupInspectionException(failure, cause)

    private fun logFailure(failure: BackupFailure) {
        val label = when (failure) {
            is BackupFailure.UnreadableFile -> "unreadable_file"
            is BackupFailure.EmptyFile -> "empty_file"
            is BackupFailure.NotAnArchive -> "not_an_archive"
            is BackupFailure.MissingManifest -> "missing_manifest"
            is BackupFailure.InvalidManifest -> "invalid_manifest"
            is BackupFailure.UnsupportedFormat -> "unsupported_format"
            is BackupFailure.RestoreFailed -> "restore_failed"
            is BackupFailure.Unknown -> "unknown"
        }
        val detail = when (failure) {
            is BackupFailure.UnreadableFile,
            is BackupFailure.InvalidManifest,
            is BackupFailure.Unknown -> null
            else -> failure.technicalDetail
        }
        log.w {
            if (detail.isNullOrBlank()) {
                "backup inspection failed: $label"
            } else {
                "backup inspection failed: $label — $detail"
            }
        }
    }

    private fun stageToCache(uri: Uri): File {
        val cacheFile = File(context.cacheDir, "restore-${System.currentTimeMillis()}.zip")
        val input = contentResolver.openInputStream(uri)
            ?: throw IOException("Could not open input stream for $uri")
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
        stagingDir: File,
    ): String? = extractFileEntry(
        zipFile = zipFile,
        backupFilePath = backupEvidence.filePath,
        newRelPath = "${EVIDENCE_PREFIX}$newStayId/${backupEvidence.filePath.substringAfterLast('/')}",
        stagingDir = stagingDir,
    )

    private fun extractVisaEvidence(
        zipFile: ZipFile,
        backupEvidence: BackupVisaEvidence,
        newVisaId: Long,
        stagingDir: File,
    ): String? = extractFileEntry(
        zipFile = zipFile,
        backupFilePath = backupEvidence.filePath,
        newRelPath = "${VISA_EVIDENCE_PREFIX}$newVisaId/${backupEvidence.filePath.substringAfterLast('/')}",
        stagingDir = stagingDir,
    )

    private fun extractPersonalDocumentEvidence(
        zipFile: ZipFile,
        backupEvidence: BackupPersonalDocumentEvidence,
        newDocumentId: Long,
        stagingDir: File,
    ): String? = extractFileEntry(
        zipFile = zipFile,
        backupFilePath = backupEvidence.filePath,
        newRelPath = "${PERSONAL_DOCUMENT_EVIDENCE_PREFIX}$newDocumentId/${backupEvidence.filePath.substringAfterLast('/')}",
        stagingDir = stagingDir,
    )

    private fun extractPlannedTripEvidence(
        zipFile: ZipFile,
        backupEvidence: BackupPlannedTripEvidence,
        newTripId: Long,
        stagingDir: File,
    ): String? = extractFileEntry(
        zipFile = zipFile,
        backupFilePath = backupEvidence.filePath,
        newRelPath = "${PLANNED_TRIP_EVIDENCE_PREFIX}$newTripId/${backupEvidence.filePath.substringAfterLast('/')}",
        stagingDir = stagingDir,
    )

    private fun extractFileEntry(
        zipFile: ZipFile,
        backupFilePath: String,
        newRelPath: String,
        stagingDir: File,
    ): String? {
        val entry = zipFile.getEntry(backupFilePath) ?: run {
            log.w { "evidence file missing in backup: $backupFilePath" }
            return null
        }
        val target = File(stagingDir, newRelPath).apply { parentFile?.mkdirs() }
        zipFile.getInputStream(entry).use { src ->
            target.outputStream().use { dst ->
                src.copyTo(dst, BUFFER_SIZE)
            }
        }
        return newRelPath
    }

    private fun promoteStagedEvidence(stagingDir: File) {
        if (!stagingDir.exists()) return
        stagingDir.walkTopDown().filter { it.isFile }.forEach { source ->
            val relativePath = source.relativeTo(stagingDir).path
            val target = File(context.filesDir, relativePath)
            target.parentFile?.mkdirs()
            if (!source.renameTo(target)) {
                source.copyTo(target, overwrite = true)
                source.delete()
            }
        }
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
