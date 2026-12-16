package com.fahrnerlabs.nomadtrack.tracking

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import co.touchlab.kermit.Logger
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Restarts [LocationTrackingService] after the device finishes booting if the user had
 * tracking enabled before the reboot. Without this, the foreground service stays dead
 * until the next time the user opens the app — a non-trivial gap in tax-day coverage.
 *
 * MainActivity also re-arms the service on app launch; this receiver covers the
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
        // Android drops all registered geofences on reboot, but the persisted centre
        // would survive and make ensureFenceFor() skip re-registration (drift < 50 km).
        // Clearing it forces the next location fix to re-arm the fence.
        preferences.clearFenceCenter()
        log.i { "BOOT_COMPLETED — restarting tracking service" }
        LocationTrackingService.startIfEligible(context, preferences, cause = "BOOT_COMPLETED")
    }

    companion object {
        private const val TAG = "BootReceiver"

        /** The receiver is only useful while the user has tracking turned on. */
        fun setEnabled(context: Context, enabled: Boolean) {
            val component = ComponentName(context.applicationContext, BootCompletedReceiver::class.java)
            val newState = if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            context.applicationContext.packageManager.setComponentEnabledSetting(
                component,
                newState,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
