package com.fahrnerlabs.nomadtrack.notifications

import android.content.Context
import com.fahrnerlabs.nomadtrack.domain.repository.StayChangeListener
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderKeys
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderStore

/**
 * Bundles "re-run the limit scan" and clearing a stay-permission marker when its visa
 * changes. Stay edits do not clear markers: the scanner re-evaluates the count, fires
 * newly crossed steps and re-arms steps the edit moved back below.
 */
class LimitReminderTriggers(
    private val context: Context,
    private val store: LimitReminderStore,
) : StayChangeListener {
    fun onForeground() {
        LimitReminderScannerWorker.runNow(context)
    }

    override fun onStaysChanged() {
        LimitReminderScannerWorker.runNow(context)
    }

    suspend fun onVisaSaved(visaId: Long) {
        store.clearForLimit(LimitReminderKeys.stayPermission(visaId))
        LimitReminderScannerWorker.runNow(context)
    }

    suspend fun onVisaDeleted(visaId: Long) {
        store.clearForLimit(LimitReminderKeys.stayPermission(visaId))
    }
}
