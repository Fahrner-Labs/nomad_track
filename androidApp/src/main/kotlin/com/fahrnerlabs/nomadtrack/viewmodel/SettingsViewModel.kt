package com.fahrnerlabs.nomadtrack.viewmodel

import androidx.lifecycle.ViewModel
import com.fahrnerlabs.nomadtrack.domain.tracking.TrackingController
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(
    private val trackingController: TrackingController,
) : ViewModel() {

    val isTracking: StateFlow<Boolean> = trackingController.isTracking

    fun setTrackingEnabled(enabled: Boolean) {
        if (enabled) trackingController.start() else trackingController.stop()
    }
}
