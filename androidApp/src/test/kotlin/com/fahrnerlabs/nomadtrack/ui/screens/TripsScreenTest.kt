package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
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
import com.fahrnerlabs.nomadtrack.planner.PlannerScreen
import com.fahrnerlabs.nomadtrack.planner.PlannerScreenActions
import com.fahrnerlabs.nomadtrack.ui.model.PlannerSampleData
import com.fahrnerlabs.nomadtrack.ui.model.PlannerUiState
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class TripsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `default state puts Add trip above the loud card and opens the trip`() {
        var openedTrip: Long? = null
        setContent(
            PlannerSampleData.defaultState,
            actions(onTripClick = { openedTrip = it }),
        )

        val loud = composeRule.onNodeWithTag("trips_loud")
        loud.assertIsDisplayed()
        loud.assertContentDescriptionEquals("Warning")
        composeRule.onNodeWithText("Schengen 90/180 · after planned trips").assertIsDisplayed()
        composeRule.onNodeWithText("6").assertIsDisplayed()
        composeRule.onNodeWithText("days left after Spain").assertIsDisplayed()
        composeRule.onNodeWithText("Spain, 3 Mar – 14 Apr 2027, brings the count to 84 of 90.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Open trip").assertIsDisplayed()
        composeRule.onNodeWithTag("trips_loud_action")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(2L, openedTrip)

        val loudTop = loud.fetchSemanticsNode().boundsInRoot.top
        val addTop = composeRule.onNodeWithTag("trips_plan_button").fetchSemanticsNode().boundsInRoot.top
        val rowTop = composeRule.onNodeWithTag("trip_row_2").fetchSemanticsNode().boundsInRoot.top
        assertTrue("add button ($addTop) must be above the loud card ($loudTop)", addTop < loudTop)
        assertTrue("loud card ($loudTop) must be above the trip rows ($rowTop)", loudTop < rowTop)
        composeRule.onNodeWithText("Add trip").assertIsDisplayed()
        composeRule.onNodeWithText("PLANNED").assertIsDisplayed()
        assertEquals(2, composeRule.onAllNodesWithText("Planned").fetchSemanticsNodes().size)
        composeRule.onNodeWithText("Visa valid for the whole trip").assertIsDisplayed()
        composeRule.onNodeWithText("Schengen after this trip: 84 of 90 · 6 left").assertIsDisplayed()
        composeRule.onNodeWithText("20 Jan – 10 Feb 2027 · 22 days").assertIsDisplayed()
        composeRule.onNodeWithText("3 Mar – 14 Apr 2027 · 43 days").assertIsDisplayed()
        composeRule.onNodeWithText("Planned trips are projections. They never count in your recorded days.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("trip_row_1").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1L, openedTrip)
    }

    @Test
    fun `over state names the breach day and tints the row`() {
        setContent(PlannerSampleData.overState)

        composeRule.onNodeWithTag("trips_loud").assertContentDescriptionEquals("Danger")
        composeRule.onNodeWithText("10").assertIsDisplayed()
        composeRule.onNodeWithText("days over").assertIsDisplayed()
        composeRule.onNodeWithText("Spain, 3 Mar – 30 Apr 2027, passes 90 days on 20 Apr 2027.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Schengen after this trip: 100 of 90 · 10 over").assertIsDisplayed()
    }

    @Test
    fun `overlap state marks both trips and explains who gets the shared days`() {
        setContent(PlannerSampleData.overlapState)

        assertTrue(composeRule.onAllNodesWithTag("trips_loud").fetchSemanticsNodes().isEmpty())
        assertEquals(2, composeRule.onAllNodesWithText("Overlap").fetchSemanticsNodes().size)
        composeRule.onNodeWithText(
            "Overlaps Spain, 5 Feb – 12 Feb 2027, on 6 days (5 Feb – 10 Feb 2027). " +
                "Those days count for Spain; Japan counts 16.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText(
            "Overlaps Japan, 20 Jan – 10 Feb 2027, on 6 days (5 Feb – 10 Feb 2027). " +
                "Counted once, for Spain.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText(
            "Planned trips are projections. They never count in your recorded days. " +
                "A day that lies in two trips counts once, for the trip that starts later.",
        ).assertIsDisplayed()
    }

    @Test
    fun `no-data state says only this trip counts`() {
        setContent(PlannerSampleData.noDataState)

        composeRule.onNodeWithText(
            "Schengen after this trip: 8 of 90 · only this trip counts, no recorded days yet",
        ).assertIsDisplayed()
    }

    @Test
    fun `calm state has no loud element and keeps the projections quiet`() {
        setContent(PlannerSampleData.calmState)

        assertTrue(composeRule.onAllNodesWithTag("trips_loud").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Visa valid for the whole trip").assertIsDisplayed()
        composeRule.onNodeWithText("Schengen after this trip: 49 of 90 · 41 left").assertIsDisplayed()
        composeRule.onNodeWithText("20 Jan – 10 Feb 2027 · 22 days").assertIsDisplayed()
        composeRule.onNodeWithText("3 Mar – 10 Mar 2027 · 8 days").assertIsDisplayed()
        composeRule.onNodeWithTag("trips_plan_button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Planned trips are projections. They never count in your recorded days.")
            .assertIsDisplayed()
    }

    @Test
    fun `visa danger loud card still opens the visa`() {
        var openedVisa: Long? = null
        setContent(
            PlannerSampleData.dangerState,
            actions(onVisaClick = { openedVisa = it }),
        )

        composeRule.onNodeWithTag("trips_loud").assertContentDescriptionEquals("Danger")
        composeRule.onNodeWithText("Japan visa · before your trip").assertIsDisplayed()
        composeRule.onNodeWithText("16").assertIsDisplayed()
        composeRule.onNodeWithText("days too late").assertIsDisplayed()
        composeRule.onNodeWithText("Your visa expires 4 Jan, your trip starts 20 Jan.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("trips_loud_action").performClick()
        assertEquals(10L, openedVisa)
        composeRule.onNodeWithText("Open visa").assertIsDisplayed()
    }

    @Test
    fun `empty state names Plan a trip and raises the add callback`() {
        var addTrip = false
        setContent(
            PlannerSampleData.emptyState,
            actions(onAddTrip = { addTrip = true }),
        )

        composeRule.onNodeWithText("No planned trips").assertIsDisplayed()
        composeRule.onNodeWithText("Plan a trip to see what it does to your limits before you save it.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("trips_plan_button")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(addTrip)
    }

    @Test
    fun `loading shows no loud element and no guessed status`() {
        setContent(PlannerSampleData.loadingState)

        composeRule.onNodeWithText("Trips").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("trips_loud").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Warning").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Danger").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Add trip").fetchSemanticsNodes().isEmpty())
    }

    private fun setContent(
        state: PlannerUiState,
        actions: PlannerScreenActions = actions(),
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                PlannerScreen(state = state, actions = actions)
            }
        }
    }

    private fun actions(
        onAddTrip: () -> Unit = {},
        onTripClick: (Long) -> Unit = {},
        onVisaClick: (Long) -> Unit = {},
    ) = PlannerScreenActions(
        onAddTrip = onAddTrip,
        onTripClick = onTripClick,
        onVisaClick = onVisaClick,
        onProfileClick = {},
        onSettingsClick = {},
    )
}
