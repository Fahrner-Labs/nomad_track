package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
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

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class RulesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val defaultUi = RulesUi(
        homeCountryCode = "PT",
        taxYearStartMonth = 1,
        show183DayOnToday = true,
        showSchengenOnToday = true,
        useSimplifiedProjection = true,
    )

    private data class Recorder(
        var country: String? = "unset",
        var month: Int? = null,
        var show183: Boolean? = null,
        var showSchengen: Boolean? = null,
        var simplified: Boolean? = null,
        var reminders: Int = 0,
    )

    private fun actions(recorder: Recorder) = RulesActions(
        onHomeCountryChange = { recorder.country = it },
        onTaxYearStartMonthChange = { recorder.month = it },
        onShow183DayOnTodayChange = { recorder.show183 = it },
        onShowSchengenOnTodayChange = { recorder.showSchengen = it },
        onUseSimplifiedProjectionChange = { recorder.simplified = it },
        onLimitWarningsClick = { recorder.reminders++ },
        onBack = {},
    )

    private fun setContent(
        ui: RulesUi = defaultUi,
        actions: RulesActions = actions(Recorder()),
        fontScale: Float = 1f,
    ) {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            NomadTrackTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalDensity provides Density(baseDensity.density, fontScale),
                ) {
                    RulesScreen(ui = ui, actions = actions)
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `rules shows home country with its flag, tax-year start and counting summary`() {
        setContent()
        composeRule.onNodeWithText("Rules").assertIsDisplayed()
        composeRule.onNodeWithText("Home country").assertIsDisplayed()
        composeRule.onNodeWithText("Portugal").assertIsDisplayed()
        composeRule.onNodeWithText("1 January").assertIsDisplayed()
        composeRule.onNodeWithText("Calendar year · simplified").assertIsDisplayed()
        composeRule.onNodeWithText("The limits are fixed").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `large font keeps the counting title and value visible`() {
        setContent(fontScale = 2f)
        val title = composeRule.onNodeWithText("Counting", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val value = composeRule.onNodeWithText("Calendar year · simplified", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue("Counting title must have width at 2x, was $title", title.width > 0f)
        assertTrue("Counting value must have width at 2x, was $value", value.width > 0f)
        composeRule.onNodeWithText("Counting", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Calendar year · simplified", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `home country picker selects a country`() {
        val recorder = Recorder()
        setContent(actions = actions(recorder))
        composeRule.onNodeWithTag("rules_home_country").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Search by name or code").performTextInput("Thai")
        composeRule.onNodeWithText("Thailand").performClick()
        composeRule.runOnIdle { assertEquals("TH", recorder.country) }
    }

    @Test
    fun `tax-year start picker confirms a month`() {
        val recorder = Recorder()
        setContent(actions = actions(recorder))
        composeRule.onNodeWithTag("rules_tax_year").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("April").performClick()
        composeRule.runOnIdle { assertEquals(4, recorder.month) }
    }

    @Test
    fun `counting picker switches to the last-90-day cadence`() {
        val recorder = Recorder()
        setContent(actions = actions(recorder))
        composeRule.onNodeWithTag("rules_counting").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Last-90-day cadence").performClick()
        composeRule.runOnIdle { assertEquals(false, recorder.simplified) }
    }

    @Test
    fun `show on Today switches change and limit warnings opens reminders`() {
        val recorder = Recorder()
        setContent(actions = actions(recorder))
        composeRule.onNodeWithContentDescription("Show 183-day estimate on Today").performClick()
        composeRule.onNodeWithContentDescription("Show Schengen 90/180 on Today")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("rules_limit_warnings").performScrollTo().performClick()
        composeRule.runOnIdle {
            assertEquals(false, recorder.show183)
            assertEquals(false, recorder.showSchengen)
            assertEquals(1, recorder.reminders)
        }
    }
}
