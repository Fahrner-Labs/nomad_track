package com.fahrnerlabs.nomadtrack.notifications

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminder
import com.fahrnerlabs.nomadtrack.domain.usecase.PendingLimitReminder
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForLimitRemindersUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

class LimitReminderScannerWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params), KoinComponent {

    private val scan: ScanForLimitRemindersUseCase by inject()
    private val userPreferences: UserPreferences by inject()
    private val log = Logger.withTag("LimitReminderWorker")

    override suspend fun doWork(): Result {
        if (!userPreferences.limitRemindersEnabled.value) {
            log.d { "limit reminders off — skipping scan" }
            return Result.success()
        }
        // The scan queues reminder steps, so never run it while notifications or the
        // limit channel are blocked; acknowledge each marker only after its post.
        if (!NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
            log.w { "notifications disabled — skipping scan so reminder steps aren't consumed" }
            return Result.success()
        }
        LimitNotifications.ensureChannels(applicationContext)
        val channel = applicationContext.getSystemService<NotificationManager>()
            ?.getNotificationChannel(LimitNotifications.CHANNEL_LIMITS)
        if (channel == null || channel.importance == NotificationManager.IMPORTANCE_NONE) {
            log.w { "limit reminder channel blocked — skipping scan so reminder steps aren't consumed" }
            return Result.success()
        }
        return runCatching {
            val pending = scan()
            log.d { "scan produced ${pending.size} limit reminder(s)" }
            deliverLimitReminders(
                pending = pending,
                post = { reminder ->
                    LimitNotifications.postLimitReminder(applicationContext, reminder)
                },
                acknowledge = { pendingReminder ->
                    scan.acknowledge(pendingReminder)
                },
            )
            Result.success()
        }.getOrElse { error ->
            log.w(error) { "limit reminder scan failed" }
            Result.retry()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "limit_reminder_scan_periodic"
        private const val ONE_SHOT_WORK_NAME = "limit_reminder_scan_oneshot"
        private const val PERIOD_HOURS = 12L

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<LimitReminderScannerWorker>(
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
            val request = OneTimeWorkRequestBuilder<LimitReminderScannerWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                ONE_SHOT_WORK_NAME,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                request,
            )
        }
    }
}

internal suspend fun deliverLimitReminders(
    pending: List<PendingLimitReminder>,
    post: (LimitReminder) -> Unit,
    acknowledge: suspend (PendingLimitReminder) -> Unit,
) {
    for (item in pending) {
        post(item.reminder)
        acknowledge(item)
    }
}
