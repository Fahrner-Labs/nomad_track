package com.fahrnerlabs.nomadtrack.notifications

import android.content.Context
import com.fahrnerlabs.nomadtrack.domain.usecase.DocumentReminderStore

/**
 * Personal-document analogue of [VisaReminderTriggers]. Save → clear bucket and
 * rescan (the user may have extended validUntil during an edit and deserves a fresh
 * threshold). Delete → just clear the bucket.
 */
class DocumentReminderTriggers(
    private val context: Context,
    private val store: DocumentReminderStore,
) {
    fun onForeground() {
        DocumentExpiryScannerWorker.runNow(context)
    }

    suspend fun onDocumentSaved(documentId: Long) {
        store.clearForDocument(documentId)
        DocumentExpiryScannerWorker.runNow(context)
    }

    suspend fun onDocumentDeleted(documentId: Long) {
        store.clearForDocument(documentId)
    }
}
