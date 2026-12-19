package com.fahrnerlabs.nomadtrack.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.applock.AppLockPreferences
import com.fahrnerlabs.nomadtrack.backup.BackupController
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.domain.applock.AppLockTimeout
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.tracking.TrackingController
import com.fahrnerlabs.nomadtrack.domain.usecase.ClearAllData
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.export.StayCsvExportController
import com.fahrnerlabs.nomadtrack.export.StayPdfExportController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val trackingController: TrackingController,
    private val csvExportController: StayCsvExportController,
    private val pdfExportController: StayPdfExportController,
    private val backupController: BackupController,
    private val userPreferences: UserPreferences,
    private val appLockPreferences: AppLockPreferences,
    private val clearAllData: ClearAllData,
    private val evidenceFileStore: EvidenceFileStore,
) : ViewModel() {

    val isTracking: StateFlow<Boolean> = trackingController.isTracking
    val appLockEnabled: StateFlow<Boolean> = appLockPreferences.enabled
    val appLockTimeout: StateFlow<AppLockTimeout> = appLockPreferences.timeout

    fun setAppLockEnabled(enabled: Boolean) = appLockPreferences.setEnabled(enabled)

    fun setAppLockTimeout(timeout: AppLockTimeout) = appLockPreferences.setTimeout(timeout)

    val homeCountryCode: StateFlow<String?> = userPreferences.homeCountryCode
    val taxYearStartMonth: StateFlow<Int> = userPreferences.taxYearStartMonth
    val useSimplifiedProjection: StateFlow<Boolean> = userPreferences.useSimplifiedProjection
    val show183DayOnToday: StateFlow<Boolean> = userPreferences.show183DayOnToday
    val showSchengenOnToday: StateFlow<Boolean> = userPreferences.showSchengenOnToday
    val lastBackupAt = userPreferences.lastBackupAt
    val verboseLogging: StateFlow<Boolean> = userPreferences.verboseLogging
    val autoBackupEnabled: StateFlow<Boolean> = userPreferences.autoBackupEnabled
    val autoBackupIntervalDays: StateFlow<Int> = userPreferences.autoBackupIntervalDays
    val autoBackupFolderUri: StateFlow<String?> = userPreferences.autoBackupFolderUri
    val pdfExportLanguage: StateFlow<PdfExportLanguage> = userPreferences.pdfExportLanguage

    private val _exportStatus = MutableStateFlow<ExportStatus>(ExportStatus.Idle)
    val exportStatus: StateFlow<ExportStatus> = _exportStatus.asStateFlow()

    private val _backupStatus = MutableStateFlow<BackupStatus>(BackupStatus.Idle)
    val backupStatus: StateFlow<BackupStatus> = _backupStatus.asStateFlow()

    fun setTrackingEnabled(enabled: Boolean) {
        if (enabled) trackingController.start() else trackingController.stop()
    }

    fun setHomeCountry(code: String?) {
        userPreferences.setHomeCountryCode(code)
    }

    fun setTaxYearStartMonth(month: Int) {
        userPreferences.setTaxYearStartMonth(month)
    }

    fun setUseSimplifiedProjection(enabled: Boolean) {
        userPreferences.setUseSimplifiedProjection(enabled)
    }

    fun setShow183DayOnToday(enabled: Boolean) {
        userPreferences.setShow183DayOnToday(enabled)
    }

    fun setShowSchengenOnToday(enabled: Boolean) {
        userPreferences.setShowSchengenOnToday(enabled)
    }

    fun setVerboseLogging(enabled: Boolean) {
        userPreferences.setVerboseLogging(enabled)
    }

    /**
     * Erases all records (DB) and evidence files from the device — the GDPR
     * "delete my data" path. Settings persist; only user data is removed. The
     * reactive flows re-emit empty, so every screen updates on its own.
     */
    fun deleteAllData(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            clearAllData()
            evidenceFileStore.deleteAllFiles()
            userPreferences.setLastBackupAt(null)
            onDone()
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        userPreferences.setAutoBackupEnabled(enabled)
    }

    fun setAutoBackupIntervalDays(days: Int) {
        userPreferences.setAutoBackupIntervalDays(days)
    }

    fun setAutoBackupFolderUri(uri: String?) {
        userPreferences.setAutoBackupFolderUri(uri)
    }

    fun exportToCsv(uri: Uri) = runExport(uri) { csvExportController.export(uri) }

    fun exportToPdf(uri: Uri, language: PdfExportLanguage) {
        userPreferences.setPdfExportLanguage(language)
        runExport(uri) { pdfExportController.export(uri, language) }
    }

    fun backupTo(uri: Uri) {
        viewModelScope.launch {
            _backupStatus.value = BackupStatus.Exporting
            backupController.export(uri).fold(
                onSuccess = { summary ->
                    _backupStatus.value = BackupStatus.ExportSuccess(
                        stays = summary.stays,
                        evidence = summary.evidence,
                        pings = summary.pings,
                        visas = summary.visas,
                        visaEvidence = summary.visaEvidence,
                        personalDocuments = summary.personalDocuments,
                        personalDocumentEvidence = summary.personalDocumentEvidence,
                        savedUri = uri,
                    )
                },
                onFailure = { error ->
                    _backupStatus.value = BackupStatus.Failed(error.message ?: "Backup failed")
                },
            )
        }
    }

    private fun runExport(uri: Uri, block: suspend () -> Result<Int>) {
        viewModelScope.launch {
            _exportStatus.value = ExportStatus.InProgress
            block().fold(
                onSuccess = { count ->
                    _exportStatus.value = ExportStatus.Success(count = count, savedUri = uri)
                },
                onFailure = { error ->
                    _exportStatus.value = ExportStatus.Failed(error.message ?: "Export failed")
                },
            )
        }
    }
}

sealed interface ExportStatus {
    data object Idle : ExportStatus
    data object InProgress : ExportStatus
    data class Success(val count: Int, val savedUri: Uri) : ExportStatus
    data class Failed(val message: String) : ExportStatus
}

sealed interface BackupStatus {
    data object Idle : BackupStatus
    data object Exporting : BackupStatus
    data class ExportSuccess(
        val stays: Int,
        val evidence: Int,
        val pings: Int,
        val visas: Int,
        val visaEvidence: Int,
        val personalDocuments: Int,
        val personalDocumentEvidence: Int,
        val savedUri: Uri,
    ) : BackupStatus
    data class Failed(val message: String) : BackupStatus
}
