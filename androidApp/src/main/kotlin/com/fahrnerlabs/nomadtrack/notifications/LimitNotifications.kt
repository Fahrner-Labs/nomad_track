package com.fahrnerlabs.nomadtrack.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import com.fahrnerlabs.nomadtrack.MainActivity
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminder
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderKind

/**
 * Owns the limit reminder channel and the notification helper. Private lock-screen
 * visibility is used because the title carries days left and a country; the public
 * version carries neither.
 */
object LimitNotifications {

    const val CHANNEL_LIMITS = "limit_reminders"

    private const val NOTIFICATION_TAG = "limit_reminders"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService<NotificationManager>() ?: return
        if (manager.getNotificationChannel(CHANNEL_LIMITS) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_LIMITS,
                    context.getString(R.string.limit_reminders_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.limit_reminders_channel_description)
                },
            )
        }
    }

    fun postLimitReminder(context: Context, reminder: LimitReminder) {
        val manager = context.getSystemService<NotificationManager>() ?: return
        val countryName = reminder.countryCode?.let(CountryCatalog::nameFor).orEmpty()
        val limitName = when (reminder.kind) {
            LimitReminderKind.SCHENGEN ->
                context.getString(R.string.notif_limit_schengen_title)
            LimitReminderKind.TAX_183 ->
                context.getString(R.string.notif_limit_tax_title, countryName)
            LimitReminderKind.STAY_PERMISSION ->
                context.getString(R.string.notif_limit_stay_permission_title, countryName)
        }
        val title = when {
            reminder.kind == LimitReminderKind.TAX_183 && reminder.daysUsed >= reminder.limitDays ->
                context.getString(
                    R.string.notif_limit_reached_tax,
                    reminder.daysUsed,
                    countryName,
                )
            reminder.kind != LimitReminderKind.TAX_183 && reminder.daysUsed > reminder.limitDays -> {
                val over = reminder.daysUsed - reminder.limitDays
                context.resources.getQuantityString(
                    R.plurals.notif_limit_overstay,
                    over,
                    over,
                    limitName,
                )
            }
            reminder.kind != LimitReminderKind.TAX_183 && reminder.daysUsed >= reminder.limitDays ->
                if (reminder.kind == LimitReminderKind.SCHENGEN) {
                    context.getString(
                        R.string.notif_limit_reached_schengen,
                        reminder.daysUsed,
                        reminder.limitDays,
                    )
                } else {
                    context.getString(
                        R.string.notif_limit_reached_stay,
                        reminder.daysUsed,
                        reminder.limitDays,
                        countryName,
                    )
                }
            else -> {
                val daysLeft = reminder.daysLeft.coerceAtLeast(0)
                context.resources.getQuantityString(
                    R.plurals.notif_limit_days_left,
                    daysLeft,
                    limitName,
                    daysLeft,
                )
            }
        }
        val pendingIntent = openTodayPendingIntent(context, reminder)
        val notification = NotificationCompat.Builder(context, CHANNEL_LIMITS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.notif_limit_text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                NotificationCompat.Builder(context, CHANNEL_LIMITS)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(context.getString(R.string.notif_limit_private_title))
                    .setContentText(context.getString(R.string.notif_limit_private_text))
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .build(),
            )
            .build()
        manager.notify(NOTIFICATION_TAG, notificationId(reminder), notification)
    }

    private fun notificationId(reminder: LimitReminder): Int {
        val identity = when (reminder.kind) {
            LimitReminderKind.SCHENGEN -> "schengen"
            LimitReminderKind.TAX_183 -> "tax:${reminder.countryCode}"
            LimitReminderKind.STAY_PERMISSION -> "stay:${reminder.visaId}"
        }
        return "$identity-${reminder.stepKind.name}".hashCode()
    }

    private fun openTodayPendingIntent(context: Context, reminder: LimitReminder): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            notificationId(reminder),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
