package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionEquals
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
import com.fahrnerlabs.nomadtrack.ui.model.VisasUiState
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class VisasScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `normal state shows the loud danger card first then quiet warning and Good rows`() {
        setContent(ScreenshotSampleData.visasState)

        val loud = composeRule.onNodeWithTag("visas_loud_card")
        loud.assertIsDisplayed()
        loud.assertContentDescriptionEquals("Danger")
        composeRule.onNodeWithText("Thailand · No visa needed").assertIsDisplayed()
        composeRule.onNodeWithText("1").assertIsDisplayed()
        composeRule.onNodeWithText("day left on this stay").assertIsDisplayed()
        composeRule.onNodeWithText("Day 29 of 30", substring = true).assertIsDisplayed()

        val rows = composeRule.onAllNodesWithTag("visas_document_row")
        val nodes = rows.fetchSemanticsNodes()
        assertEquals(3, nodes.size)
        val loudTop = loud.fetchSemanticsNode().boundsInRoot.top
        val addTop = composeRule.onNodeWithTag("visas_add_button").fetchSemanticsNode().boundsInRoot.top
        assertTrue("add button ($addTop) must be above the loud card ($loudTop)", addTop < loudTop)
        assertTrue("loud card ($loudTop) must be above the rows (${nodes[0].boundsInRoot.top})", loudTop < nodes[0].boundsInRoot.top)

        rows[0].assertContentDescriptionEquals("Good")
        rows[1].assertContentDescriptionEquals("Warning")
        rows[2].assertContentDescriptionEquals("Good")

        composeRule.onNodeWithText("Japan · Tourist").assertIsDisplayed()
        composeRule.onNodeWithText("76 days left on this stay").assertIsDisplayed()
        composeRule.onNodeWithText("Portugal · Residence permit").assertIsDisplayed()
        composeRule.onNodeWithText("Expires in 70 days").assertIsDisplayed()
        composeRule.onNodeWithText("Germany · Passport").assertIsDisplayed()
        composeRule.onNodeWithText("Valid · 900 days left").assertIsDisplayed()
    }

    @Test
    fun `loud card and document rows meet the 48 dp touch target`() {
        setContent(ScreenshotSampleData.visasState)
        val minPx = with(composeRule.density) { 48.dp.toPx() }

        val loudHeight = composeRule.onNodeWithTag("visas_loud_card").fetchSemanticsNode().boundsInRoot.height
        assertTrue("loud card height $loudHeight must be at least $minPx", loudHeight >= minPx)
        composeRule.onAllNodesWithTag("visas_document_row").fetchSemanticsNodes().forEach { node ->
            assertTrue("row height ${node.boundsInRoot.height} must be at least $minPx", node.boundsInRoot.height >= minPx)
        }
    }

    @Test
    fun `clicking a visa or a personal document raises the matching callback`() {
        var visaClick: Long? = null
        var documentClick: Long? = null
        setContent(
            state = ScreenshotSampleData.visasState,
            onVisaClick = { visaClick = it },
            onPersonalDocumentClick = { documentClick = it },
        )

        composeRule.onNodeWithTag("visas_loud_card").performClick()
        assertEquals(1L, visaClick)

        composeRule.onAllNodesWithTag("visas_document_row")[1].performClick()
        assertEquals(3L, documentClick)

        composeRule.onAllNodesWithTag("visas_document_row")[0].performClick()
        assertEquals(2L, visaClick)
    }

    @Test
    fun `all clear has no loud card and every document row reads Good`() {
        setContent(ScreenshotSampleData.visasClearState)

        assertTrue(composeRule.onAllNodesWithTag("visas_loud_card").fetchSemanticsNodes().isEmpty())
        val rows = composeRule.onAllNodesWithTag("visas_document_row")
        val nodes = rows.fetchSemanticsNodes()
        assertEquals(3, nodes.size)
        nodes.forEach { node ->
            assertEquals("Good", node.config[SemanticsProperties.ContentDescription].first())
        }
        composeRule.onNodeWithText("Valid · 700 days left").assertIsDisplayed()
    }

    @Test
    fun `past group is collapsed by default and expands to quiet history cards`() {
        var pastClick: Long? = null
        setContent(
            state = ScreenshotSampleData.visasPastState,
            onVisaClick = { pastClick = it },
        )

        composeRule.onNodeWithText("Past · 2").assertIsDisplayed()
        composeRule.onNodeWithText("Expired, replaced or in countries you have not visited").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("visas_past_card").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithTag("visas_past_toggle").performClick()
        val cards = composeRule.onAllNodesWithTag("visas_past_card")
        assertEquals(2, cards.fetchSemanticsNodes().size)
        composeRule.onNodeWithText("Replaced by a newer visa").assertIsDisplayed()
        composeRule.onNodeWithText("You are not in Thailand and have no trip planned there").assertIsDisplayed()

        cards[0].performClick()
        assertEquals(5L, pastClick)
        composeRule.onNodeWithText("Vietnam · Tourist").assertIsDisplayed()
    }

    @Test
    fun `expired attention stays the loud card and is not in the past group`() {
        setContent(ScreenshotSampleData.visasExpiredAttentionState)

        val loud = composeRule.onNodeWithTag("visas_loud_card")
        loud.assertIsDisplayed()
        loud.assertContentDescriptionEquals("Danger")
        composeRule.onNodeWithText("Thailand · Tourist").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("Expired", substring = true).fetchSemanticsNodes().isNotEmpty(),
        )
        composeRule.onNodeWithText("Past · 1").assertIsDisplayed()
        composeRule.onNodeWithTag("visas_past_toggle").performClick()
        assertEquals(1, composeRule.onAllNodesWithTag("visas_past_card").fetchSemanticsNodes().size)
    }

    @Test
    fun `only past shows the calm message and the past group`() {
        setContent(ScreenshotSampleData.visasOnlyPastState)

        composeRule.onNodeWithText("No active visas").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Your documents are all in the past. Add a new one to see its days.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Past · 2").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("visas_loud_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("visas_document_row").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `schengen row leads the list and reads its limit usage`() {
        setContent(ScreenshotSampleData.visasState)

        val row = composeRule.onNodeWithTag("visas_schengen_row")
        row.assertIsDisplayed()
        row.assertContentDescriptionEquals("Normal")
        composeRule.onNodeWithText("Schengen 90/180").assertIsDisplayed()
        composeRule.onNodeWithText("Days in the last 180").assertIsDisplayed()
        composeRule.onNodeWithText("41 of 90 days · 49 left").assertIsDisplayed()
        val schTop = row.fetchSemanticsNode().boundsInRoot.top
        val firstDocTop = composeRule.onAllNodesWithTag("visas_document_row")[0]
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue("Schengen row ($schTop) must be above the stay permission rows ($firstDocTop)", schTop < firstDocTop)
    }

    @Test
    fun `schengen row is hidden for an exempt citizen and carries the unknown note otherwise`() {
        setContent(ScreenshotSampleData.visasSchengenCitizenState)
        assertTrue(composeRule.onAllNodesWithTag("visas_schengen_row").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Schengen 90/180").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `unknown citizenship keeps the schengen row and asks for a passport or ID card`() {
        setContent(ScreenshotSampleData.visasSchengenUnknownState)

        composeRule.onNodeWithTag("visas_schengen_row").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Citizenship unknown. Add your passport or ID card in Profile to hide this if it does not apply to you.",
        ).assertIsDisplayed()
    }

    @Test
    fun `loading keeps static text, marks the area busy and shows no status or loud element`() {
        setContent(ScreenshotSampleData.visasLoadingState)

        composeRule.onNodeWithText("Visas").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("visas_loud_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("visas_document_row").fetchSemanticsNodes().isEmpty())
        listOf("Good", "Warning", "Danger", "Normal").forEach { label ->
            assertTrue(
                "loading must not show \"$label\"",
                composeRule.onAllNodesWithText(label).fetchSemanticsNodes().isEmpty(),
            )
        }
    }

    @Test
    fun `empty state names the next action and triggers it`() {
        var added = false
        setContent(ScreenshotSampleData.visasEmptyState, onAddVisaClick = { added = true })

        composeRule.onNodeWithText("No visas or permits yet").assertIsDisplayed()
        composeRule.onNodeWithText("Add visa", substring = false).assertIsDisplayed()
        composeRule.onAllNodesWithText("Add visa")[0].performClick()
        assertTrue(added)
    }

    private fun setContent(
        state: VisasUiState,
        onVisaClick: (Long) -> Unit = {},
        onPersonalDocumentClick: (Long) -> Unit = {},
        onAddVisaClick: () -> Unit = {},
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                VisasScreen(
                    state = state,
                    actions = VisasScreenActions(
                        onVisaClick = onVisaClick,
                        onPersonalDocumentClick = onPersonalDocumentClick,
                        onAddVisaClick = onAddVisaClick,
                        onProfileClick = {},
                        onSettingsClick = {},
                    ),
                )
            }
        }
    }
}
