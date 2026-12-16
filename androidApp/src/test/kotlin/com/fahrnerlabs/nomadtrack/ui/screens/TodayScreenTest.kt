package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.debug.scenario.scenarioOverviewState
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayLimitKind
import com.fahrnerlabs.nomadtrack.ui.model.BackupSeverity
import com.fahrnerlabs.nomadtrack.ui.model.BackupStatusUi
import com.fahrnerlabs.nomadtrack.ui.model.DebugScenario
import com.fahrnerlabs.nomadtrack.ui.model.GapUi
import com.fahrnerlabs.nomadtrack.ui.model.OverviewSampleData
import com.fahrnerlabs.nomadtrack.ui.model.OverviewUiState
import com.fahrnerlabs.nomadtrack.ui.model.PendingStayUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayForecastUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayItemUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayLimitsUi
import com.fahrnerlabs.nomadtrack.ui.model.VisaPromptUi
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.datetime.LocalDate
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
        composeRule.onNodeWithText("Schengen 90/180").assertIsDisplayed()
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
        composeRule.onNodeWithText("Thailand · Stay permission").assertIsDisplayed()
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
    fun `forecast estimate shows the note and the chart announces the estimate date`() {
        setContent(OverviewSampleData.insideState)

        assertHeroLevel("Warning")
        composeRule.onNodeWithText(
            "Estimate · if you keep staying, the limit is reached about 23 Jun. " +
                "Old days leave the window on the way, so that is later than a straight line from today (07 Jun).",
        ).assertIsDisplayed()
        val chart = composeRule.onAllNodesWithTag("today_chart", useUnmergedTree = true)
            .fetchSemanticsNodes()
            .single()
        val description = chart.config[SemanticsProperties.ContentDescription].joinToString(" ")
        assertTrue(description.contains("Estimate · if you keep staying"))
        assertTrue(description.contains("23 Jun"))
    }

    @Test
    fun `forecast keeps a calm card Normal and uses the straight-line wording`() {
        setContent(OverviewSampleData.forecastSimpleState)

        assertHeroLevel("Normal")
        composeRule.onNodeWithText(
            "Estimate · if you keep staying, the limit is reached about 05 Jul.",
        ).assertIsDisplayed()
    }

    @Test
    fun `no forecast within the horizon shows the not-near sentence`() {
        setContent(OverviewSampleData.clearState)

        assertHeroLevel("Normal")
        composeRule.onNodeWithText(
            "No limit is near. A forecast appears when one gets close.",
        ).assertIsDisplayed()
    }

    @Test
    fun `limit already reached shows the no-forecast sentence and keeps the Danger level`() {
        setContent(OverviewSampleData.forecastLimitReachedState)

        assertHeroLevel("Danger")
        composeRule.onNodeWithText("No forecast. All 90 days are used.").assertIsDisplayed()
        composeRule.onNodeWithText("90 of 90 days used in the last 180").assertIsDisplayed()
    }

    @Test
    fun `outside the area seeded scenario shows the outside no-forecast sentence`() {
        setContent(scenarioOverviewState(DebugScenario.FORECAST_OUTSIDE_AREA))

        composeRule.onNodeWithText(
            "No forecast. You are outside the Schengen area now; a forecast needs a current stay. " +
                "Planned trips are projected on Trips.",
        ).assertIsDisplayed()
    }

    @Test
    fun `no current stay seeded scenario shows the no-current-stay no-forecast sentence`() {
        setContent(scenarioOverviewState(DebugScenario.FORECAST_NO_CURRENT_STAY))

        composeRule.onNodeWithText(
            "No forecast. No current stay is recorded; a forecast needs one.",
        ).assertIsDisplayed()
    }

    @Test
    fun `outside visa on arrival seeded scenario shows the outside sentence on the Schengen row`() {
        setContent(scenarioOverviewState(DebugScenario.OUTSIDE_VISA_ON_ARRIVAL))

        assertHeroLevel("Warning")
        composeRule.onNodeWithText(
            "No forecast. You are outside the Schengen area now; a forecast needs a current stay. " +
                "Planned trips are projected on Trips.",
        ).assertIsDisplayed()
    }

    @Test
    fun `compact Schengen row shows the estimate copy when Schengen is not the hero`() {
        val hero183 = TodayItemUi.Limit(
            kind = TodayLimitKind.RULE_183,
            level = StatusLevel.WARNING,
            limitDays = 183,
            daysUsed = 150,
            daysLeft = 32,
            countryCode = "DE",
            countryName = "Germany",
        )
        val schengen = TodayItemUi.Limit(
            kind = TodayLimitKind.SCHENGEN,
            level = StatusLevel.NORMAL,
            limitDays = 90,
            daysUsed = 50,
            daysLeft = 40,
            forecast = TodayForecastUi.Estimate(
                limitDate = LocalDate(2024, 7, 5),
                straightLineDate = LocalDate(2024, 7, 5),
                today = LocalDate(2024, 5, 26),
            ),
        )
        setContent(
            OverviewSampleData.clearState.copy(
                todayLimits = TodayLimitsUi(hero = hero183, others = listOf(schengen)),
            ),
        )

        assertHeroLevel("Warning")
        composeRule.onNodeWithText("40 days left · limit about 05 Jul (estimate)").assertIsDisplayed()
    }

    @Test
    fun `gap rows recent stays documents visa prompt backup and weak days all render`() {
        val nowMs = OverviewSampleData.now.toEpochMilliseconds()
        val state = OverviewSampleData.insideState.copy(
            gaps = listOf(GapUi(nowMs - 3 * 86_400_000L, nowMs - 2 * 86_400_000L, 2)),
            visaPrompt = VisaPromptUi("JP", "Japan"),
            pendingStay = PendingStayUi("TH", "Thailand", 2, 3, 45 * 60_000L, 60 * 60_000L),
            backupStatus = BackupStatusUi(ageDays = 12, severity = BackupSeverity.STALE),
            weakDaysCount = 3,
        )
        setContent(state)

        listOf(
            "Recent stays",
            "Documents",
            "No visa on file for Japan",
            "Detected in Thailand",
            "Last backup 12 days ago",
            "3 weak days in the last 90 days",
            "Unfilled days",
            "2 unfilled days",
        ).forEach { label ->
            composeRule.onNodeWithTag("today_list").performScrollToNode(hasText(label, ignoreCase = true))
            composeRule.onNodeWithText(label, ignoreCase = true).assertIsDisplayed()
        }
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
    fun `loading shows the kit skeleton without placeholder status or number`() {
        setContent(OverviewSampleData.loadingState)

        composeRule.onNodeWithText("Today").assertIsDisplayed()
        composeRule.onNodeWithTag("today_loading").assertIsDisplayed()
            .assertContentDescriptionEquals("Loading")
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

    @Test
    fun `tracking off with recorded data explains it and offers the setup path`() {
        var setup = false
        setContent(
            OverviewSampleData.insideState.copy(isTrackingEnabled = false),
            actions(onSetupTracking = { setup = true }),
        )

        composeRule.onNodeWithTag("today_tracking_off").assertIsDisplayed()
        composeRule.onNodeWithText("Tracking is off").assertIsDisplayed()
        composeRule.onNodeWithText(
            "NomadTrack records nothing new until you set up tracking on this phone.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("today_tracking_off").performClick()
        assertTrue(setup)
    }

    private fun actions(
        checkTracking: () -> Unit = {},
        onSetupTracking: () -> Unit = {},
    ) = OverviewScreenActions(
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
        onSetupTrackingClick = onSetupTracking,
    )
}
