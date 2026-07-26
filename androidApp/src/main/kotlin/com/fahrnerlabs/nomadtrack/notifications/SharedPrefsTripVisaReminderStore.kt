package com.fahrnerlabs.nomadtrack.notifications

import android.content.Context
import androidx.core.content.edit
import com.fahrnerlabs.nomadtrack.domain.usecase.TripVisaReminderStore

class SharedPrefsTripVisaReminderStore(context: Context) : TripVisaReminderStore {

    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    override suspend fun lastFiredBucket(tripId: Long): Int? =
        if (prefs.contains(keyFor(tripId))) prefs.getInt(keyFor(tripId), -1) else null

    override suspend fun setLastFiredBucket(tripId: Long, bucket: Int) {
        prefs.edit { putInt(keyFor(tripId), bucket) }
    }

    override suspend fun clearForTrip(tripId: Long) {
        prefs.edit { remove(keyFor(tripId)) }
    }

    override suspend fun clearAll() {
        prefs.edit { clear() }
    }

    private fun keyFor(tripId: Long) = "$KEY_PREFIX$tripId"

    private companion object {
        const val PREF_NAME = "trip_visa_reminders"
        const val KEY_PREFIX = "last_fired_bucket_"
    }
}
