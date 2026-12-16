package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable
import com.fahrnerlabs.nomadtrack.domain.backup.BackupInspection

enum class RestoreFailureKind {
    STORAGE,
    ACCESS,
    INVALID,
    EMPTY_FILE,
    NEWER_FORMAT,
    NO_DATA,
    UNKNOWN,
}

enum class RestoreFailureAction {
    RETRY,
    CHOOSE_FILE_AGAIN,
    CHOOSE_ANOTHER_FILE,
}

@Immutable
data class RestoreFailure(
    val kind: RestoreFailureKind,
    val technicalDetails: String? = null,
    val backupFormatVersion: Int? = null,
) {
    val action: RestoreFailureAction
        get() = when (kind) {
            RestoreFailureKind.STORAGE, RestoreFailureKind.UNKNOWN -> RestoreFailureAction.RETRY
            RestoreFailureKind.ACCESS -> RestoreFailureAction.CHOOSE_FILE_AGAIN
            RestoreFailureKind.INVALID,
            RestoreFailureKind.EMPTY_FILE,
            RestoreFailureKind.NEWER_FORMAT,
            RestoreFailureKind.NO_DATA,
            -> RestoreFailureAction.CHOOSE_ANOTHER_FILE
        }

    val dataUndone: Boolean
        get() = kind == RestoreFailureKind.STORAGE || kind == RestoreFailureKind.UNKNOWN
}

@Immutable
data class RestoredCounts(
    val stays: Int,
    val crossings: Int,
    val documents: Int,
    val trips: Int,
)

sealed interface RestoreUiState {
    data object Idle : RestoreUiState

    data class Checking(val fileName: String) : RestoreUiState

    data class Summary(
        val fileName: String,
        val inspection: BackupInspection,
        val databaseNotEmpty: Boolean,
    ) : RestoreUiState

    data class Restoring(
        val fileName: String,
        val inspection: BackupInspection,
    ) : RestoreUiState

    data class Done(
        val fileName: String,
        val inspection: BackupInspection,
        val counts: RestoredCounts,
    ) : RestoreUiState

    data class Failed(
        val fileName: String,
        val failure: RestoreFailure,
        val databaseNotEmpty: Boolean,
    ) : RestoreUiState
}
