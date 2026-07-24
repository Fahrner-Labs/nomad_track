package com.fahrnerlabs.nomadtrack.tracking

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.fahrnerlabs.nomadtrack.domain.tracking.TrackingController
import kotlinx.coroutines.flow.StateFlow

class AndroidTrackingController(
    private val context: Context,
    private val preferences: TrackingPreferences,
) : TrackingController {

    override val isTracking: StateFlow<Boolean> = preferences.isEnabled

    override fun start() {
        // No permission → don't enable: isTracking stays false so a Settings toggle
        // snaps back instead of showing "on" with nothing running.
        if (!context.hasForegroundLocationPermission()) return
        // No early return on isEnabled: re-starting a running FGS with the same action
        // is harmless, and this is the only way to revive a service that died while
        // the pref stayed true (e.g. after a crash).
        preferences.setEnabled(true)
        val intent = Intent(context, LocationTrackingService::class.java).apply {
            action = LocationTrackingService.ACTION_START
        }
        ContextCompat.startForegroundService(context, intent)
    }

    override fun stop() {
        if (!preferences.isEnabled.value) return
        preferences.setEnabled(false)
        val intent = Intent(context, LocationTrackingService::class.java).apply {
            action = LocationTrackingService.ACTION_STOP
        }
        context.startService(intent)
    }
}
