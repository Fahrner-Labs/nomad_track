package com.fahrnerlabs.nomadtrack.notifications

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderMarker
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderStepKind
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class SharedPrefsLimitReminderStoreTest {

    private val context = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        context.getSharedPreferences("limit_reminders", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun `marker round-trips and clearing removes only that limit`() = runTest {
        val store = SharedPrefsLimitReminderStore(context)
        val marker = LimitReminderMarker(
            step = 146,
            stepKind = LimitReminderStepKind.WARNING,
            warningLead = 36,
            periodKey = "2026-01-01",
        )
        store.setMarker("tax:DE", marker)
        store.setMarker("schengen", marker.copy(step = 72))

        assertEquals(marker, SharedPrefsLimitReminderStore(context).marker("tax:DE"))
        assertEquals(72, store.marker("schengen")?.step)

        store.clearForLimit("tax:DE")
        assertNull(store.marker("tax:DE"))
        assertEquals(72, store.marker("schengen")?.step)

        store.clearAll()
        assertNull(store.marker("schengen"))
    }

    @Test
    fun `malformed stored marker reads as absent`() = runTest {
        context.getSharedPreferences("limit_reminders", android.content.Context.MODE_PRIVATE)
            .edit().putString("marker_tax:DE", "not-a-marker").commit()
        assertNull(SharedPrefsLimitReminderStore(context).marker("tax:DE"))
    }
}
