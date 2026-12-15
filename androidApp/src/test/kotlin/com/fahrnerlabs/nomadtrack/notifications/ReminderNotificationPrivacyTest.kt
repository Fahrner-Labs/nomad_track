package com.fahrnerlabs.nomadtrack.notifications

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminder
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderKind
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderStepKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class ReminderNotificationPrivacyTest {

    private val context = RuntimeEnvironment.getApplication()
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Before
    fun setUp() {
        manager.cancelAll()
        VisaNotifications.ensureChannels(context)
        DocumentNotifications.ensureChannels(context)
        LimitNotifications.ensureChannels(context)
    }

    @Test
    fun `visa expiry reminder is private and its public version hides the days and country`() {
        VisaNotifications.postExpiryReminder(
            context = context,
            visaId = 7,
            countryCode = "DE",
            daysUntilExpiry = 23,
        )
        assertPrivateReminderWithoutNumbers(publicTitle = "Visa expiry reminder")
    }

    @Test
    fun `document expiry reminder is private and its public version hides the days and country`() {
        DocumentNotifications.postExpiryReminder(
            context = context,
            documentId = 8,
            type = PersonalDocumentType.PASSPORT,
            countryCode = "DE",
            daysUntilExpiry = 150,
        )
        assertPrivateReminderWithoutNumbers(publicTitle = "Document expiry reminder")
    }

    @Test
    fun `trip visa reminder is private and its public version hides the days and country`() {
        VisaNotifications.postTripVisaReminder(
            context = context,
            tripId = 9,
            countryCode = "VN",
            daysUntilStart = 42,
        )
        assertPrivateReminderWithoutNumbers(publicTitle = "Trip visa reminder")
    }

    @Test
    fun `Schengen limit reminder is private and its public version hides the days`() {
        LimitNotifications.postLimitReminder(
            context = context,
            reminder = LimitReminder(
                kind = LimitReminderKind.SCHENGEN,
                countryCode = null,
                visaId = null,
                limitDays = 90,
                daysUsed = 78,
                daysLeft = 12,
                stepKind = LimitReminderStepKind.WARNING,
            ),
        )
        assertPrivateReminderWithoutNumbers(publicTitle = "Limit reminder")
    }

    @Test
    fun `183 day limit reminder is private and its public version hides the days and country`() {
        LimitNotifications.postLimitReminder(
            context = context,
            reminder = LimitReminder(
                kind = LimitReminderKind.TAX_183,
                countryCode = "DE",
                visaId = null,
                limitDays = 183,
                daysUsed = 183,
                daysLeft = -1,
                stepKind = LimitReminderStepKind.REACHED,
            ),
        )
        assertPrivateReminderWithoutNumbers(publicTitle = "Limit reminder")
    }

    @Test
    fun `stay permission limit reminder is private and its public version hides the days and country`() {
        LimitNotifications.postLimitReminder(
            context = context,
            reminder = LimitReminder(
                kind = LimitReminderKind.STAY_PERMISSION,
                countryCode = "TH",
                visaId = 3,
                limitDays = 30,
                daysUsed = 32,
                daysLeft = -2,
                stepKind = LimitReminderStepKind.REACHED,
            ),
        )
        assertPrivateReminderWithoutNumbers(publicTitle = "Limit reminder")
    }

    private fun assertPrivateReminderWithoutNumbers(publicTitle: String) {
        val notification = shadowOf(manager).allNotifications.single()
        assertEquals(Notification.VISIBILITY_PRIVATE, notification.visibility)
        val publicVersion = requireNotNull(notification.publicVersion) { "no public version" }
        val title = publicVersion.extras.getCharSequence(Notification.EXTRA_TITLE).toString()
        val text = publicVersion.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        assertEquals(publicTitle, title)
        assertFalse("public title must not expose a number: $title", Regex("\\d").containsMatchIn(title))
        assertFalse("public text must not expose a number: $text", Regex("\\d").containsMatchIn(text))
    }
}
