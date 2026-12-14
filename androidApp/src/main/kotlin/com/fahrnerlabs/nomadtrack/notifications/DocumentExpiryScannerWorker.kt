package com.fahrnerlabs.nomadtrack.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForDocumentExpiryRemindersUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

class DocumentExpiryScannerWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params), KoinComponent {

    private val scan: ScanForDocumentExpiryRemindersUseCase by inject()
    private val userPreferences: UserPreferences by inject()
    private val log = Logger.withTag("DocExpiryWorker")

    override suspend fun doWork(): Result {
        if (!userPreferences.documentRemindersEnabled.value) {
            log.d { "document reminders off — skipping scan" }
            return Result.success()
        }
        // The scan CONSUMES reminder buckets (setLastFiredBucket) — running it while
        // notifications can't be posted would permanently swallow the 180/90/30-day
        // warnings. Skip and let the next periodic run retry.
        if (!androidx.core.app.NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
            log.w { "notifications disabled — skipping scan so reminder buckets aren't consumed" }
            return Result.success()
        }
        return runCatching {
            val reminders = scan()
            log.d { "scan produced ${reminders.size} document reminder(s)" }
            for (reminder in reminders) {
                DocumentNotifications.postExpiryReminder(
                    context = applicationContext,
                    documentId = reminder.documentId,
                    type = reminder.type,
                    countryCode = reminder.countryCode,
                    daysUntilExpiry = reminder.daysUntilExpiry,
                )
            }
            Result.success()
        }.getOrElse { error ->
            log.w(error) { "document expiry scan failed" }
            Result.retry()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "document_expiry_scan_periodic"
        private const val ONE_SHOT_WORK_NAME = "document_expiry_scan_oneshot"
        private const val PERIOD_HOURS = 24L

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<DocumentExpiryScannerWorker>(
                PERIOD_HOURS,
                TimeUnit.HOURS,
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun runNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<DocumentExpiryScannerWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                ONE_SHOT_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                request,
            )
        }
    }
}
