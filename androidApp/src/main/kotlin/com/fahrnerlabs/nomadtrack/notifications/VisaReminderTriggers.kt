package com.fahrnerlabs.nomadtrack.notifications

import android.content.Context
import com.fahrnerlabs.nomadtrack.domain.usecase.VisaReminderStore

/**
 * Bundles "re-run the expiry scan" + "drop the dedupe marker" so VMs don't need
 * to know about WorkManager or the store separately.
 *
 * - [onForeground] is called from MainActivity.onResume — re-scan to catch any
 *   thresholds crossed while the app was backgrounded.
 * - [onVisaSaved] clears the marker (validUntil may have moved further out;
 *   user deserves fresh thresholds) and triggers a scan.
 * - [onVisaDeleted] just clears the marker.
 */
class VisaReminderTriggers(
    private val context: Context,
    private val store: VisaReminderStore,
) {
    fun onForeground() {
        VisaExpiryScannerWorker.runNow(context)
    }

    suspend fun onVisaSaved(visaId: Long) {
        store.clearForVisa(visaId)
        VisaExpiryScannerWorker.runNow(context)
    }

    suspend fun onVisaDeleted(visaId: Long) {
        store.clearForVisa(visaId)
    }
}
