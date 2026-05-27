package com.fahrnerlabs.nomadtrack.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.tracking.TrackingController
import com.fahrnerlabs.nomadtrack.export.StayCsvExportController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val trackingController: TrackingController,
    private val csvExportController: StayCsvExportController,
) : ViewModel() {

    val isTracking: StateFlow<Boolean> = trackingController.isTracking

    private val _exportStatus = MutableStateFlow<ExportStatus>(ExportStatus.Idle)
    val exportStatus: StateFlow<ExportStatus> = _exportStatus.asStateFlow()

    fun setTrackingEnabled(enabled: Boolean) {
        if (enabled) trackingController.start() else trackingController.stop()
    }

    fun exportToCsv(uri: Uri) {
        viewModelScope.launch {
            _exportStatus.value = ExportStatus.InProgress
            csvExportController.export(uri).fold(
                onSuccess = { count -> _exportStatus.value = ExportStatus.Success(count) },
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
    data class Success(val count: Int) : ExportStatus
    data class Failed(val message: String) : ExportStatus
}
