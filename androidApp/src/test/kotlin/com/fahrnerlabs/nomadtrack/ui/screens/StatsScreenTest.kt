package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.screenshot.ScreenshotSampleData
import com.fahrnerlabs.nomadtrack.ui.model.StatsUiState
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class StatsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `normal state shows the summary figures, country ledger and monthly chart`() {
        setContent(ScreenshotSampleData.statsState)

        composeRule.onNodeWithText("Statistics").assertIsDisplayed()
        composeRule.onNodeWithText("2024").assertIsDisplayed()
        composeRule.onNodeWithText("COUNTRIES").assertIsDisplayed()
        composeRule.onNodeWithText("DAYS RECORDED").assertIsDisplayed()
        composeRule.onNodeWithText("BORDER CROSSINGS").assertIsDisplayed()
        composeRule.onNodeWithText("LONGEST STAY").assertIsDisplayed()
        composeRule.onNodeWithText("5").assertIsDisplayed()
        composeRule.onNodeWithText("286").assertIsDisplayed()
        composeRule.onNodeWithText("11").assertIsDisplayed()
        composeRule.onNodeWithText("61").assertIsDisplayed()
        composeRule.onNodeWithText("Germany").assertIsDisplayed()
        composeRule.onNodeWithText("142").assertIsDisplayed()
        assertEquals(5, composeRule.onAllNodesWithTag("stats_country_row").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("stats_month_chart").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Warning", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `monthly chart announces its average and highest month for TalkBack`() {
        setContent(ScreenshotSampleData.statsState)

        val chart = composeRule.onNodeWithTag("stats_month_chart").fetchSemanticsNode()
        val description = chart.config[SemanticsProperties.ContentDescription].joinToString(" ")
        assertTrue(description.contains("average 24 days"))
        assertTrue(description.contains("highest 30 days"))
    }

    @Test
    fun `little data keeps numbers, shows the progress bar and one sentence, and hides the chart`() {
        setContent(ScreenshotSampleData.statsLittleDataState)

        composeRule.onNodeWithText("9 of 14 days. Monthly charts appear after 14 days of recording.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("stats_little_progress").assertIsDisplayed()
        assertTrue(
            "no chart before 14 recorded days",
            composeRule.onAllNodesWithTag("stats_month_chart", useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithText("1").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("9").fetchSemanticsNodes().size >= 2)
        composeRule.onNodeWithText("Germany").assertIsDisplayed()
    }

    @Test
    fun `empty state names both next actions and check tracking raises its callback`() {
        var checkTracking = false
        setContent(ScreenshotSampleData.statsEmptyState, onCheckTrackingClick = { checkTracking = true })

        composeRule.onNodeWithText("No statistics yet").assertIsDisplayed()
        composeRule.onNodeWithText("Add a past stay").assertIsDisplayed()
        composeRule.onNodeWithText("Check tracking").performClick()
        assertTrue(checkTracking)
    }

    @Test
    fun `add a past stay opens the stay form`() {
        setContent(ScreenshotSampleData.statsEmptyState)

        composeRule.onNodeWithText("Add a past stay").performClick()
        composeRule.onNodeWithText("Add stay").assertIsDisplayed()
    }

    @Test
    fun `loading marks the area busy and shows no figures, chart, status or loud element`() {
        setContent(ScreenshotSampleData.statsLoadingState)

        composeRule.onNodeWithText("Statistics").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("stats_country_row").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("stats_country_warning").fetchSemanticsNodes().isEmpty())
        assertTrue(
            composeRule.onAllNodesWithTag("stats_month_chart", useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty(),
        )
        listOf("Warning", "Normal", "Danger", "Good").forEach { label ->
            assertTrue(
                "loading must not show \"$label\"",
                composeRule.onAllNodesWithText(label, substring = true).fetchSemanticsNodes().isEmpty(),
            )
        }
    }

    @Test
    fun `warning state colours only the selected country and shows the status in text`() {
        setContent(ScreenshotSampleData.statsWarningState)

        composeRule.onNodeWithTag("stats_country_warning").assertIsDisplayed()
        composeRule.onNodeWithText("Warning · 33 days left").assertIsDisplayed()
        assertEquals(4, composeRule.onAllNodesWithTag("stats_country_row").fetchSemanticsNodes().size)
        assertEquals(
            1,
            composeRule.onAllNodesWithText("Warning ·", substring = true).fetchSemanticsNodes().size,
        )
    }

    @Test
    fun `back arrow and empty-state actions meet the 48 dp touch target`() {
        setContent(ScreenshotSampleData.statsEmptyState)
        val minPx = with(composeRule.density) { 48.dp.toPx() }

        val back = composeRule.onNodeWithContentDescription("Back").fetchSemanticsNode().boundsInRoot
        assertTrue("back width ${back.width} < $minPx", back.width >= minPx)
        assertTrue("back height ${back.height} < $minPx", back.height >= minPx)
        listOf("Add a past stay", "Check tracking").forEach { label ->
            val bounds = composeRule.onNodeWithText(label).fetchSemanticsNode().boundsInRoot
            assertTrue("$label height ${bounds.height} < $minPx", bounds.height >= minPx)
        }
    }

    private fun setContent(
        state: StatsUiState,
        onBack: () -> Unit = {},
        onCheckTrackingClick: () -> Unit = {},
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                StatsScreen(
                    state = state,
                    busy = false,
                    actions = StatsScreenActions(
                        onBack = onBack,
                        onCheckTrackingClick = onCheckTrackingClick,
                        onAddStay = { _, _, _, _, _ -> },
                    ),
                )
            }
        }
    }
}
