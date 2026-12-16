package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class OnboardingWelcomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent(
        hasData: Boolean,
        onStartFresh: () -> Unit = {},
        onRestore: () -> Unit = {},
        fontScale: Float = 1f,
    ) {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            NomadTrackTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalDensity provides Density(baseDensity.density, fontScale),
                ) {
                    OnboardingWelcomeScreen(
                        hasData = hasData,
                        onStartFresh = onStartFresh,
                        onRestore = onRestore,
                    )
                }
            }
        }
    }

    @Test
    fun `fresh install offers two equal choices start fresh and restore from a backup`() {
        var fresh = false
        var restore = false
        setContent(hasData = false, onStartFresh = { fresh = true }, onRestore = { restore = true })

        composeRule.onNodeWithTag("onboarding_welcome_title").assertIsDisplayed()
        composeRule.onNodeWithText("HOW DO YOU WANT TO BEGIN?").assertIsDisplayed()
        composeRule.onNodeWithText("Start fresh").assertIsDisplayed()
        composeRule.onNodeWithText("Set up your starting country and first stay").assertIsDisplayed()
        composeRule.onNodeWithText("Restore from a backup").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Bring back stays, documents and trips from a NomadTrack backup file",
        ).assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("Get started").fetchSemanticsNodes().isEmpty(),
        )

        composeRule.onNodeWithTag("onboarding_fresh").performClick()
        assertTrue(fresh)
        composeRule.onNodeWithTag("onboarding_restore").performClick()
        assertTrue(restore)
    }

    @Test
    fun `re-entered with data shows get started and no restore choice`() {
        var started = false
        setContent(hasData = true, onStartFresh = { started = true })

        composeRule.onNodeWithTag("onboarding_get_started").assertIsDisplayed()
        composeRule.onNodeWithText("Get started").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("Restore from a backup").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithTag("onboarding_restore").fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithTag("onboarding_get_started").performClick()
        assertTrue(started)
    }

    @Test
    fun `the two choices are equal cards and meet the 48 dp touch target`() {
        setContent(hasData = false)
        val fresh = composeRule.onNodeWithTag("onboarding_fresh").fetchSemanticsNode()
        val restore = composeRule.onNodeWithTag("onboarding_restore").fetchSemanticsNode()
        val minPx = with(composeRule.density) { 48.dp.toPx() }
        assertTrue(fresh.boundsInRoot.height >= minPx)
        assertTrue(restore.boundsInRoot.height >= minPx)
        assertEquals(fresh.boundsInRoot.height, restore.boundsInRoot.height, 0.5f)
        assertEquals(fresh.boundsInRoot.width, restore.boundsInRoot.width, 0.5f)
    }


    @Test
    fun `large font keeps both choices visible and tappable`() {
        setContent(hasData = false, fontScale = 2f)
        composeRule.onNodeWithTag("onboarding_welcome_title").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_fresh").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_restore").assertIsDisplayed()
    }

    @Test
    fun `talkback order reads badge title body privacy disclaimer then the choices`() {
        setContent(hasData = false)
        val order = listOf(
            "onboarding_welcome_badge",
            "onboarding_welcome_title",
            "onboarding_welcome_body",
            "onboarding_welcome_privacy",
            "onboarding_welcome_disclaimer",
            "onboarding_begin",
            "onboarding_fresh",
            "onboarding_restore",
        )
        val tops = order.map { tag ->
            composeRule.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y
        }
        for (i in 1 until tops.size) {
            assertTrue(
                "${order[i - 1]} (${tops[i - 1]}) must be above ${order[i]} (${tops[i]})",
                tops[i - 1] < tops[i],
            )
        }
    }
}
