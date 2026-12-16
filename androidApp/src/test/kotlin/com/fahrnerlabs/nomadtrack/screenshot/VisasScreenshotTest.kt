package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.model.VisasUiState
import com.fahrnerlabs.nomadtrack.ui.screens.VisasScreen
import com.fahrnerlabs.nomadtrack.ui.screens.VisasScreenActions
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
class VisasScreenshotTest {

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
    fun visasPastLight() = capture(
        "visas_past_light",
        darkTheme = false,
        beforeCapture = { composeRule.onNodeWithTag("visas_past_toggle").performClick() },
    ) {
        visasScreen(ScreenshotSampleData.visasPastState)
    }

    @Test
    fun visasPastDark() = capture(
        "visas_past_dark",
        darkTheme = true,
        beforeCapture = { composeRule.onNodeWithTag("visas_past_toggle").performClick() },
    ) {
        visasScreen(ScreenshotSampleData.visasPastState)
    }

    @Test
    fun visasExpiredAttentionLight() = capture("visas_expired_attention_light", darkTheme = false) {
        visasScreen(ScreenshotSampleData.visasExpiredAttentionState)
    }

    @Test
    fun visasExpiredAttentionDark() = capture("visas_expired_attention_dark", darkTheme = true) {
        visasScreen(ScreenshotSampleData.visasExpiredAttentionState)
    }

    @Test
    fun visasOnlyPastLight() = capture("visas_only_past_light", darkTheme = false) {
        visasScreen(ScreenshotSampleData.visasOnlyPastState)
    }

    @Test
    fun visasOnlyPastDark() = capture("visas_only_past_dark", darkTheme = true) {
        visasScreen(ScreenshotSampleData.visasOnlyPastState)
    }

    @Composable
    private fun visasScreen(state: VisasUiState) {
        VisasScreen(
            state = state,
            actions = VisasScreenActions(
                onVisaClick = {},
                onPersonalDocumentClick = {},
                onAddVisaClick = {},
                onProfileClick = {},
                onSettingsClick = {},
            ),
        )
    }

    private fun capture(
        name: String,
        darkTheme: Boolean,
        beforeCapture: () -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = darkTheme) {
                content()
            }
        }
        composeRule.waitForIdle()
        beforeCapture()
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("$name.png")
    }
}
