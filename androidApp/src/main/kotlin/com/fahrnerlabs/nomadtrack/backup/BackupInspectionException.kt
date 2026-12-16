package com.fahrnerlabs.nomadtrack.backup

import com.fahrnerlabs.nomadtrack.domain.backup.BackupFailure

class BackupInspectionException(
    val failure: BackupFailure,
    cause: Throwable? = null,
) : Exception(failure.technicalDetail, cause)

fun Throwable.toBackupFailure(): BackupFailure =
    (this as? BackupInspectionException)?.failure ?: BackupFailure.Unknown(technicalDetail = message)
