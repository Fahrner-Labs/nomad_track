package com.fahrnerlabs.nomadtrack.backup

import android.net.Uri
import com.fahrnerlabs.nomadtrack.domain.backup.BackupInspection
import com.fahrnerlabs.nomadtrack.domain.backup.RestoreResult

/** The two read-only/importing operations the one restore flow calls. */
interface BackupGateway {
    suspend fun inspect(uri: Uri): Result<BackupInspection>
    suspend fun import(uri: Uri): Result<RestoreResult>
}
