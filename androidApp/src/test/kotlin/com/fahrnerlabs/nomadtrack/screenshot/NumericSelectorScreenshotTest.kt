package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.components.NumericSelectorContent
import com.fahrnerlabs.nomadtrack.ui.components.NumericSelectorSpec
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.github.takahirom.roborazzi.captureRoboImage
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
class NumericSelectorScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val plusMinus = NumericSelectorSpec(
        label = "Reminders per document",
        unit = "",
        min = 1.0,
        max = 5.0,
        step = 1.0,
        defaultValue = 3.0,
    )
    private val quickPicks = NumericSelectorSpec(
        label = "Warn at this share of a stay left",
        unit = "%",
        min = 10.0,
        max = 30.0,
        step = 1.0,
        defaultValue = 20.0,
    )
    private val ruler = NumericSelectorSpec(
        label = "Remind before a passport expires",
        unit = "days",
        min = 60.0,
        max = 365.0,
        step = 5.0,
        defaultValue = 180.0,
    )

    @Test
    fun plusMinusLight() = capture("numeric_selector_plus_minus_light", darkTheme = false, verify = {
        composeRule.onNodeWithText("Range 1 to 5, step 1 · few values, so plus and minus only").assertIsDisplayed()
    }) {
        NumericSelectorContent(plusMinus, initialValue = 3.0, onConfirm = {}, onCancel = {})
    }

    @Test
    fun plusMinusDark() = capture("numeric_selector_plus_minus_dark", darkTheme = true, verify = {
        composeRule.onNodeWithText("Range 1 to 5, step 1 · few values, so plus and minus only").assertIsDisplayed()
    }) {
        NumericSelectorContent(plusMinus, initialValue = 3.0, onConfirm = {}, onCancel = {})
    }

    @Test
    fun quickPicksLight() = capture("numeric_selector_quick_picks_light", darkTheme = false, verify = {
        composeRule.onNodeWithText("15 %").assertIsDisplayed()
    }) {
        NumericSelectorContent(quickPicks, initialValue = 20.0, onConfirm = {}, onCancel = {})
    }

    @Test
    fun quickPicksDark() = capture("numeric_selector_quick_picks_dark", darkTheme = true, verify = {
        composeRule.onNodeWithText("15 %").assertIsDisplayed()
    }) {
        NumericSelectorContent(quickPicks, initialValue = 20.0, onConfirm = {}, onCancel = {})
    }

    @Test
    fun rulerLight() = capture("numeric_selector_ruler_light", darkTheme = false) {
        NumericSelectorContent(ruler, initialValue = 240.0, onConfirm = {}, onCancel = {})
    }

    @Test
    fun rulerDark() = capture("numeric_selector_ruler_dark", darkTheme = true) {
        NumericSelectorContent(ruler, initialValue = 240.0, onConfirm = {}, onCancel = {})
    }

    private fun capture(
        name: String,
        darkTheme: Boolean,
        verify: () -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = darkTheme) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter),
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        content()
                    }
                }
            }
        }
        composeRule.waitForIdle()
        verify()
        composeRule.onRoot().captureRoboImage("$name.png")
    }
}
