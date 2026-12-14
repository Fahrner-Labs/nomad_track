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
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForTripVisaRemindersUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

class TripVisaReminderScannerWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params), KoinComponent {

    private val scan: ScanForTripVisaRemindersUseCase by inject()
    private val userPreferences: UserPreferences by inject()
    private val log = Logger.withTag("TripVisaReminderWorker")

    override suspend fun doWork(): Result {
        if (!userPreferences.tripVisaRemindersEnabled.value) {
            log.d { "trip visa reminders off — skipping scan" }
            return Result.success()
        }
        // The scan consumes reminder buckets, so never run it while notifications
        // can't be posted (mirrors the expiry workers).
        if (!androidx.core.app.NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
            log.w { "notifications disabled — skipping scan so reminder buckets aren't consumed" }
            return Result.success()
        }
        return runCatching {
            val reminders = scan()
            log.d { "scan produced ${reminders.size} trip-visa reminder(s)" }
            for (reminder in reminders) {
                VisaNotifications.postTripVisaReminder(
                    context = applicationContext,
                    tripId = reminder.tripId,
                    countryCode = reminder.countryCode,
                    daysUntilStart = reminder.daysUntilStart,
                )
            }
            Result.success()
        }.getOrElse { error ->
            log.w(error) { "trip-visa scan failed" }
            Result.retry()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "trip_visa_reminder_scan_periodic"
        private const val ONE_SHOT_WORK_NAME = "trip_visa_reminder_scan_oneshot"
        private const val PERIOD_HOURS = 12L

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<TripVisaReminderScannerWorker>(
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
            val request = OneTimeWorkRequestBuilder<TripVisaReminderScannerWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                ONE_SHOT_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                request,
            )
        }
    }
}
