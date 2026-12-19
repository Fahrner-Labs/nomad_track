package com.fahrnerlabs.nomadtrack.ui.components

import android.app.Application
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class NumericSelectorTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val small = NumericSelectorSpec(
        label = "Reminders per document",
        unit = "",
        min = 1.0,
        max = 5.0,
        step = 1.0,
        defaultValue = 3.0,
    )

    private val medium = NumericSelectorSpec(
        label = "Share of a stay left",
        unit = "%",
        min = 10.0,
        max = 30.0,
        step = 1.0,
        defaultValue = 20.0,
    )

    private val passport = NumericSelectorSpec(
        label = "Remind before a passport expires",
        unit = "days",
        min = 60.0,
        max = 365.0,
        step = 5.0,
        defaultValue = 180.0,
    )

    @Test
    fun `plus and minus step the value and Done confirms the selected value`() {
        var confirmed: Double? = null
        setContent(small, initialValue = 3.0, onConfirm = { confirmed = it })

        composeRule.onNodeWithContentDescription("Increase by 1").performClick()
        valueField().assertTextEquals("4")
        composeRule.onNodeWithContentDescription("Decrease by 1").performClick()
        composeRule.onNodeWithContentDescription("Decrease by 1").performClick()
        valueField().assertTextEquals("2")

        composeRule.onNodeWithText("Done").performClick()
        assertEquals(2.0, confirmed)
    }

    @Test
    fun `Reset restores the old value and Default restores the default`() {
        setContent(medium, initialValue = 12.0)

        composeRule.onNodeWithText("Was 12 %").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Increase by 1").performClick()
        valueField().assertTextEquals("13")
        composeRule.onNodeWithText("Was 12 %").assertIsDisplayed()

        composeRule.onNodeWithText("Reset").performClick()
        valueField().assertTextEquals("12")

        composeRule.onNodeWithText("Default 20").performClick()
        valueField().assertTextEquals("20")
        composeRule.onNodeWithText("Was 12 %").assertIsDisplayed()
    }

    @Test
    fun `Cancel discards the edit and never confirms it`() {
        var confirmed: Double? = null
        var cancelled = false
        setContent(
            passport,
            initialValue = 240.0,
            onConfirm = { confirmed = it },
            onCancel = { cancelled = true },
        )

        composeRule.onNodeWithContentDescription("Increase by 5").performClick()
        valueField().assertTextEquals("245")
        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(true, cancelled)
        assertEquals(null, confirmed)
    }

    @Test
    fun `small range shows plus minus only`() {
        setContent(small, initialValue = 3.0)

        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertDoesNotExist()
        composeRule.onNodeWithText("15 %").assertDoesNotExist()
        composeRule.onNodeWithText("Range 1 to 5, step 1 · few values, so plus and minus only").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Increase by 1").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Decrease by 1").assertIsDisplayed()
    }

    @Test
    fun `medium range shows quick picks and no ruler`() {
        setContent(medium, initialValue = 12.0)

        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertDoesNotExist()
        composeRule.onNodeWithText("15 %").assertIsDisplayed().performClick()
        valueField().assertTextEquals("15")
    }

    @Test
    fun `large range shows the ruler and no quick picks`() {
        setContent(passport, initialValue = 240.0)

        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertIsDisplayed()
        composeRule.onNodeWithText("15 days").assertDoesNotExist()
    }

    @Test
    fun `typing snaps to the step and Done confirms the snapped value`() {
        var confirmed: Double? = null
        setContent(passport, initialValue = 240.0, onConfirm = { confirmed = it })

        valueField().performTextReplacement("63")
        composeRule.onNodeWithText("Done").performClick()
        assertEquals(65.0, confirmed)
    }

    @Test
    fun `typing clamps at the maximum and Done confirms the clamped value`() {
        var confirmed: Double? = null
        setContent(passport, initialValue = 240.0, onConfirm = { confirmed = it })

        valueField().performTextReplacement("999")
        composeRule.onNodeWithText("Done").performClick()
        assertEquals(365.0, confirmed)
    }

    @Test
    fun `slider exposes range info with unit actions set progress and live announcements`() {
        setContent(passport, initialValue = 240.0)
        val slider = composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))

        slider
            .assertContentDescriptionEquals("Remind before a passport expires")
            .assertRangeInfoEquals(
                ProgressBarRangeInfo(
                    current = 240f,
                    range = 60f..365f,
                    steps = 60,
                ),
            )
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "240 days"))
        valueField()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "240 days"))

        slider.performCustomAccessibilityActionWithLabel("Increase by 5")
        valueField().assertTextEquals("245")
        valueField().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "245 days"))

        slider.performCustomAccessibilityActionWithLabel("Decrease by 5")
        valueField().assertTextEquals("240")

        slider.performSemanticsAction(SemanticsActions.SetProgress) { it(300f) }
        valueField().assertTextEquals("300")
        valueField().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "300 days"))
    }

    @Test
    fun `ruler bounds and both screen edges are excluded from system back gestures`() {
        setContent(passport, initialValue = 240.0)
        composeRule.waitForIdle()
        val bounds = composeRule
            .onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .fetchSemanticsNode()
            .boundsInRoot
        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val rects = collectExclusionRects(composeRule.activity.window.decorView)
        assertTrue(
            "Ruler bounds $bounds do not reach the screen edges $root",
            bounds.left <= root.left && bounds.right >= root.right,
        )
        assertTrue(
            "No system gesture exclusion rect covers $bounds to the screen edges $root; rects were $rects",
            rects.any {
                it.left <= root.left && it.top <= bounds.top &&
                    it.right >= root.right && it.bottom >= bounds.bottom
            },
        )
    }

    @Test
    fun `dragging the ruler from the outer edge margin changes the value`() {
        setContent(passport, initialValue = 240.0)
        val slider = composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
        slider.performTouchInput {
            down(Offset(right - 4f, centerY))
            moveBy(Offset(-120f, 0f), delayMillis = 100)
            up()
        }
        composeRule.waitForIdle()
        val text = valueField().fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertTrue("Expected the drag from the right edge margin to change 240, was $text", text != "240")
    }

    @Test
    fun `hardware keyboard arrows page keys home and end adjust the value`() {
        setContent(passport, initialValue = 240.0)
        val slider = composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
        slider.requestFocus()

        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        valueField().assertTextEquals("245")
        composeRule.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        valueField().assertTextEquals("240")
        composeRule.onRoot().performKeyInput { pressKey(Key.PageUp) }
        valueField().assertTextEquals("290")
        composeRule.onRoot().performKeyInput { pressKey(Key.PageDown) }
        valueField().assertTextEquals("240")
        composeRule.onRoot().performKeyInput { pressKey(Key.MoveHome) }
        valueField().assertTextEquals("60")
        composeRule.onRoot().performKeyInput { pressKey(Key.MoveEnd) }
        valueField().assertTextEquals("365")
    }

    private fun setContent(
        spec: NumericSelectorSpec,
        initialValue: Double,
        onConfirm: (Double) -> Unit = {},
        onCancel: () -> Unit = {},
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                NumericSelectorContent(
                    spec = spec,
                    initialValue = initialValue,
                    onConfirm = onConfirm,
                    onCancel = onCancel,
                )
            }
        }
    }

    private fun valueField() = composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetText))

    private fun collectExclusionRects(view: View): List<Rect> {
        val own = view.systemGestureExclusionRects
        val children = if (view is ViewGroup) {
            (0 until view.childCount).flatMap { collectExclusionRects(view.getChildAt(it)) }
        } else {
            emptyList()
        }
        return own + children
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-rDE-w411dp-h891dp-420dpi", application = Application::class)
class NumericSelectorGermanLargeFontTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `passport warning lead keeps the was controls and Done visible at 2x in German`() {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            NomadTrackTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalDensity provides Density(baseDensity.density, fontScale = 2f),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            NumericSelectorContent(
                                spec = NumericSelectorSpec(
                                    label = "Reisepass",
                                    unit = "Tage",
                                    min = 60.0,
                                    max = 365.0,
                                    step = 5.0,
                                    defaultValue = 180.0,
                                ),
                                initialValue = 180.0,
                                onConfirm = {},
                                onCancel = {},
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Vorher 180 Tage").assertIsDisplayed()
        composeRule.onNodeWithText("Zurücksetzen").assertIsDisplayed()
        composeRule.onNodeWithText("Standard 180").assertIsDisplayed()
        composeRule.onNodeWithText("Fertig").assertIsDisplayed()
    }
}
