package com.fahrnerlabs.nomadtrack.debug.scenario

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class DebugScenarioReceiverManifestTest {

    @Test
    fun `receiver requires the dump permission and stays reachable from adb shell`() {
        val context = RuntimeEnvironment.getApplication()
        val info = context.packageManager.getReceiverInfo(
            ComponentName(context, DebugScenarioReceiver::class.java),
            PackageManager.GET_META_DATA,
        )
        assertTrue(info.exported)
        assertEquals(Manifest.permission.DUMP, info.permission)
    }
}
