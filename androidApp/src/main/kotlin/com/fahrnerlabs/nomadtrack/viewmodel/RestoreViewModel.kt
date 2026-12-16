package com.fahrnerlabs.nomadtrack.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.backup.BackupGateway
import com.fahrnerlabs.nomadtrack.backup.BackupInspectionException
import com.fahrnerlabs.nomadtrack.backup.UserDataPresence
import com.fahrnerlabs.nomadtrack.backup.hasDataOrAssumePresent
import com.fahrnerlabs.nomadtrack.domain.backup.BACKUP_FORMAT_VERSION
import com.fahrnerlabs.nomadtrack.domain.backup.BackupFailure
import com.fahrnerlabs.nomadtrack.domain.backup.BackupInspection
import com.fahrnerlabs.nomadtrack.domain.backup.RestoreResult
import com.fahrnerlabs.nomadtrack.ui.model.RestoreFailure
import com.fahrnerlabs.nomadtrack.ui.model.RestoreFailureAction
import com.fahrnerlabs.nomadtrack.ui.model.RestoreFailureKind
import com.fahrnerlabs.nomadtrack.ui.model.RestoreUiState
import com.fahrnerlabs.nomadtrack.ui.model.RestoredCounts
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.FileNotFoundException
import java.util.zip.ZipException

/**
 * The single restore flow shared by onboarding and Settings: pick a backup,
 * dry-run it into the mockup's summary/confirm screen, import it atomically,
 * then show the done screen or the revised failure screen. Owns no restore
 * logic of its own — [BackupGateway.inspect] and [BackupGateway.import] are
 * the same BackupController calls the old Settings restore used.
 */
class RestoreViewModel(
    private val backup: BackupGateway,
    private val userDataPresence: UserDataPresence,
    private val fileNameOf: (Uri) -> String,
) : ViewModel() {

    private val _state = MutableStateFlow<RestoreUiState>(RestoreUiState.Idle)
    val state: StateFlow<RestoreUiState> = _state.asStateFlow()

    private var uri: Uri? = null
    private var inspection: BackupInspection? = null
    private var databaseNotEmpty: Boolean = false
    private var checkingJob: Job? = null

    fun inspect(uri: Uri) {
        checkingJob?.cancel()
        this.uri = uri
        inspection = null
        val fileName = safeFileName(uri)
        databaseNotEmpty = false
        _state.value = RestoreUiState.Checking(fileName)
        checkingJob = viewModelScope.launch {
            val hasData = userDataPresence.hasDataOrAssumePresent()
            databaseNotEmpty = hasData
            backup.inspect(uri).fold(
                onSuccess = { inspected ->
                    inspection = inspected
                    handleInspection(fileName, inspected, hasData)
                },
                onFailure = { error ->
                    _state.value = RestoreUiState.Failed(
                        fileName = fileName,
                        failure = classifyInspectError(error),
                        databaseNotEmpty = hasData,
                    )
                },
            )
        }
    }

    fun confirm() {
        val summary = _state.value as? RestoreUiState.Summary ?: return
        val currentUri = uri ?: return
        val inspected = summary.inspection
        inspection = inspected
        runImport(summary.fileName, inspected, currentUri)
    }

    fun retry() {
        val failed = _state.value as? RestoreUiState.Failed ?: return
        if (failed.failure.action != RestoreFailureAction.RETRY) return
        val currentUri = uri ?: return
        val inspected = inspection
        if (inspected != null) {
            runImport(failed.fileName, inspected, currentUri)
        } else {
            inspect(currentUri)
        }
    }

    private fun runImport(fileName: String, inspected: BackupInspection, currentUri: Uri) {
        _state.value = RestoreUiState.Restoring(fileName, inspected)
        viewModelScope.launch {
            backup.import(currentUri).fold(
                onSuccess = { restored ->
                    _state.value = RestoreUiState.Done(
                        fileName = fileName,
                        inspection = inspected,
                        counts = restored.toCounts(),
                    )
                },
                onFailure = { error ->
                    _state.value = RestoreUiState.Failed(
                        fileName = fileName,
                        failure = classifyError(error),
                        databaseNotEmpty = databaseNotEmpty,
                    )
                },
            )
        }
    }

    fun cancel() {
        if (_state.value !is RestoreUiState.Checking) return
        checkingJob?.cancel()
        checkingJob = null
        _state.value = RestoreUiState.Idle
    }

    private fun handleInspection(fileName: String, inspected: BackupInspection, hasData: Boolean) {
        val failure = inspected.failure
        when {
            !inspected.supported -> {
                val formatVersion = (failure as? BackupFailure.UnsupportedFormat)?.version
                    ?: inspected.formatVersion
                val kind = if (formatVersion > BACKUP_FORMAT_VERSION) {
                    RestoreFailureKind.NEWER_FORMAT
                } else {
                    RestoreFailureKind.INVALID
                }
                _state.value = RestoreUiState.Failed(
                    fileName = fileName,
                    failure = RestoreFailure(
                        kind = kind,
                        technicalDetails = failure?.technicalDetail,
                        backupFormatVersion = formatVersion,
                    ),
                    databaseNotEmpty = hasData,
                )
            }
            failure != null -> {
                _state.value = RestoreUiState.Failed(
                    fileName = fileName,
                    failure = classifyBackupFailure(failure),
                    databaseNotEmpty = hasData,
                )
            }
            inspected.hasNoRecords() -> {
                _state.value = RestoreUiState.Failed(
                    fileName = fileName,
                    failure = RestoreFailure(RestoreFailureKind.NO_DATA),
                    databaseNotEmpty = hasData,
                )
            }
            else -> {
                _state.value = RestoreUiState.Summary(
                    fileName = fileName,
                    inspection = inspected,
                    databaseNotEmpty = hasData,
                )
            }
        }
    }

    private fun BackupInspection.hasNoRecords(): Boolean =
        staysDerived == 0 &&
            crossings == 0 &&
            pings == 0 &&
            visas == 0 &&
            personalDocuments == 0 &&
            plannedTrips == 0 &&
            evidenceRows == 0

    private fun RestoreResult.toCounts() = RestoredCounts(
        stays = staysRestored,
        crossings = crossingsRestored,
        documents = personalDocumentsRestored,
        trips = plannedTripsRestored,
    )

    private fun classifyInspectError(error: Throwable): RestoreFailure =
        (error as? BackupInspectionException)?.let { classifyBackupFailure(it.failure, error) }
            ?: classifyError(error)

    private fun classifyBackupFailure(
        failure: BackupFailure,
        error: Throwable? = null,
    ): RestoreFailure {
        val kind = when (failure) {
            is BackupFailure.UnreadableFile -> RestoreFailureKind.ACCESS
            is BackupFailure.EmptyFile -> RestoreFailureKind.EMPTY_FILE
            is BackupFailure.NotAnArchive,
            is BackupFailure.MissingManifest,
            is BackupFailure.InvalidManifest,
            is BackupFailure.RestoreFailed,
            -> RestoreFailureKind.INVALID
            is BackupFailure.UnsupportedFormat -> if (failure.version > BACKUP_FORMAT_VERSION) {
                RestoreFailureKind.NEWER_FORMAT
            } else {
                RestoreFailureKind.INVALID
            }
            is BackupFailure.Unknown -> RestoreFailureKind.UNKNOWN
        }
        return RestoreFailure(
            kind = kind,
            technicalDetails = failure.technicalDetail ?: error?.toString(),
            backupFormatVersion = (failure as? BackupFailure.UnsupportedFormat)?.version
                ?.takeIf { kind == RestoreFailureKind.NEWER_FORMAT },
        )
    }

    private fun classifyError(error: Throwable): RestoreFailure {
        val message = error.message.orEmpty()
        val kind = when {
            error is ZipException && isZipEmpty(error) -> RestoreFailureKind.EMPTY_FILE
            isStorageMessage(message) -> RestoreFailureKind.STORAGE
            error is FileNotFoundException || error is SecurityException -> RestoreFailureKind.ACCESS
            isAccessMessage(message) -> RestoreFailureKind.ACCESS
            isInvalidMessage(message) -> RestoreFailureKind.INVALID
            error is ZipException -> RestoreFailureKind.INVALID
            else -> RestoreFailureKind.UNKNOWN
        }
        return RestoreFailure(
            kind = kind,
            technicalDetails = error.toString(),
        )
    }

    private fun isStorageMessage(message: String): Boolean =
        message.contains("No space left", ignoreCase = true) ||
            message.contains("ENOSPC", ignoreCase = true) ||
            message.contains("disk full", ignoreCase = true) ||
            message.contains("out of space", ignoreCase = true)

    private fun isAccessMessage(message: String): Boolean =
        message.contains("open failed", ignoreCase = true) ||
            message.contains("ENOENT", ignoreCase = true) ||
            message.contains("EACCES", ignoreCase = true) ||
            message.contains("Could not open input stream", ignoreCase = true) ||
            message.contains("Permission denied", ignoreCase = true)

    private fun isInvalidMessage(message: String): Boolean =
        message.contains("zip END header", ignoreCase = true) ||
            message.contains("not a NomadTrack backup", ignoreCase = true) ||
            message.contains("manifest.json missing", ignoreCase = true) ||
            message.contains("Unexpected JSON token", ignoreCase = true) ||
            message.contains("Failed to parse", ignoreCase = true) ||
            message.contains("Serializer for", ignoreCase = true) ||
            message.contains("JsonDecodingException", ignoreCase = true)

    private fun isZipEmpty(error: ZipException): Boolean =
        error.message.orEmpty().contains("zip file is empty", ignoreCase = true)

    private fun safeFileName(uri: Uri): String =
        runCatching { fileNameOf(uri) }.getOrNull().orEmpty().ifBlank {
            uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: DEFAULT_FILE_NAME
        }

    private companion object {
        const val DEFAULT_FILE_NAME = "nomadtrack-backup.zip"
    }
}
