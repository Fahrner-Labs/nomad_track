package com.fahrnerlabs.nomadtrack.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import com.fahrnerlabs.nomadtrack.MainActivity
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog

/**
 * Owns the two visa-related notification channels and the helpers to fire them.
 * Channels are registered once at app start via [ensureChannels]; emission is via
 * [postNewCountryPrompt] and [postExpiryReminder].
 */
object VisaNotifications {

    const val CHANNEL_NEW_COUNTRY = "visa_new_country"
    const val CHANNEL_EXPIRY = "visa_expiry"
    const val CHANNEL_TRIP_VISA = "trip_visa"

    private const val NOTIFICATION_TAG_NEW_COUNTRY = "visa_new_country"
    private const val NOTIFICATION_TAG_EXPIRY = "visa_expiry"
    private const val NOTIFICATION_TAG_TRIP_VISA = "trip_visa"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService<NotificationManager>() ?: return
        if (manager.getNotificationChannel(CHANNEL_NEW_COUNTRY) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_NEW_COUNTRY,
                    context.getString(R.string.visa_new_country_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.visa_new_country_channel_description)
                },
            )
        }
        if (manager.getNotificationChannel(CHANNEL_EXPIRY) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_EXPIRY,
                    context.getString(R.string.visa_expiry_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.visa_expiry_channel_description)
                },
            )
        }
        if (manager.getNotificationChannel(CHANNEL_TRIP_VISA) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_TRIP_VISA,
                    context.getString(R.string.trip_visa_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.trip_visa_channel_description)
                },
            )
        }
    }

    fun postTripVisaReminder(
        context: Context,
        tripId: Long,
        countryCode: String,
        daysUntilStart: Int,
    ) {
        val manager = context.getSystemService<NotificationManager>() ?: return
        val countryName = CountryCatalog.nameFor(countryCode)
        val title = when (daysUntilStart) {
            0 -> context.getString(R.string.notif_trip_visa_today, countryName)
            1 -> context.getString(R.string.notif_trip_visa_tomorrow, countryName)
            else -> context.resources.getQuantityString(
                R.plurals.notif_trip_visa_in_days,
                daysUntilStart,
                daysUntilStart,
                countryName,
            )
        }
        val pendingIntent = deeplinkPendingIntent(
            context = context,
            uri = "$DEEPLINK_SCHEME://planner".toUri(),
            requestCode = ("trip-visa-$tripId").hashCode(),
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_TRIP_VISA)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.notif_trip_visa_text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                publicReminder(
                    context = context,
                    channelId = CHANNEL_TRIP_VISA,
                    contentIntent = pendingIntent,
                    titleRes = R.string.notif_trip_visa_private_title,
                    textRes = R.string.notif_trip_visa_private_text,
                ),
            )
            .build()
        manager.notify(NOTIFICATION_TAG_TRIP_VISA, tripId.hashCode(), notification)
    }

    fun postNewCountryPrompt(context: Context, countryCode: String) {
        val manager = context.getSystemService<NotificationManager>() ?: return
        val countryName = CountryCatalog.nameFor(countryCode)
        val pendingIntent = deeplinkPendingIntent(
            context = context,
            uri = "$DEEPLINK_SCHEME://visa-editor?initialCountryCode=$countryCode".toUri(),
            requestCode = ("nc-$countryCode").hashCode(),
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_NEW_COUNTRY)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(context.getString(R.string.notif_new_country_title, countryName))
            .setContentText(context.getString(R.string.notif_new_country_text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_TAG_NEW_COUNTRY, countryCode.hashCode(), notification)
    }

    fun postExpiryReminder(
        context: Context,
        visaId: Long,
        countryCode: String,
        daysUntilExpiry: Int,
    ) {
        val manager = context.getSystemService<NotificationManager>() ?: return
        val countryName = CountryCatalog.nameFor(countryCode)
        val title = when (daysUntilExpiry) {
            0 -> context.getString(R.string.notif_visa_expiry_today, countryName)
            1 -> context.getString(R.string.notif_visa_expiry_tomorrow, countryName)
            else -> context.resources.getQuantityString(
                R.plurals.notif_visa_expiry_in_days,
                daysUntilExpiry,
                daysUntilExpiry,
                countryName,
            )
        }
        val pendingIntent = deeplinkPendingIntent(
            context = context,
            // Path form, not query: VisaDetail.visaId has no default, so the typed
            // deep link's pattern is "visa-detail/{visaId}" — a ?visaId= query URI
            // never matches and the tap lands on the Overview tab.
            uri = "$DEEPLINK_SCHEME://visa-detail/$visaId".toUri(),
            requestCode = ("exp-$visaId-$daysUntilExpiry").hashCode(),
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_EXPIRY)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.notif_visa_expiry_text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                publicReminder(
                    context = context,
                    channelId = CHANNEL_EXPIRY,
                    contentIntent = pendingIntent,
                    titleRes = R.string.notif_visa_expiry_private_title,
                    textRes = R.string.notif_visa_expiry_private_text,
                ),
            )
            .build()
        manager.notify(NOTIFICATION_TAG_EXPIRY, ("$visaId-$daysUntilExpiry").hashCode(), notification)
    }

    private fun publicReminder(
        context: Context,
        channelId: String,
        contentIntent: PendingIntent,
        titleRes: Int,
        textRes: Int,
    ): android.app.Notification = NotificationCompat.Builder(context, channelId)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle(context.getString(titleRes))
        .setContentText(context.getString(textRes))
        .setContentIntent(contentIntent)
        .setAutoCancel(true)
        .build()

    private fun deeplinkPendingIntent(
        context: Context,
        uri: Uri,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, uri, context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun String.toUri(): Uri = Uri.parse(this)

    const val DEEPLINK_SCHEME = "nomadtrack"
}
