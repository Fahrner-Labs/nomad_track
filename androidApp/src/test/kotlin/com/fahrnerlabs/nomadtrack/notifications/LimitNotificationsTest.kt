package com.fahrnerlabs.nomadtrack.notifications

import android.app.Application
import android.app.NotificationManager
import android.app.Notification
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminder
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderKind
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderStepKind
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class LimitNotificationsTest {

    private val context = RuntimeEnvironment.getApplication()
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Before
    fun setUp() {
        manager.cancelAll()
        LimitNotifications.ensureChannels(context)
    }

    @Test
    fun `Schengen warning shows the days left`() {
        post(
            LimitReminder(
                kind = LimitReminderKind.SCHENGEN,
                countryCode = null,
                visaId = null,
                limitDays = 90,
                daysUsed = 78,
                daysLeft = 12,
                stepKind = LimitReminderStepKind.WARNING,
            ),
        )
        assertEquals("Schengen 90/180 — 12 days left", title())
    }

    @Test
    fun `Schengen overstay uses the glossary term`() {
        post(
            LimitReminder(
                kind = LimitReminderKind.SCHENGEN,
                countryCode = null,
                visaId = null,
                limitDays = 90,
                daysUsed = 95,
                daysLeft = -5,
                stepKind = LimitReminderStepKind.REACHED,
            ),
        )
        assertEquals("Overstay · 5 days over — Schengen 90/180", title())
    }

    @Test
    fun `183 day warning names the country and days left`() {
        post(
            LimitReminder(
                kind = LimitReminderKind.TAX_183,
                countryCode = "DE",
                visaId = null,
                limitDays = 183,
                daysUsed = 146,
                daysLeft = 36,
                stepKind = LimitReminderStepKind.WARNING,
            ),
        )
        assertEquals("183-day rule · Germany — 36 days left", title())
    }

    @Test
    fun `183 day reached uses Limit reached and the country`() {
        post(
            LimitReminder(
                kind = LimitReminderKind.TAX_183,
                countryCode = "DE",
                visaId = null,
                limitDays = 183,
                daysUsed = 183,
                daysLeft = -1,
                stepKind = LimitReminderStepKind.REACHED,
            ),
        )
        assertEquals("Limit reached · 183 days in Germany", title())
    }

    @Test
    fun `stay permission overstay uses the glossary term and country`() {
        post(
            LimitReminder(
                kind = LimitReminderKind.STAY_PERMISSION,
                countryCode = "TH",
                visaId = 3,
                limitDays = 30,
                daysUsed = 32,
                daysLeft = -2,
                stepKind = LimitReminderStepKind.REACHED,
            ),
        )
        assertEquals("Overstay · 2 days over — Thailand stay permission", title())
    }

    @Test
    fun `stay permission reached names the limit and country`() {
        post(
            LimitReminder(
                kind = LimitReminderKind.STAY_PERMISSION,
                countryCode = "TH",
                visaId = 3,
                limitDays = 30,
                daysUsed = 30,
                daysLeft = 0,
                stepKind = LimitReminderStepKind.REACHED,
            ),
        )
        assertEquals("Limit reached · 30 of 30 days in Thailand", title())
    }

    private fun post(reminder: LimitReminder) {
        LimitNotifications.postLimitReminder(context, reminder)
    }

    private fun title(): String {
        val notification = shadowOf(manager).allNotifications.single()
        return notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString()
    }
}
