package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayLimitKind
import com.fahrnerlabs.nomadtrack.ui.model.OverviewSampleData
import com.fahrnerlabs.nomadtrack.ui.model.OverviewUiState
import com.fahrnerlabs.nomadtrack.ui.model.TodayItemUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayLimitsUi
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class TodayScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `inside Schengen shows the hero first and announces the warning level as text`() {
        setContent(OverviewSampleData.insideState)

        composeRule.onNodeWithTag("today_hero").assertIsDisplayed()
        assertHeroLevel("Warning")
        composeRule.onNodeWithText("SCHENGEN 90/180").assertIsDisplayed()
        composeRule.onNodeWithText("12").assertIsDisplayed()

        val heroTop = composeRule.onNodeWithTag("today_hero").fetchSemanticsNode().boundsInRoot.top
        val rowTop = composeRule.onAllNodesWithTag("today_limit_row")[0]
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue("hero ($heroTop) must be above the compact row ($rowTop)", heroTop < rowTop)
        composeRule.onAllNodesWithTag("today_limit_row")[0].assertContentDescriptionEquals("Warning")
        assertTrue(
            "only the hero draws a chart",
            composeRule.onAllNodesWithTag("today_chart", useUnmergedTree = true).fetchSemanticsNodes().size == 1,
        )
    }

    @Test
    fun `outside Schengen puts the stay permission hero first and keeps 183-day as a normal row`() {
        setContent(OverviewSampleData.outsideState)

        assertHeroLevel("Warning")
        composeRule.onNodeWithText("THAILAND · STAY PERMISSION").assertIsDisplayed()
        composeRule.onNodeWithText("5").assertIsDisplayed()
        composeRule.onNodeWithText("days left").assertIsDisplayed()
        composeRule.onAllNodesWithTag("today_limit_row")[0].assertContentDescriptionEquals("Normal")
        composeRule.onNodeWithText("41 of 183 days").assertIsDisplayed()
    }

    @Test
    fun `all clear keeps the nearest limit calm and shows one good row`() {
        setContent(OverviewSampleData.clearState)

        assertHeroLevel("Normal")
        composeRule.onNodeWithText("49").assertIsDisplayed()
        composeRule.onNodeWithTag("today_all_clear").assertContentDescriptionEquals("Good")
        composeRule.onNodeWithText("All limits and documents are in order").assertIsDisplayed()
    }

    @Test
    fun `little data keeps numbers but replaces the chart with a progress bar and one sentence`() {
        setContent(OverviewSampleData.littleDataState)

        composeRule.onNodeWithText(
            "Charts and forecasts appear after 14 days of recording. Today is day 9.",
        ).assertIsDisplayed()
        assertTrue(
            "no chart before 14 recorded days",
            composeRule.onAllNodesWithTag("today_chart", useUnmergedTree = true).fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithText("9").assertIsDisplayed()
    }

    @Test
    fun `empty state names the next actions and check tracking raises its callback`() {
        var checkTracking = false
        setContent(
            state = OverviewSampleData.emptyState,
            actions = actions(checkTracking = { checkTracking = true }),
        )

        composeRule.onNodeWithText("Nothing recorded yet").assertIsDisplayed()
        composeRule.onNodeWithText("Add a past stay").assertIsDisplayed()
        composeRule.onNodeWithText("Tracking is on").assertIsDisplayed()
        composeRule.onNodeWithText("Waiting for the first location").assertIsDisplayed()
        composeRule.onNodeWithText("Check tracking").performClick()
        assertTrue(checkTracking)
    }

    @Test
    fun `loading shows static labels as text and grey blocks without placeholder status or number`() {
        setContent(OverviewSampleData.loadingState)

        composeRule.onNodeWithText("Today").assertIsDisplayed()
        composeRule.onNodeWithText("DAYS PER COUNTRY").assertIsDisplayed()
        composeRule.onNodeWithText("CURRENT STAY").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("today_hero").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("today_chart", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Warning").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Normal").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `overstay and limit reached use the glossary wording`() {
        val state = OverviewSampleData.insideState.copy(
            todayLimits = TodayLimitsUi(
                hero = TodayItemUi.Limit(
                    kind = TodayLimitKind.SCHENGEN,
                    level = StatusLevel.DANGER,
                    limitDays = 90,
                    daysUsed = 95,
                    daysLeft = -5,
                ),
                others = listOf(
                    TodayItemUi.Limit(
                        kind = TodayLimitKind.RULE_183,
                        level = StatusLevel.WARNING,
                        limitDays = 183,
                        daysUsed = 183,
                        daysLeft = -1,
                        countryCode = "DE",
                        countryName = "Germany",
                    ),
                ),
            ),
        )
        setContent(state)

        assertHeroLevel("Danger")
        composeRule.onNodeWithText("Overstay · 95 of 90 days used").assertIsDisplayed()
        composeRule.onNodeWithText("Limit reached · 183 days in Germany").assertIsDisplayed()
    }

    private fun assertHeroLevel(level: String) {
        val node = composeRule.onNodeWithTag("today_hero").fetchSemanticsNode()
        val descriptions = node.config[SemanticsProperties.ContentDescription]
        assertEquals(level, descriptions.first())
    }

    private fun setContent(
        state: OverviewUiState,
        actions: OverviewScreenActions = actions(),
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                OverviewScreen(
                    state = state,
                    busy = false,
                    actions = actions,
                    clock = OverviewSampleData.clock,
                )
            }
        }
    }

    private fun actions(checkTracking: () -> Unit = {}) = OverviewScreenActions(
        onSeeAllStaysClick = {},
        on183DayCardClick = {},
        onSchengenCardClick = {},
        onStayClick = {},
        onCountryClick = {},
        onAddVisaClick = {},
        onBackupStatusClick = {},
        onWeakDaysClick = {},
        onVisaExpiryClick = {},
        onPersonalDocumentClick = {},
        onProfileClick = {},
        onSettingsClick = {},
        onCheckTrackingClick = checkTracking,
        onAddStay = { _, _, _, _, _ -> },
    )
}
