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
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForExpiryRemindersUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

class VisaExpiryScannerWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params), KoinComponent {

    private val scan: ScanForExpiryRemindersUseCase by inject()
    private val userPreferences: UserPreferences by inject()
    private val log = Logger.withTag("VisaExpiryWorker")

    override suspend fun doWork(): Result {
        if (!userPreferences.visaRemindersEnabled.value) {
            log.d { "visa reminders off — skipping scan" }
            return Result.success()
        }
        // See DocumentExpiryScannerWorker: the scan consumes reminder buckets, so
        // never run it while notifications can't actually be posted.
        if (!androidx.core.app.NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
            log.w { "notifications disabled — skipping scan so reminder buckets aren't consumed" }
            return Result.success()
        }
        return runCatching {
            val reminders = scan()
            log.d { "scan produced ${reminders.size} reminder(s)" }
            for (reminder in reminders) {
                VisaNotifications.postExpiryReminder(
                    context = applicationContext,
                    visaId = reminder.visaId,
                    countryCode = reminder.countryCode,
                    daysUntilExpiry = reminder.daysUntilExpiry,
                )
            }
            Result.success()
        }.getOrElse { error ->
            log.w(error) { "expiry scan failed" }
            Result.retry()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "visa_expiry_scan_periodic"
        private const val ONE_SHOT_WORK_NAME = "visa_expiry_scan_oneshot"
        private const val PERIOD_HOURS = 12L

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<VisaExpiryScannerWorker>(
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
            val request = OneTimeWorkRequestBuilder<VisaExpiryScannerWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                ONE_SHOT_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                request,
            )
        }
    }
}
