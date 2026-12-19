package com.fahrnerlabs.nomadtrack.ui.components

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val holdStrings = HoldToConfirmStrings(
    label = "Hold to replace all data",
    doneLabel = "Replacing …",
    cancelledHint = "Released too early. Nothing was replaced.",
    doneHint = "Restoring your backup. Do not close the app.",
    a11yActionLabel = "Replace all data",
    confirmTitle = "Replace all data?",
    confirmBody = "Your records are replaced by the backup. This cannot be undone.",
    confirmButtonLabel = "Replace all data",
)

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class HoldToConfirmButtonTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class RecordingHaptic : HapticFeedback {
        val types = mutableListOf<HapticFeedbackType>()
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            types += hapticFeedbackType
        }
    }

    private fun setContent(
        reducedMotion: Boolean = false,
        onConfirmed: () -> Unit = {},
        haptic: RecordingHaptic = RecordingHaptic(),
        fontScale: Float = 1f,
        strings: HoldToConfirmStrings = holdStrings,
    ): RecordingHaptic {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            NomadTrackTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalHapticFeedback provides haptic,
                    LocalDensity provides Density(baseDensity.density, fontScale),
                ) {
                    HoldToConfirmButton(
                        strings = strings,
                        onConfirmed = onConfirmed,
                        reducedMotion = reducedMotion,
                    )
                }
            }
        }
        return haptic
    }

    private fun press() {
        composeRule.onNodeWithTag("hold_confirm_button").performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
    }

    private fun release() {
        composeRule.onNodeWithTag("hold_confirm_button").performTouchInput { up() }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
    }

    private fun fillNode() = composeRule.onNodeWithTag("hold_fill", useUnmergedTree = true)

    private fun hasFill(): Boolean =
        composeRule.onAllNodesWithTag("hold_fill", useUnmergedTree = true)
            .fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `rest state shows the hold label the hint and an outlined danger button`() {
        setContent()

        composeRule.onNodeWithText("Hold to replace all data").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Press and hold for 2 seconds. Letting go stops it.",
        ).assertIsDisplayed()
        composeRule.onAllNodesWithTag("hold_fill").fetchSemanticsNodes().let {
            assertTrue("no fill before pressing", it.isEmpty())
        }
    }

    @Test
    fun `holding for two seconds confirms with a tick at one second and a strong confirm`() {
        composeRule.mainClock.autoAdvance = false
        var confirmed = 0
        val haptic = setContent(onConfirmed = { confirmed++ })

        press()
        composeRule.mainClock.advanceTimeBy(100)
        assertEquals(0, confirmed)
        composeRule.onNodeWithText("Keep holding …").assertIsDisplayed()

        composeRule.mainClock.advanceTimeBy(950)
        assertEquals(0, confirmed)
        fillNode().assertIsDisplayed()
        assertTrue(
            "a light tick at each second",
            haptic.types.contains(HapticFeedbackType.SegmentTick),
        )

        composeRule.mainClock.advanceTimeBy(1100)
        assertEquals(1, confirmed)
        assertEquals(HapticFeedbackType.LongPress, haptic.types.last())
        composeRule.onNodeWithText("Replacing …").assertIsDisplayed()
        composeRule.onNodeWithText("Restoring your backup. Do not close the app.")
            .assertIsDisplayed()
    }

    @Test
    fun `releasing early cancels nothing is confirmed and the fill runs back in 250 ms`() {
        composeRule.mainClock.autoAdvance = false
        var confirmed = 0
        val haptic = setContent(onConfirmed = { confirmed++ })

        press()
        composeRule.mainClock.advanceTimeBy(1200)
        fillNode().assertIsDisplayed()
        val heldWidth = fillNode().fetchSemanticsNode().boundsInRoot.width

        release()
        composeRule.mainClock.advanceTimeBy(100)
        val midWidth = fillNode().fetchSemanticsNode().boundsInRoot.width
        assertTrue("run-back should still be mid-way: $midWidth / $heldWidth", midWidth < heldWidth)

        composeRule.mainClock.advanceTimeBy(250)
        assertEquals(0, confirmed)
        assertTrue("fill cleared after the run-back", !hasFill())
        composeRule.onNodeWithText("Released too early. Nothing was replaced.")
            .assertIsDisplayed()
        assertEquals(2, haptic.types.count { it == HapticFeedbackType.SegmentTick })
    }

    @Test
    fun `reduced motion steps the fill once a second and counts the label`() {
        composeRule.mainClock.autoAdvance = false
        var confirmed = 0
        setContent(reducedMotion = true, onConfirmed = { confirmed++ })

        press()
        composeRule.mainClock.advanceTimeBy(100)
        composeRule.onNodeWithText("Keep holding · 0 of 2 s").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Reduced motion: the bar moves once a second and the label counts. Keep holding.",
        ).assertIsDisplayed()
        assertTrue(!hasFill())

        composeRule.mainClock.advanceTimeBy(1100)
        composeRule.onNodeWithText("Keep holding · 1 of 2 s").assertIsDisplayed()
        fillNode().assertIsDisplayed()

        composeRule.mainClock.advanceTimeBy(1100)
        assertEquals(1, confirmed)
        composeRule.onNodeWithText("Replacing …").assertIsDisplayed()
    }

    @Test
    fun `reduced motion resets the fill at once on early release`() {
        composeRule.mainClock.autoAdvance = false
        var confirmed = 0
        setContent(reducedMotion = true, onConfirmed = { confirmed++ })

        press()
        composeRule.mainClock.advanceTimeBy(1100)
        fillNode().assertIsDisplayed()
        release()
        composeRule.mainClock.advanceTimeBy(16)
        assertEquals(0, confirmed)
        assertTrue(!hasFill())
        composeRule.onNodeWithText("Hold to replace all data").assertIsDisplayed()
        composeRule.onNodeWithText("Released too early. Nothing was replaced.")
            .assertIsDisplayed()
    }

    @Test
    fun `the hold button is one merged node with the label once role button and the custom action`() {
        setContent()

        val button = composeRule.onNodeWithTag("hold_confirm_button")
        button.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        button.assert(
            SemanticsMatcher("has the label once and no content description") { node ->
                val texts = if (node.config.contains(SemanticsProperties.Text)) {
                    node.config[SemanticsProperties.Text].map { it.text }
                } else {
                    emptyList()
                }
                val description = node.config.contains(SemanticsProperties.ContentDescription)
                texts == listOf("Hold to replace all data") && !description
            },
        )
        button.assert(
            SemanticsMatcher("has the click action and the custom action Replace all data") { node ->
                node.config.contains(SemanticsActions.OnClick) &&
                    node.config.contains(SemanticsActions.CustomActions) &&
                    node.config[SemanticsActions.CustomActions]
                        .any { it.label == "Replace all data" }
            },
        )
        composeRule.onAllNodesWithText("Hold to replace all data").assertCountEquals(1)
        composeRule.onAllNodesWithText("Hold to replace all data", useUnmergedTree = true)
            .assertCountEquals(1)
        composeRule.onAllNodesWithContentDescription("Hold to replace all data", useUnmergedTree = true)
            .assertCountEquals(0)
        composeRule.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertCountEquals(1)
    }

    @Test
    fun `talkback activation shows the hint instead of opening the confirm dialog`() {
        var confirmed = 0
        setContent(onConfirmed = { confirmed++ })

        composeRule.onNodeWithTag("hold_confirm_button")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()

        assertEquals(0, confirmed)
        assertTrue(
            composeRule.onAllNodesWithTag("nomad_dialog").fetchSemanticsNodes().isEmpty(),
        )
        val hint = "Hold to replace all data, or use the action Replace all data"
        composeRule.onNodeWithText(hint).assertIsDisplayed().assert(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
        )
    }

    @Test
    fun `a plain tap shows the hint and neither confirms nor opens the confirm dialog`() {
        var confirmed = 0
        setContent(onConfirmed = { confirmed++ })

        composeRule.onNodeWithTag("hold_confirm_button").performTouchInput {
            down(center)
            up()
        }
        composeRule.waitForIdle()

        assertEquals(0, confirmed)
        assertTrue(
            composeRule.onAllNodesWithTag("nomad_dialog").fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithText(
            "Hold to replace all data, or use the action Replace all data",
        ).assertIsDisplayed().assert(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
        )
    }

    @Test
    fun `the fill label is exactly aligned with the rest label at one third and two thirds of the hold`() {
        composeRule.mainClock.autoAdvance = false
        setContent()

        press()
        composeRule.mainClock.advanceTimeBy(100)
        composeRule.mainClock.advanceTimeBy(566)
        composeRule.waitForIdle()
        assertEquals(labelBounds("hold_label"), labelBounds("hold_label_fill"))
        composeRule.onAllNodesWithText("Hold to replace all data").assertCountEquals(1)
        composeRule.onAllNodesWithText("Hold to replace all data", useUnmergedTree = true)
            .assertCountEquals(1)

        composeRule.mainClock.advanceTimeBy(667)
        composeRule.waitForIdle()
        assertEquals(labelBounds("hold_label"), labelBounds("hold_label_fill"))
    }

    @Test
    fun `the fill label wraps and aligns identically at 2x font`() {
        composeRule.mainClock.autoAdvance = false
        val longLabel = "Hold to replace all data with the backup stored on this phone"
        setContent(
            fontScale = 2f,
            strings = holdStrings.copy(label = longLabel),
        )

        press()
        composeRule.mainClock.advanceTimeBy(100)
        composeRule.mainClock.advanceTimeBy(566)
        composeRule.waitForIdle()
        val base = labelBounds("hold_label")
        val fill = labelBounds("hold_label_fill")
        assertEquals(base, fill)
        val layouts = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(longLabel, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertTrue("the label must wrap to two lines", layouts.single().lineCount > 1)
    }

    private fun labelBounds(tag: String) =
        composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    @Test
    fun `custom action opens the extra confirm and confirms without a hold`() {
        var confirmed = 0
        setContent(onConfirmed = { confirmed++ })

        val button = composeRule.onNodeWithTag("hold_confirm_button")
        button.performCustomAccessibilityActionWithLabel("Replace all data")
        composeRule.onNodeWithTag("nomad_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Replace all data?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(0, confirmed)
        assertTrue(composeRule.onAllNodesWithText("Replace all data?").fetchSemanticsNodes().isEmpty())

        button.performCustomAccessibilityActionWithLabel("Replace all data")
        composeRule.onNodeWithText("Replace all data").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, confirmed)
    }
}
