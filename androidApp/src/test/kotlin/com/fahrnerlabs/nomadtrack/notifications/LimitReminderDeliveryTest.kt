package com.fahrnerlabs.nomadtrack.notifications

import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminder
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderKind
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderMarker
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderStepKind
import com.fahrnerlabs.nomadtrack.domain.usecase.PendingLimitReminder
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LimitReminderDeliveryTest {

    @Test
    fun `acknowledges each reminder only after its post succeeds`() = runTest {
        val first = pending("schengen", LimitReminderKind.SCHENGEN, 78)
        val second = pending("tax:DE", LimitReminderKind.TAX_183, 146)
        val posted = mutableListOf<LimitReminder>()
        val acknowledged = mutableListOf<String>()

        deliverLimitReminders(
            pending = listOf(first, second),
            post = { reminder ->
                posted.add(reminder)
                assertEquals(acknowledged.size, posted.size - 1)
            },
            acknowledge = { item -> acknowledged.add(item.limitKey) },
        )

        assertEquals(listOf(first.reminder, second.reminder), posted)
        assertEquals(listOf("schengen", "tax:DE"), acknowledged)
    }

    @Test
    fun `a failed post leaves that marker and later markers unacknowledged for retry`() = runTest {
        val first = pending("schengen", LimitReminderKind.SCHENGEN, 87)
        val second = pending("tax:DE", LimitReminderKind.TAX_183, 146)
        val acknowledged = mutableListOf<String>()

        var failed = false
        try {
            deliverLimitReminders(
                pending = listOf(first, second),
                post = { reminder ->
                    check(reminder.kind != LimitReminderKind.TAX_183) { "notify failed" }
                },
                acknowledge = { item -> acknowledged.add(item.limitKey) },
            )
        } catch (_: IllegalStateException) {
            failed = true
        }

        assertTrue(failed)
        assertEquals(listOf("schengen"), acknowledged)
    }

    private fun pending(
        limitKey: String,
        kind: LimitReminderKind,
        daysUsed: Int,
    ): PendingLimitReminder {
        val stepKind = LimitReminderStepKind.WARNING
        return PendingLimitReminder(
            limitKey = limitKey,
            marker = LimitReminderMarker(
                step = daysUsed,
                stepKind = stepKind,
                warningLead = 12,
                periodKey = "period",
            ),
            reminder = LimitReminder(
                kind = kind,
                countryCode = if (kind == LimitReminderKind.TAX_183) "DE" else null,
                visaId = null,
                limitDays = if (kind == LimitReminderKind.TAX_183) 183 else 90,
                daysUsed = daysUsed,
                daysLeft = if (kind == LimitReminderKind.TAX_183) 37 else 12,
                stepKind = stepKind,
            ),
        )
    }
}
