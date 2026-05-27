package com.fahrnerlabs.nomadtrack.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import co.touchlab.kermit.Logger
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Restarts [LocationTrackingService] after the device finishes booting if the user had
 * tracking enabled before the reboot. Without this, the foreground service stays dead
 * until the next time the user opens the app — a non-trivial gap in tax-day coverage.
 *
 * Application.onCreate also re-arms the service on launch; this receiver covers the
 * "phone reboots without the user opening the app" case.
 */
class BootCompletedReceiver : BroadcastReceiver(), KoinComponent {

    private val preferences: TrackingPreferences by inject()
    private val log = Logger.withTag(TAG)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!preferences.isEnabled.value) {
            log.i { "BOOT_COMPLETED received but tracking is disabled" }
            return
        }
        log.i { "BOOT_COMPLETED — restarting tracking service" }
        val serviceIntent = Intent(context, LocationTrackingService::class.java).apply {
            action = LocationTrackingService.ACTION_START
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    private companion object {
        const val TAG = "BootReceiver"
    }
}
