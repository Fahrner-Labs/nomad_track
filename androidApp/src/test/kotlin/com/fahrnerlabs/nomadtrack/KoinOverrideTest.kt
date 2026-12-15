package com.fahrnerlabs.nomadtrack

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.debug.scenario.DebugNomadTrackApplication
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class KoinOverrideTest {

    @Test
    fun `the base application does not allow koin overrides`() {
        val app = object : NomadTrackApplication() {
            fun overridesAllowed(): Boolean = allowKoinOverrides()
        }
        assertFalse(app.overridesAllowed())
    }

    @Test
    fun `the debug application allows koin overrides`() {
        assertTrue(DebugNomadTrackApplication().allowKoinOverrides())
    }
}
