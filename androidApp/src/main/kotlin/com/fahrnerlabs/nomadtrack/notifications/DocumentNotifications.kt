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
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType

/**
 * Owns the personal-document expiry channel and the helper that fires reminders.
 * Mirrors [VisaNotifications]; kept separate so users can tune the two channels'
 * importance independently in system settings.
 */
object DocumentNotifications {

    const val CHANNEL_EXPIRY = "document_expiry"

    private const val NOTIFICATION_TAG_EXPIRY = "document_expiry"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService<NotificationManager>() ?: return
        if (manager.getNotificationChannel(CHANNEL_EXPIRY) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_EXPIRY,
                    context.getString(R.string.document_expiry_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.document_expiry_channel_description)
                },
            )
        }
    }

    fun postExpiryReminder(
        context: Context,
        documentId: Long,
        type: PersonalDocumentType,
        countryCode: String,
        daysUntilExpiry: Int,
    ) {
        val manager = context.getSystemService<NotificationManager>() ?: return
        val countryName = CountryCatalog.nameFor(countryCode)
        val typeLabel = type.shortLabel()
        val title = when {
            daysUntilExpiry == 0 -> "$typeLabel expires today — $countryName"
            daysUntilExpiry == 1 -> "$typeLabel expires tomorrow — $countryName"
            daysUntilExpiry < 60 -> "$typeLabel expires in $daysUntilExpiry days — $countryName"
            else -> "$typeLabel expires in ${daysUntilExpiry / 30} months — $countryName"
        }
        val body = when (type) {
            PersonalDocumentType.PASSPORT ->
                "Many countries require six months' validity on entry — start the renewal."
            else -> "Tap to review or update the document."
        }
        val pendingIntent = deeplinkPendingIntent(
            context = context,
            // Path form, not query — see VisaNotifications: required route args live
            // in the path segment of typed deep links.
            uri = "${VisaNotifications.DEEPLINK_SCHEME}://personal-document-detail/$documentId"
                .toUri(),
            requestCode = ("doc-exp-$documentId-$daysUntilExpiry").hashCode(),
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_EXPIRY)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        manager.notify(
            NOTIFICATION_TAG_EXPIRY,
            ("$documentId-$daysUntilExpiry").hashCode(),
            notification,
        )
    }

    private fun PersonalDocumentType.shortLabel(): String = when (this) {
        PersonalDocumentType.PASSPORT -> "Passport"
        PersonalDocumentType.ID_CARD -> "ID card"
        PersonalDocumentType.DRIVERS_LICENSE -> "Driver's licence"
        PersonalDocumentType.RESIDENCE_PERMIT -> "Residence permit"
        PersonalDocumentType.OTHER -> "Document"
    }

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
}
