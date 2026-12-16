package com.fahrnerlabs.nomadtrack.tracking

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class TrackingPreferencesTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("nomadtrack_tracking", Context.MODE_PRIVATE).edit().clear().commit()
        BootCompletedReceiver.setEnabled(context, false)
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("nomadtrack_tracking", Context.MODE_PRIVATE).edit().clear().commit()
        BootCompletedReceiver.setEnabled(context, false)
    }

    private fun receiverState(): Int = context.packageManager.getComponentEnabledSetting(
        ComponentName(context, BootCompletedReceiver::class.java),
    )

    @Test
    fun `boot receiver is enabled only while tracking is on`() {
        val preferences = TrackingPreferences(context)
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED, receiverState())

        preferences.setEnabled(true)
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, receiverState())

        preferences.setEnabled(false)
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED, receiverState())
    }

    @Test
    fun `startup sync enables boot receiver when tracking pref is already on`() {
        context.getSharedPreferences("nomadtrack_tracking", Context.MODE_PRIVATE).edit()
            .putBoolean("tracking_enabled", true).commit()
        BootCompletedReceiver.setEnabled(context, false)

        val preferences = TrackingPreferences(context)
        preferences.syncBootReceiver()

        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, receiverState())
    }

    @Test
    fun `startup sync keeps boot receiver disabled when tracking pref is off`() {
        BootCompletedReceiver.setEnabled(context, true)

        val preferences = TrackingPreferences(context)
        preferences.syncBootReceiver()

        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED, receiverState())
    }
}
