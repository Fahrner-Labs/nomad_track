package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.ui.model.RecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.StayWeakDaysUi
import com.fahrnerlabs.nomadtrack.ui.model.StaysUiState
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class StaysScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val now = 1_797_840_000_000L
    private val day = 86_400_000L

    private val stays = listOf(
        RecentStayUi(3, "PT", "Portugal", now - 11 * day, null, 12, StayConfidence.HIGH),
        RecentStayUi(2, "ES", "Spain", now - 30 * day, now - 11 * day, 20, StayConfidence.MEDIUM),
        RecentStayUi(1, "TH", "Thailand", now - 60 * day, now - 30 * day, 31, StayConfidence.LOW),
    )

    private val state = StaysUiState(
        stays = stays,
        weakDaysByStay = mapOf(
            2L to StayWeakDaysUi(3, LocalDate(2026, 11, 12), LocalDate(2026, 11, 14)),
            1L to StayWeakDaysUi(5, LocalDate(2026, 10, 2), LocalDate(2026, 10, 6)),
        ),
    )

    @Test
    fun `header has a back arrow and the labelled quiet Add stay action opens the sheet`() {
        var back = false
        setContent(state = state, onBack = { back = true })

        composeRule.onNodeWithText("Stays").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").assertIsDisplayed().performClick()
        assertTrue(back)
        composeRule.onNodeWithText("Add stay").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Save stay").assertIsDisplayed()
    }

    @Test
    fun `default shows counts in the filter and every stay with its confidence`() {
        setContent(state = state)

        composeRule.onNodeWithText("All (3)").assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithText("Needs attention (2)").assertIsDisplayed()
        composeRule.onNodeWithText("Portugal").assertIsDisplayed()
        composeRule.onNodeWithText("Spain").assertIsDisplayed()
        composeRule.onNodeWithText("Thailand").assertIsDisplayed()
        composeRule.onNodeWithText("Confidence: High").assertIsDisplayed()
        composeRule.onNodeWithText("Confidence: Medium").assertIsDisplayed()
        composeRule.onNodeWithText("Confidence: Low").assertIsDisplayed()
        assertTrue(
            "weak days stay quiet in the All view",
            composeRule.onAllNodesWithText("weak days", substring = true).fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `attention filter shows only stays with weak days and their weak day line`() {
        setContent(state = state)

        composeRule.onNodeWithText("Needs attention (2)").performClick()

        composeRule.onNodeWithText("Needs attention (2)").assertIsSelected()
        composeRule.onNodeWithText(
            "Stays with days that are backed by little evidence. Open one to add evidence or correct it.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Spain").assertIsDisplayed()
        composeRule.onNodeWithText("Thailand").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Portugal").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("3 weak days · 12 Nov – 14 Nov 2026").assertIsDisplayed()
        composeRule.onNodeWithTag("stays_list").performScrollToNode(
            hasText("5 weak days · 02 Oct – 06 Oct 2026"),
        )
        composeRule.onNodeWithText("5 weak days · 02 Oct – 06 Oct 2026").assertIsDisplayed()
    }

    @Test
    fun `attention can be the initial filter`() {
        setContent(state = state, initialAttention = true)

        composeRule.onNodeWithText("Needs attention (2)").assertIsSelected()
        composeRule.onNodeWithText("3 weak days · 12 Nov – 14 Nov 2026").assertIsDisplayed()
    }

    @Test
    fun `attention empty shows the calm good state`() {
        setContent(
            state = StaysUiState(
                stays = listOf(stays.first()),
            ),
            initialAttention = true,
        )

        composeRule.onNodeWithText("All (1)").assertIsDisplayed()
        composeRule.onNodeWithText("Needs attention (0)").assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithText("No stays need attention").assertIsDisplayed()
        composeRule.onNodeWithText("Every stay has enough evidence for its days.").assertIsDisplayed()
    }

    @Test
    fun `empty state names No stays yet and offers the primary add action`() {
        setContent(state = StaysUiState(stays = emptyList()))

        composeRule.onNodeWithText("No stays yet").assertIsDisplayed()
        composeRule.onNodeWithText(
            "NomadTrack records your first stay on its own while tracking runs. You can also add one by hand.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("stays_empty_add").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Save stay").assertIsDisplayed()
    }

    @Test
    fun `loading shows the skeleton and no filter or empty state`() {
        setContent(state = StaysUiState(stays = emptyList(), isLoading = true))

        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("No stays yet").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("All (0)").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `tapping a stay opens it`() {
        var opened: Long? = null
        setContent(state = state, onStayClick = { opened = it })

        composeRule.onNodeWithTag("stay_row_2").performClick()
        assertEquals(2L, opened)
    }

    private fun setContent(
        state: StaysUiState,
        initialAttention: Boolean = false,
        onBack: () -> Unit = {},
        onStayClick: (Long) -> Unit = {},
        onAddStayClick: () -> Unit = {},
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                StaysScreen(
                    state = state,
                    busy = false,
                    onBack = onBack,
                    onStayClick = onStayClick,
                    onAddStay = { _, _, _, _, _ -> onAddStayClick() },
                    initialAttention = initialAttention,
                )
            }
        }
    }
}
