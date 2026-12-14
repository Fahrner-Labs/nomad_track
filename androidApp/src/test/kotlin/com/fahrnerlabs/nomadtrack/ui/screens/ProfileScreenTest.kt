package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.screenshot.ScreenshotSampleData
import com.fahrnerlabs.nomadtrack.ui.model.ProfileUiState
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class ProfileScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `normal state shows the profile card, record groups, existing controls and documents`() {
        setContent(ScreenshotSampleData.profileState)

        composeRule.onNodeWithText("Profile").assertIsDisplayed()
        assertTextDisplayed("Citizenship")
        assertTextDisplayed("Germany")
        assertTextDisplayed("Derived from your valid passports and ID cards below.")
        assertTextDisplayed("Schengen 90/180 does not apply — EU/EEA/CH freedom of movement.")

        assertTextDisplayed("Your record")
        assertTextDisplayed("Statistics")
        assertTextDisplayed("Days per country and month")
        assertEquals(
            2,
            composeRule.onAllNodesWithText("Personal documents").fetchSemanticsNodes().size,
        )
        assertTextDisplayed("3 documents")
        assertTextDisplayed("Border crossings")
        assertTextDisplayed("11 this year")

        assertTextDisplayed("Residence and tax")
        assertTextDisplayed("Home country")
        assertTextDisplayed("DE · Germany")
        assertTextDisplayed("Tax year start")
        assertTextDisplayed("January · calendar year")

        assertTextDisplayed("Passport · Germany")
        assertTextDisplayed("Residence permit · Japan")
        assertTextDisplayed("Driver’s licence · Germany")
        assertTextDisplayed("900d left")
        assertTextDisplayed("45d left")
        assertEquals(2, composeRule.onAllNodesWithText("Expired").fetchSemanticsNodes().size)

        assertTextDisplayed("App")
        assertTextDisplayed("Settings")
        assertTextDisplayed("Tracking, rules, data and privacy")

        val rows = composeRule.onAllNodesWithTag("profile_document_row")
        val nodes = rows.fetchSemanticsNodes()
        assertEquals(3, nodes.size)
        rows[0].assertContentDescriptionEquals("Normal")
        rows[1].assertContentDescriptionEquals("Danger")
        rows[2].assertContentDescriptionEquals("Danger")
    }

    @Test
    fun `row actions raise their callbacks`() {
        var stats = false
        var settings = false
        var added = false
        var documentClick: Long? = null
        setContent(
            state = ScreenshotSampleData.profileState,
            actions = actions(
                onStatsClick = { stats = true },
                onSettingsClick = { settings = true },
                onAddDocumentClick = { added = true },
                onDocumentClick = { documentClick = it },
            ),
        )

        composeRule.onNodeWithTag("profile_statistics_row").performScrollTo().performClick()
        assertTrue(stats)
        composeRule.onNodeWithTag("profile_settings_row").performScrollTo().performClick()
        assertTrue(settings)
        composeRule.onNodeWithTag("profile_add_document_row").performScrollTo().performClick()
        assertTrue(added)

        val rows = composeRule.onAllNodesWithTag("profile_document_row")
        rows[1].performScrollTo().performClick()
        assertEquals(2L, documentClick)
        rows[2].performScrollTo().performClick()
        assertEquals(3L, documentClick)
    }

    @Test
    fun `existing home country and tax year pickers still open`() {
        setContent(ScreenshotSampleData.profileState)

        composeRule.onNodeWithTag("profile_home_country_row").performScrollTo().performClick()
        composeRule.onNodeWithText("None — use current country").assertIsDisplayed()
        composeRule.onNodeWithText("None — use current country").performClick()
    }

    @Test
    fun `all tappable rows and controls meet the 48 dp touch target`() {
        setContent(ScreenshotSampleData.profileState)
        val minPx = with(composeRule.density) { 48.dp.toPx() }

        listOf(
            "profile_statistics_row",
            "profile_documents_row",
            "profile_home_country_row",
            "profile_tax_year_row",
            "profile_add_document_row",
            "profile_settings_row",
        ).forEach { tag ->
            val height = composeRule.onNodeWithTag(tag)
                .performScrollTo()
                .fetchSemanticsNode().boundsInRoot.height
            assertTrue("$tag height $height must be at least $minPx", height >= minPx)
        }
        repeat(composeRule.onAllNodesWithTag("profile_document_row").fetchSemanticsNodes().size) { index ->
            val node = composeRule.onAllNodesWithTag("profile_document_row")[index]
                .performScrollTo()
                .fetchSemanticsNode()
            assertTrue("document row height ${node.boundsInRoot.height} must be at least $minPx", node.boundsInRoot.height >= minPx)
        }
    }

    @Test
    fun `talkback order reads profile card, record, residence, documents, then app`() {
        setContent(ScreenshotSampleData.profileState)

        val orderedTags = listOf(
            "profile_card",
            "profile_statistics_row",
            "profile_documents_row",
            "profile_crossings_row",
            "profile_home_country_row",
            "profile_tax_year_row",
            "profile_add_document_row",
            "profile_document_row",
            "profile_settings_row",
        )
        val tops = orderedTags.map { tag ->
            composeRule.onAllNodesWithTag(tag)[0].fetchSemanticsNode().positionInRoot.y
        }
        for (index in 1 until tops.size) {
            assertTrue(
                "${orderedTags[index - 1]} (${tops[index - 1]}) must be above ${orderedTags[index]} (${tops[index]})",
                tops[index - 1] < tops[index],
            )
        }
    }

    @Test
    fun `loading marks the area busy, keeps static labels and shows no guessed figures`() {
        setContent(ScreenshotSampleData.profileLoadingState)

        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
        composeRule.onNodeWithText("Statistics", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Personal documents", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Border crossings", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("profile_document_row").fetchSemanticsNodes().isEmpty())
        listOf("11 this year", "3 documents", "900d left", "Expired").forEach { text ->
            assertTrue(
                "loading must not show \"$text\"",
                composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty(),
            )
        }
    }

    @Test
    fun `empty state names the next action and triggers add document`() {
        var added = false
        setContent(
            state = ScreenshotSampleData.profileEmptyState,
            homeCountryCode = null,
            actions = actions(onAddDocumentClick = { added = true }),
        )

        assertTextDisplayed("Not derived yet — add a passport or ID card")
        assertTextDisplayed("0 documents")
        assertTextDisplayed("No crossings this year")
        assertTextDisplayed("No documents yet")
        assertTextDisplayed("Not set — 183-day card follows current country")
        composeRule.onNodeWithTag("profile_empty_add_document").performScrollTo().performClick()
        assertTrue(added)
        assertTrue(composeRule.onAllNodesWithTag("profile_document_row").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `empty add button meets the 48 dp touch target`() {
        setContent(ScreenshotSampleData.profileEmptyState, homeCountryCode = null)
        val minPx = with(composeRule.density) { 48.dp.toPx() }
        val height = composeRule.onNodeWithTag("profile_empty_add_document")
            .fetchSemanticsNode().boundsInRoot.height
        assertTrue("empty add button height $height must be at least $minPx", height >= minPx)
    }

    private fun assertTextDisplayed(text: String) {
        composeRule.onNodeWithText(text).performScrollTo().assertIsDisplayed()
    }

    private fun setContent(
        state: ProfileUiState,
        homeCountryCode: String? = "DE",
        taxYearStartMonth: Int = 1,
        actions: ProfileScreenActions = actions(),
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                ProfileScreen(
                    state = state,
                    homeCountryCode = homeCountryCode,
                    taxYearStartMonth = taxYearStartMonth,
                    actions = actions,
                )
            }
        }
    }

    private fun actions(
        onStatsClick: () -> Unit = {},
        onSettingsClick: () -> Unit = {},
        onAddDocumentClick: () -> Unit = {},
        onDocumentClick: (Long) -> Unit = {},
    ) = ProfileScreenActions(
        onHomeCountryChange = {},
        onTaxYearStartMonthChange = {},
        onDocumentClick = onDocumentClick,
        onAddDocumentClick = onAddDocumentClick,
        onStatsClick = onStatsClick,
        onSettingsClick = onSettingsClick,
        onBack = {},
    )
}
