package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadgePreviewContent
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.util.Locale
import java.util.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "en-rUS-w411dp-h891dp-420dpi",
    application = Application::class,
)
class CountryBadgeScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previousTimeZone: TimeZone
    private lateinit var previousLocale: Locale

    @Before
    fun pinTimeZoneAndLocale() {
        previousTimeZone = TimeZone.getDefault()
        previousLocale = Locale.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        Locale.setDefault(Locale.US)
    }

    @After
    fun restoreTimeZoneAndLocale() {
        TimeZone.setDefault(previousTimeZone)
        Locale.setDefault(previousLocale)
    }

    @Test
    fun countryBadgeLight() = capture("country_badge_light", darkTheme = false)

    @Test
    fun countryBadgeDark() = capture("country_badge_dark", darkTheme = true)

    private fun capture(name: String, darkTheme: Boolean) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = darkTheme) {
                CountryBadgePreviewContent()
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("$name.png")
    }
}
