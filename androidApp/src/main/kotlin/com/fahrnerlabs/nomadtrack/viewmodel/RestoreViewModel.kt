package com.fahrnerlabs.nomadtrack.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.backup.BackupGateway
import com.fahrnerlabs.nomadtrack.backup.UserDataPresence
import com.fahrnerlabs.nomadtrack.domain.backup.BACKUP_FORMAT_VERSION
import com.fahrnerlabs.nomadtrack.domain.backup.BackupInspection
import com.fahrnerlabs.nomadtrack.domain.backup.RestoreResult
import com.fahrnerlabs.nomadtrack.ui.model.RestoreFailure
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
            val hasData = runCatching { userDataPresence.hasData() }.getOrDefault(false)
            databaseNotEmpty = hasData
            backup.inspect(uri).fold(
                onSuccess = { inspected ->
                    inspection = inspected
                    handleInspection(fileName, inspected, hasData)
                },
                onFailure = { error ->
                    _state.value = RestoreUiState.Failed(
                        fileName = fileName,
                        failure = classifyError(error),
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
        _state.value = RestoreUiState.Restoring(summary.fileName, inspected)
        viewModelScope.launch {
            backup.import(currentUri).fold(
                onSuccess = { restored ->
                    _state.value = RestoreUiState.Done(
                        fileName = summary.fileName,
                        inspection = inspected,
                        counts = restored.toCounts(),
                    )
                },
                onFailure = { error ->
                    _state.value = RestoreUiState.Failed(
                        fileName = summary.fileName,
                        failure = classifyError(error),
                        databaseNotEmpty = databaseNotEmpty,
                    )
                },
            )
        }
    }

    fun retry() {
        val failed = _state.value as? RestoreUiState.Failed ?: return
        if (failed.failure.action != com.fahrnerlabs.nomadtrack.ui.model.RestoreFailureAction.RETRY) return
        val currentUri = uri ?: return
        val inspected = inspection
        if (inspected != null) {
            _state.value = RestoreUiState.Restoring(failed.fileName, inspected)
            viewModelScope.launch {
                backup.import(currentUri).fold(
                    onSuccess = { restored ->
                        _state.value = RestoreUiState.Done(
                            fileName = failed.fileName,
                            inspection = inspected,
                            counts = restored.toCounts(),
                        )
                    },
                    onFailure = { error ->
                        _state.value = RestoreUiState.Failed(
                            fileName = failed.fileName,
                            failure = classifyError(error),
                            databaseNotEmpty = databaseNotEmpty,
                        )
                    },
                )
            }
        } else {
            inspect(currentUri)
        }
    }

    fun cancel() {
        if (_state.value !is RestoreUiState.Checking) return
        checkingJob?.cancel()
        checkingJob = null
        _state.value = RestoreUiState.Idle
    }

    private fun handleInspection(fileName: String, inspected: BackupInspection, hasData: Boolean) {
        val error = inspected.error
        when {
            !inspected.supported -> {
                val kind = if (inspected.formatVersion > BACKUP_FORMAT_VERSION) {
                    RestoreFailureKind.NEWER_FORMAT
                } else {
                    RestoreFailureKind.INVALID
                }
                _state.value = RestoreUiState.Failed(
                    fileName = fileName,
                    failure = RestoreFailure(
                        kind = kind,
                        technicalDetails = error,
                        backupFormatVersion = inspected.formatVersion,
                    ),
                    databaseNotEmpty = hasData,
                )
            }
            error != null -> {
                _state.value = RestoreUiState.Failed(
                    fileName = fileName,
                    failure = classifyMessage(error),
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

    private fun classifyMessage(message: String): RestoreFailure {
        val kind = when {
            isStorageMessage(message) -> RestoreFailureKind.STORAGE
            isAccessMessage(message) -> RestoreFailureKind.ACCESS
            isInvalidMessage(message) -> RestoreFailureKind.INVALID
            else -> RestoreFailureKind.UNKNOWN
        }
        return RestoreFailure(kind = kind, technicalDetails = message)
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
