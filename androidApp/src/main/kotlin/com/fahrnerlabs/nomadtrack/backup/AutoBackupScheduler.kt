package com.fahrnerlabs.nomadtrack.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private const val WORK_NAME = "nomadtrack-auto-backup"

/**
 * Watches the auto-backup preferences and (re)enqueues a [WorkManager]
 * periodic job whenever the toggle, interval, or folder URI changes. When the
 * toggle goes off or the folder URI clears, cancels any pending work.
 *
 * Should be started once at application launch.
 */
class AutoBackupScheduler(
    private val context: Context,
    private val userPreferences: UserPreferences,
) {
    fun start(scope: CoroutineScope) {
        scope.launch {
            combine(
                userPreferences.autoBackupEnabled,
                userPreferences.autoBackupIntervalDays,
                userPreferences.autoBackupFolderUri,
            ) { enabled, intervalDays, folderUri ->
                Triple(enabled, intervalDays, folderUri)
            }.distinctUntilChanged().collect { (enabled, intervalDays, folderUri) ->
                if (enabled && !folderUri.isNullOrBlank()) {
                    enqueue(intervalDays)
                } else {
                    cancel()
                }
            }
        }
    }

    private fun enqueue(intervalDays: Int) {
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(
            intervalDays.toLong().coerceAtLeast(1), TimeUnit.DAYS,
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(true)
                    .build(),
            )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    private fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}
