package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeWithVelocity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * ScreenHeader over real screen content that starts at the top edge behind the header,
 * at rest and after scrolling: the header background must hide the content, and the
 * divider appears only once the content has scrolled under it.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "en-rUS-w411dp-h891dp-420dpi",
    application = Application::class,
)
class ScreenHeaderOverlapScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun overlapLightFont100() = capture("screen_header_overlap_light_font100", false, 1f, scrolled = false)

    @Test
    fun overlapDarkFont100() = capture("screen_header_overlap_dark_font100", true, 1f, scrolled = false)

    @Test
    fun overlapLightFont200() = capture("screen_header_overlap_light_font200", false, 2f, scrolled = false)

    @Test
    fun overlapDarkFont200() = capture("screen_header_overlap_dark_font200", true, 2f, scrolled = false)

    @Test
    fun scrolledLightFont100() = capture("screen_header_scrolled_light_font100", false, 1f, scrolled = true)

    @Test
    fun scrolledDarkFont100() = capture("screen_header_scrolled_dark_font100", true, 1f, scrolled = true)

    @Test
    fun scrolledLightFont200() = capture("screen_header_scrolled_light_font200", false, 2f, scrolled = true)

    @Test
    fun scrolledDarkFont200() = capture("screen_header_scrolled_dark_font200", true, 2f, scrolled = true)

    private fun capture(name: String, darkTheme: Boolean, fontScale: Float, scrolled: Boolean) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = fontScale)) {
                NomadTrackTheme(darkTheme = darkTheme) {
                    OverlapPreview()
                }
            }
        }
        composeRule.waitForIdle()
        if (scrolled) {
            composeRule.onNodeWithTag("overlap_list").performTouchInput {
                swipeWithVelocity(
                    start = androidx.compose.ui.geometry.Offset(centerX, centerY + height * 0.15f),
                    end = androidx.compose.ui.geometry.Offset(centerX, centerY - height * 0.15f),
                    endVelocity = 0f,
                    durationMillis = 600,
                )
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("screen_header_divider").assertIsDisplayed()
        }
        composeRule.onRoot().captureRoboImage("$name.png")
    }

    @Composable
    private fun OverlapPreview() {
        val colors = MaterialTheme.nomadColors
        ScreenScaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                ScreenHeader.TopLevel(
                    title = "Today",
                    subtitle = "26 Dec · Tracking on",
                    onProfileClick = {},
                    onSettingsClick = {},
                )
            },
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("overlap_list"),
                contentPadding = PaddingValues(0.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items((0 until 12).toList()) { index ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("overlap_card_$index"),
                        colors = CardDefaults.cardColors(
                            containerColor = colors.card,
                            contentColor = colors.ink,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Card ${index + 1}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Caption line that must not show through the header",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.muted,
                            )
                        }
                    }
                }
            }
        }
    }
}
