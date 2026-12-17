package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.planner.PlannerScreen
import com.fahrnerlabs.nomadtrack.planner.PlannerScreenActions
import com.fahrnerlabs.nomadtrack.screenshot.ScreenshotSampleData
import com.fahrnerlabs.nomadtrack.ui.model.PlannerSampleData
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class ListScreensNoFabTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `every list screen has no floating action button in its source`() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "androidApp/src/main/kotlin") }
            .first { it.isDirectory }
        val listScreens = listOf(
            "com/fahrnerlabs/nomadtrack/ui/screens/VisasScreen.kt",
            "com/fahrnerlabs/nomadtrack/ui/screens/StaysScreen.kt",
            "com/fahrnerlabs/nomadtrack/planner/PlannerScreen.kt",
            "com/fahrnerlabs/nomadtrack/planner/TripsComponents.kt",
        )
        val fab = Regex("""FloatingActionButton|ExtendedFloatingActionButton""")
        val offenders = listScreens.flatMap { relative ->
            val file = File(root, relative)
            file.readLines().mapIndexedNotNull { index, line ->
                if (fab.containsMatchIn(line)) "$relative:${index + 1}: ${line.trim()}" else null
            }
        }
        assertTrue("Floating action buttons found:\n${offenders.joinToString("\n")}", offenders.isEmpty())
    }

    @Test
    fun `visas add action is an inline button above the list`() {
        var added = false
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                VisasScreen(
                    state = ScreenshotSampleData.visasState,
                    actions = VisasScreenActions(
                        onVisaClick = {},
                        onPersonalDocumentClick = {},
                        onAddVisaClick = { added = true },
                        onProfileClick = {},
                        onSettingsClick = {},
                    ),
                )
            }
        }

        val button = composeRule.onNodeWithTag("visas_add_button")
        button.assertIsDisplayed().assertHeightIsAtLeast(48.dp).performClick()
        assertTrue(added)
        val buttonTop = button.fetchSemanticsNode().boundsInRoot.top
        val loudTop = composeRule.onNodeWithTag("visas_loud_card").fetchSemanticsNode().boundsInRoot.top
        assertTrue("add button ($buttonTop) must sit above the loud card ($loudTop)", buttonTop < loudTop)
    }

    @Test
    fun `trips add action is an inline button above the list`() {
        var added = false
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                PlannerScreen(
                    state = PlannerSampleData.calmState,
                    actions = PlannerScreenActions(
                        onAddTrip = { added = true },
                        onTripClick = {},
                        onWhatIfClick = {},
                        onVisaClick = {},
                        onProfileClick = {},
                        onSettingsClick = {},
                    ),
                )
            }
        }

        val button = composeRule.onNodeWithTag("trips_plan_button")
        button.assertIsDisplayed().assertHeightIsAtLeast(48.dp).performClick()
        assertTrue(added)
        val buttonTop = button.fetchSemanticsNode().boundsInRoot.top
        val rowTop = composeRule.onNodeWithTag("trip_row_1").fetchSemanticsNode().boundsInRoot.top
        assertTrue("add button ($buttonTop) must sit above the trip rows ($rowTop)", buttonTop < rowTop)
    }

    @Test
    fun `stays header has the add action and no floating button`() {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                StaysScreen(
                    state = ScreenshotSampleData.staysState,
                    busy = false,
                    onBack = {},
                    onStayClick = {},
                    onAddStay = { _, _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("Add stay")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithText("Save stay").assertIsDisplayed()
    }
}
