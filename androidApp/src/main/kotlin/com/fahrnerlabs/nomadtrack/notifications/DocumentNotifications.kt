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
        val typeLabel = context.getString(type.shortLabelRes())
        val title = when {
            daysUntilExpiry == 0 ->
                context.getString(R.string.notif_doc_expiry_today, typeLabel, countryName)
            daysUntilExpiry == 1 ->
                context.getString(R.string.notif_doc_expiry_tomorrow, typeLabel, countryName)
            daysUntilExpiry < 60 -> context.resources.getQuantityString(
                R.plurals.notif_doc_expiry_in_days,
                daysUntilExpiry,
                typeLabel,
                daysUntilExpiry,
                countryName,
            )
            else -> {
                val months = daysUntilExpiry / 30
                context.resources.getQuantityString(
                    R.plurals.notif_doc_expiry_in_months,
                    months,
                    typeLabel,
                    months,
                    countryName,
                )
            }
        }
        val body = when (type) {
            PersonalDocumentType.PASSPORT ->
                context.getString(R.string.notif_doc_expiry_text_passport)
            else -> context.getString(R.string.notif_doc_expiry_text_generic)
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
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                NotificationCompat.Builder(context, CHANNEL_EXPIRY)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(context.getString(R.string.notif_doc_expiry_private_title))
                    .setContentText(context.getString(R.string.notif_doc_expiry_private_text))
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .build(),
            )
            .build()
        manager.notify(
            NOTIFICATION_TAG_EXPIRY,
            ("$documentId-$daysUntilExpiry").hashCode(),
            notification,
        )
    }

    private fun PersonalDocumentType.shortLabelRes(): Int = when (this) {
        PersonalDocumentType.PASSPORT -> R.string.notif_doc_type_passport
        PersonalDocumentType.ID_CARD -> R.string.notif_doc_type_id_card
        PersonalDocumentType.DRIVERS_LICENSE -> R.string.notif_doc_type_drivers_license
        PersonalDocumentType.RESIDENCE_PERMIT -> R.string.notif_doc_type_residence_permit
        PersonalDocumentType.OTHER -> R.string.notif_doc_type_other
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
