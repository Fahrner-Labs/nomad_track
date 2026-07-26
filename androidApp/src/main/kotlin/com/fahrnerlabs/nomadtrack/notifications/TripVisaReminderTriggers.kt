package com.fahrnerlabs.nomadtrack.notifications

import android.content.Context
import com.fahrnerlabs.nomadtrack.domain.usecase.TripVisaReminderStore

/**
 * Mirrors [VisaReminderTriggers] for planned-trip visa reminders.
 *
 * - [onForeground] re-scans on app resume, catching lead thresholds crossed
 *   while backgrounded.
 * - [onTripSaved] clears the marker (dates/country may have moved) then scans.
 * - [onTripDeleted] just clears the marker.
 */
class TripVisaReminderTriggers(
    private val context: Context,
    private val store: TripVisaReminderStore,
) {
    fun onForeground() {
        TripVisaReminderScannerWorker.runNow(context)
    }

    suspend fun onTripSaved(tripId: Long) {
        store.clearForTrip(tripId)
        TripVisaReminderScannerWorker.runNow(context)
    }

    suspend fun onTripDeleted(tripId: Long) {
        store.clearForTrip(tripId)
    }
}
