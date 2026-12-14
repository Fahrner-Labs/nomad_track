package com.fahrnerlabs.nomadtrack.notifications

import android.app.Application
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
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
class SharedPrefsVisaReminderStoreTest {

    private val context = RuntimeEnvironment.getApplication()

    private fun prefs() = context.getSharedPreferences("visa_reminders", Context.MODE_PRIVATE)

    @Before
    fun setUp() {
        prefs().edit().clear().commit()
    }

    @Test
    fun `legacy bucket without a warning lead reads, and clearing removes both keys`() = runTest {
        prefs().edit().putInt("last_fired_bucket_4", 30).commit()
        val store = SharedPrefsVisaReminderStore(context)

        assertEquals(30, store.lastFiredBucket(4))
        assertNull(store.lastFiredWarningLead(4))

        store.setLastFiredWarningLead(4, 90)
        assertEquals(90, SharedPrefsVisaReminderStore(context).lastFiredWarningLead(4))

        store.clearForVisa(4)
        assertNull(store.lastFiredBucket(4))
        assertNull(store.lastFiredWarningLead(4))
    }

    @Test
    fun `clearing all removes both the bucket and warning lead keys`() = runTest {
        val store = SharedPrefsVisaReminderStore(context)
        store.setLastFiredBucket(4, 7)
        store.setLastFiredWarningLead(4, 90)

        store.clearAll()
        assertNull(store.lastFiredBucket(4))
        assertNull(store.lastFiredWarningLead(4))
    }
}
