package com.fahrnerlabs.nomadtrack.notifications

import android.content.Context
import androidx.core.content.edit
import com.fahrnerlabs.nomadtrack.domain.usecase.VisaReminderStore

class SharedPrefsVisaReminderStore(context: Context) : VisaReminderStore {

    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    override suspend fun lastFiredBucket(visaId: Long): Int? =
        if (prefs.contains(keyFor(visaId))) prefs.getInt(keyFor(visaId), -1) else null

    override suspend fun setLastFiredBucket(visaId: Long, bucket: Int) {
        prefs.edit { putInt(keyFor(visaId), bucket) }
    }

    override suspend fun lastFiredWarningLead(visaId: Long): Int? =
        if (prefs.contains(warningLeadKeyFor(visaId))) {
            prefs.getInt(warningLeadKeyFor(visaId), -1)
        } else {
            null
        }

    override suspend fun setLastFiredWarningLead(visaId: Long, warningLead: Int) {
        prefs.edit { putInt(warningLeadKeyFor(visaId), warningLead) }
    }

    override suspend fun clearForVisa(visaId: Long) {
        prefs.edit {
            remove(keyFor(visaId))
            remove(warningLeadKeyFor(visaId))
        }
    }

    override suspend fun clearAll() {
        prefs.edit { clear() }
    }

    private fun keyFor(visaId: Long) = "$KEY_PREFIX$visaId"

    private fun warningLeadKeyFor(visaId: Long) = "$WARNING_LEAD_KEY_PREFIX$visaId"

    private companion object {
        const val PREF_NAME = "visa_reminders"
        const val KEY_PREFIX = "last_fired_bucket_"
        const val WARNING_LEAD_KEY_PREFIX = "last_fired_warning_lead_"
    }
}
