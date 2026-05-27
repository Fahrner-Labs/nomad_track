package com.fahrnerlabs.nomadtrack.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import co.touchlab.kermit.Logger
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class GeofenceReceiver : BroadcastReceiver(), KoinComponent {

    private val preferences: TrackingPreferences by inject()
    private val log = Logger.withTag(TAG)

    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent)
        if (event == null) {
            log.w { "Null GeofencingEvent" }
            return
        }
        if (event.hasError()) {
            log.w { "Geofence error code ${event.errorCode}" }
            return
        }
        if (event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_EXIT) return
        if (!preferences.isEnabled.value) {
            log.w { "Geofence EXIT fired but tracking is disabled" }
            return
        }
        log.i { "Geofence EXIT — refreshing tracking" }
        val serviceIntent = Intent(context, LocationTrackingService::class.java).apply {
            action = LocationTrackingService.ACTION_REFRESH
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    private companion object {
        const val TAG = "GeofenceReceiver"
    }
}
