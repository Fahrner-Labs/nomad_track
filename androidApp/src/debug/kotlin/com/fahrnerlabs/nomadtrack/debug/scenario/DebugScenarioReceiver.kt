package com.fahrnerlabs.nomadtrack.debug.scenario

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.tracking.LocationTrackingService
import com.fahrnerlabs.nomadtrack.tracking.TrackingPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/**
 * Debug-only scenario switch. Send with:
 * adb shell am broadcast -a com.fahrnerlabs.nomadtrack.debug.SET_SCENARIO \
 *   --es scenario inside-schengen-warning
 */
class DebugScenarioReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val key = intent.getStringExtra(EXTRA_SCENARIO) ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val koin = GlobalContext.get()
                val applied = koin.get<DebugScenarioSeeder>().apply(key)
                if (applied) {
                    val userPreferences = koin.get<UserPreferences>()
                    val trackingPreferences = koin.get<TrackingPreferences>()
                    userPreferences.setOnboardingCompleted(true)
                    trackingPreferences.setEnabled(false)
                    context.stopService(Intent(context, LocationTrackingService::class.java))
                    Log.i(TAG, "Debug scenario seeded: $key")
                } else {
                    Log.w(TAG, "Debug scenario not applied: $key")
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION = "com.fahrnerlabs.nomadtrack.debug.SET_SCENARIO"
        const val EXTRA_SCENARIO = "scenario"
        private const val TAG = "DebugScenario"
    }
}
