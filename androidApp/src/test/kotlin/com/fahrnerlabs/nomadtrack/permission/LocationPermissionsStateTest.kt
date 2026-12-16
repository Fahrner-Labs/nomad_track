package com.fahrnerlabs.nomadtrack.permission

import android.Manifest
import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class LocationPermissionsStateTest {

    @Test
    fun `coarse location alone counts as foreground granted`() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
        assertFalse(LocationPermissionsState.read(app).foregroundGranted)

        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)

        assertTrue(LocationPermissionsState.read(app).foregroundGranted)
    }

    @Test
    fun `tracking readiness needs foreground and background not notifications or battery`() {
        val ready = LocationPermissionsState(
            foregroundGranted = true,
            backgroundGranted = true,
            notificationsGranted = false,
            batteryOptimizationIgnored = false,
        )
        assertTrue(ready.isTrackingReady)
        assertFalse(ready.copy(backgroundGranted = false).isTrackingReady)
        assertFalse(ready.copy(foregroundGranted = false).isTrackingReady)
    }
}
