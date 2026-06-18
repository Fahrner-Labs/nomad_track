package com.fahrnerlabs.nomadtrack.notifications

import android.content.Context
import androidx.core.content.edit
import com.fahrnerlabs.nomadtrack.domain.usecase.DocumentReminderStore

class SharedPrefsDocumentReminderStore(context: Context) : DocumentReminderStore {

    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    override suspend fun lastFiredBucket(documentId: Long): Int? =
        if (prefs.contains(keyFor(documentId))) prefs.getInt(keyFor(documentId), -1) else null

    override suspend fun setLastFiredBucket(documentId: Long, bucket: Int) {
        prefs.edit { putInt(keyFor(documentId), bucket) }
    }

    override suspend fun clearForDocument(documentId: Long) {
        prefs.edit { remove(keyFor(documentId)) }
    }

    override suspend fun clearAll() {
        prefs.edit { clear() }
    }

    private fun keyFor(documentId: Long) = "$KEY_PREFIX$documentId"

    private companion object {
        const val PREF_NAME = "document_reminders"
        const val KEY_PREFIX = "last_fired_bucket_"
    }
}
