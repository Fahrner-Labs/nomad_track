package com.fahrnerlabs.nomadtrack.backup

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    private val log = Logger.withTag(TAG)
    private val backupController: BackupController by inject()
    private val userPreferences: UserPreferences by inject()

    override suspend fun doWork(): Result {
        if (!userPreferences.autoBackupEnabled.value) return Result.success()
        val folderUriString = userPreferences.autoBackupFolderUri.value ?: run {
            log.w { "auto-backup enabled but no folder URI set" }
            return Result.failure()
        }
        val tree = runCatching { Uri.parse(folderUriString) }.getOrNull() ?: run {
            log.w { "auto-backup folder URI unparseable: $folderUriString" }
            return Result.failure()
        }
        val documentTree = DocumentFile.fromTreeUri(applicationContext, tree) ?: run {
            log.w { "auto-backup folder URI no longer accessible (permission revoked?)" }
            return Result.failure()
        }
        val timestamp = SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US).format(Date())
        val fileName = "nomadtrack-backup-$timestamp.zip"
        val target = documentTree.createFile("application/zip", fileName) ?: run {
            log.w { "could not create $fileName in auto-backup folder" }
            return Result.retry()
        }
        return backupController.export(target.uri).fold(
            onSuccess = {
                log.i { "auto-backup wrote $fileName (${it.stays} stays, ${it.evidence} evidence)" }
                Result.success()
            },
            onFailure = { error ->
                log.e(error) { "auto-backup failed" }
                target.delete()
                Result.retry()
            },
        )
    }

    private companion object {
        const val TAG = "AutoBackup"
    }
}
