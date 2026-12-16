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
    fun `danger state puts the visa loud card first and opens the visa`() {
        var openedVisa: Long? = null
        var openedTrip: Long? = null
        setContent(
            PlannerSampleData.dangerState,
            actions(
                onVisaClick = { openedVisa = it },
                onTripClick = { openedTrip = it },
            ),
        )

        val loud = composeRule.onNodeWithTag("trips_loud")
        loud.assertIsDisplayed()
        loud.assertContentDescriptionEquals("Danger")
        composeRule.onNodeWithText("JAPAN VISA · BEFORE YOUR TRIP").assertIsDisplayed()
        composeRule.onNodeWithText("16").assertIsDisplayed()
        composeRule.onNodeWithText("days too late").assertIsDisplayed()
        composeRule.onNodeWithText("Your visa expires 4 Jan, your trip starts 20 Jan.").assertIsDisplayed()
        composeRule.onNodeWithTag("trips_loud_action")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(10L, openedVisa)
        composeRule.onNodeWithText("Open visa").assertIsDisplayed()

        val loudTop = loud.fetchSemanticsNode().boundsInRoot.top
        val addTop = composeRule.onNodeWithTag("trips_plan_button").fetchSemanticsNode().boundsInRoot.top
        val rowTop = composeRule.onNodeWithTag("trip_row_1").fetchSemanticsNode().boundsInRoot.top
        assertTrue("add button ($addTop) must be above the loud card ($loudTop)", addTop < loudTop)
        assertTrue("loud card ($loudTop) must be above the trip rows ($rowTop)", loudTop < rowTop)
        assertEquals(2, composeRule.onAllNodesWithText("PLANNED").fetchSemanticsNodes().size)
        composeRule.onNodeWithText("Visa expires before this trip").assertIsDisplayed()
        composeRule.onNodeWithText("Schengen after this trip: 85 of 90 · 5 left").assertIsDisplayed()
        composeRule.onNodeWithText("Planned trips are projections. They never count in your recorded days.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("trip_row_1").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1L, openedTrip)
    }

    @Test
    fun `warning state shows the Schengen loud card and opens its trip`() {
        var openedTrip: Long? = null
        setContent(
            PlannerSampleData.warningState,
            actions(onTripClick = { openedTrip = it }),
        )

        composeRule.onNodeWithTag("trips_loud").assertContentDescriptionEquals("Warning")
        composeRule.onNodeWithText("SCHENGEN 90/180 · AFTER PLANNED TRIPS").assertIsDisplayed()
        composeRule.onNodeWithText("5").assertIsDisplayed()
        composeRule.onNodeWithText("days left after Spain").assertIsDisplayed()
        composeRule.onNodeWithText("Spain, 3 – 10 Mar 2027, brings the count to 85 of 90.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Open trip").performClick()
        assertEquals(2L, openedTrip)
        composeRule.onNodeWithText("Visa valid until 4 Jul 2027").assertIsDisplayed()
        composeRule.onNodeWithText("Schengen after this trip: 85 of 90 · 5 left").assertIsDisplayed()
        composeRule.onNodeWithText("2 planned · projections only").assertIsDisplayed()
    }

    @Test
    fun `calm state has no loud element and keeps the projections quiet`() {
        setContent(PlannerSampleData.calmState)

        assertTrue(composeRule.onAllNodesWithTag("trips_loud").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Visa valid until 4 Jul 2027").assertIsDisplayed()
        composeRule.onNodeWithText("Schengen after this trip: 41 of 90").assertIsDisplayed()
        composeRule.onNodeWithText("20 Jan – 10 Feb 2027 · 22 days").assertIsDisplayed()
        composeRule.onNodeWithText("3 – 10 Mar 2027 · 8 days").assertIsDisplayed()
        composeRule.onNodeWithTag("trips_plan_button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Planned trips are projections. They never count in your recorded days.")
            .assertIsDisplayed()
    }

    @Test
    fun `Schengen breach uses the planned-trip Breach wording`() {
        setContent(PlannerSampleData.breachState)

        composeRule.onNodeWithTag("trips_loud").assertContentDescriptionEquals("Danger")
        composeRule.onNodeWithText("3").assertIsDisplayed()
        composeRule.onNodeWithText("days over").assertIsDisplayed()
        composeRule.onNodeWithText("Spain, 3 – 10 Mar 2027, brings the count to 93 of 90.")
            .assertIsDisplayed()
        assertEquals(
            2,
            composeRule.onAllNodesWithText("Breach · 3 days over (projection)")
                .fetchSemanticsNodes().size,
        )
    }

    @Test
    fun `empty state names Plan a trip and raises the add callback`() {
        var addTrip = false
        setContent(
            PlannerSampleData.emptyState,
            actions(onAddTrip = { addTrip = true }),
        )

        composeRule.onNodeWithText("No planned trips").assertIsDisplayed()
        composeRule.onNodeWithText("Planned trips are projections. They never count in your recorded days.")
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
        assertTrue(composeRule.onAllNodesWithText("Plan a trip").fetchSemanticsNodes().isEmpty())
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
        onWhatIfClick = {},
        onVisaClick = onVisaClick,
        onProfileClick = {},
        onSettingsClick = {},
    )
}
