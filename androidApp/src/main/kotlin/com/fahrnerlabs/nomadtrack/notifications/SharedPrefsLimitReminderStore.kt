package com.fahrnerlabs.nomadtrack.notifications

import android.content.Context
import androidx.core.content.edit
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderMarker
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderStepKind
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderStore

class SharedPrefsLimitReminderStore(context: Context) : LimitReminderStore {

    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    override suspend fun marker(limitKey: String): LimitReminderMarker? =
        prefs.getString(keyFor(limitKey), null)?.let(::decode)

    override suspend fun setMarker(limitKey: String, marker: LimitReminderMarker) {
        prefs.edit { putString(keyFor(limitKey), encode(marker)) }
    }

    override suspend fun clearForLimit(limitKey: String) {
        prefs.edit { remove(keyFor(limitKey)) }
    }

    override suspend fun clearAll() {
        prefs.edit { clear() }
    }

    private fun encode(marker: LimitReminderMarker): String =
        "${marker.step}|${marker.stepKind.name}|${marker.warningLead}|${marker.periodKey}"

    private fun decode(raw: String): LimitReminderMarker? {
        val parts = raw.split('|', limit = 4)
        if (parts.size != 4) return null
        val step = parts[0].toIntOrNull()
        val kind = LimitReminderStepKind.entries.firstOrNull { it.name == parts[1] }
        val warningLead = parts[2].toIntOrNull()
        return if (step != null && kind != null && warningLead != null) {
            LimitReminderMarker(
                step = step,
                stepKind = kind,
                warningLead = warningLead,
                periodKey = parts[3],
            )
        } else {
            null
        }
    }

    private fun keyFor(limitKey: String) = "$KEY_PREFIX$limitKey"

    private companion object {
        const val PREF_NAME = "limit_reminders"
        const val KEY_PREFIX = "marker_"
    }
}
