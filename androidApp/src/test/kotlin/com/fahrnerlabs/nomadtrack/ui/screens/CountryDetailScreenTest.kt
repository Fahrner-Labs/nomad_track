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
import com.fahrnerlabs.nomadtrack.ui.model.CountryDetailUiState
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class CountryDetailScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `header shows the 56 dp flag with the title and period subtitle and a 48 dp back arrow`() {
        setContent(ScreenshotSampleData.countryDetailState)

        composeRule.onNodeWithText("Germany").assertIsDisplayed()
        composeRule.onNodeWithText("Tax-year counting\u00A0·\u00A02026").assertIsDisplayed()
        val back = composeRule.onNodeWithContentDescription("Back")
        back.assertIsDisplayed()
        val minTouch = with(composeRule.density) { 48.dp.toPx() }
        val backBounds = back.fetchSemanticsNode().boundsInRoot
        assertTrue("back arrow width ${backBounds.width}", backBounds.width >= minTouch)
        assertTrue("back arrow height ${backBounds.height}", backBounds.height >= minTouch)

        val flag = composeRule.onNodeWithTag("country_header_flag").fetchSemanticsNode()
        val minFlag = with(composeRule.density) { 56.dp.toPx() }
        assertEquals(minFlag, flag.boundsInRoot.width, 0.5f)
        assertEquals(minFlag, flag.boundsInRoot.height, 0.5f)
        assertFalse(
            "header flag is decorative to TalkBack",
            flag.config.contains(SemanticsProperties.ContentDescription),
        )
    }

    @Test
    fun `normal state shows the 183-day figure, projection, chart and stays with duration and status`() {
        var stayClick: Long? = null
        setContent(
            state = ScreenshotSampleData.countryDetailState,
            onStayClick = { stayClick = it },
        )

        val limit = composeRule.onNodeWithTag("country_limit_card")
        limit.assertIsDisplayed()
        limit.assertContentDescriptionEquals("Normal")
        composeRule.onNodeWithText("183-DAY LIMIT").assertIsDisplayed()
        composeRule.onNodeWithText("142").assertIsDisplayed()
        composeRule.onNodeWithText("of 183 days").assertIsDisplayed()
        composeRule.onNodeWithText("40 days left · reached around 25 Nov if you stay").assertIsDisplayed()

        composeRule.onNodeWithTag("country_chart_card").assertIsDisplayed()
        val chart = composeRule.onAllNodesWithTag("today_chart", useUnmergedTree = true)
            .fetchSemanticsNodes()
            .single()
        val description = chart.config[SemanticsProperties.ContentDescription].joinToString(" ")
        assertTrue(description.contains("142 of 183 days"))

        composeRule.onNodeWithText("STAYS (3)").assertIsDisplayed()
        composeRule.onAllNodesWithText("Verified")[0].assertIsDisplayed()
        composeRule.onAllNodesWithText("15 d")[0].assertIsDisplayed()
        val row = composeRule.onNodeWithTag("country_stay_row_4")
        row.assertIsDisplayed()
        row.performClick()
        assertEquals(4L, stayClick)
    }

    @Test
    fun `edited stay shows the new exit value with the old value struck and spoken as was`() {
        setContent(ScreenshotSampleData.countryDetailEditedState)

        composeRule.onNodeWithText("14 Sep – 28 Sep").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Departed 28 Sep, was 27 Sep, edited").assertIsDisplayed()
    }

    @Test
    fun `edited stay without a stored previous value still marks the row as edited`() {
        val state = ScreenshotSampleData.countryDetailEditedState.copy(
            stays = ScreenshotSampleData.countryDetailEditedState.stays.map { stay ->
                if (stay.id == 3L) stay.copy(changes = emptyList(), isEdited = true) else stay
            },
        )
        setContent(state)

        composeRule.onNodeWithText("Verified · edited").assertIsDisplayed()
    }

    @Test
    fun `warning limit card is the loud state with Warning semantics`() {
        setContent(ScreenshotSampleData.countryDetailWarningState)

        val limit = composeRule.onNodeWithTag("country_limit_card")
        limit.assertIsDisplayed()
        limit.assertContentDescriptionEquals("Warning")
        composeRule.onNodeWithText("150").assertIsDisplayed()
        composeRule.onNodeWithText("32 days left · reached around 17 Nov if you stay").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Danger").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `limit reached stays capped at Warning and states Limit reached`() {
        setContent(ScreenshotSampleData.countryDetailLimitReachedState)

        val limit = composeRule.onNodeWithTag("country_limit_card")
        limit.assertContentDescriptionEquals("Warning")
        composeRule.onNodeWithText("183").assertIsDisplayed()
        composeRule.onNodeWithText("Limit reached · 183 days in Germany").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Danger").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `little data replaces the chart with the progress bar and one sentence`() {
        setContent(ScreenshotSampleData.countryDetailLittleDataState)

        composeRule.onNodeWithText("9").assertIsDisplayed()
        composeRule.onNodeWithText("of 183 days").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Charts and forecasts appear after 14 days of recording. Today is day 9.",
        ).assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("country_chart_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("today_chart", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("days left", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `empty state names the next action and opens the add stay sheet`() {
        setContent(ScreenshotSampleData.countryDetailEmptyState)

        composeRule.onNodeWithText("No stays in Germany yet").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Add a past stay so days here count toward the 183-day limit.",
        ).assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("country_limit_card").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Add stay").performClick()
        composeRule.onNodeWithText("Save stay").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").assertIsDisplayed()
    }

    @Test
    fun `loading has no loud element and no guessed figures`() {
        setContent(ScreenshotSampleData.countryDetailLoadingState)

        composeRule.onNodeWithText("Germany").assertIsDisplayed()
        val loading = composeRule.onNodeWithTag("country_loading")
        loading.assertIsDisplayed()
        loading.assertContentDescriptionEquals("Loading")
        assertTrue(composeRule.onAllNodesWithTag("country_limit_card").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("today_chart", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Warning").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Normal").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Danger").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `tappable rows and the Add stay button meet the 48 dp touch target`() {
        setContent(ScreenshotSampleData.countryDetailState)
        val minTouch = with(composeRule.density) { 48.dp.toPx() }

        composeRule.onAllNodesWithTag("country_stay_row_4").fetchSemanticsNodes().forEach { node ->
            assertTrue("stay row height ${node.boundsInRoot.height}", node.boundsInRoot.height >= minTouch)
        }
        val addStay = composeRule.onAllNodesWithText("Add stay")[0].fetchSemanticsNode()
        assertTrue("Add stay button height ${addStay.boundsInRoot.height}", addStay.boundsInRoot.height >= minTouch)
    }

    private fun setContent(
        state: CountryDetailUiState,
        onBack: () -> Unit = {},
        onStayClick: (Long) -> Unit = {},
        onVisaClick: (Long) -> Unit = {},
        onAddVisaClick: (String) -> Unit = {},
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                CountryDetailScreen(
                    state = state,
                    busy = false,
                    actions = CountryDetailScreenActions(
                        onBack = onBack,
                        onStayClick = onStayClick,
                        onVisaClick = onVisaClick,
                        onAddVisaClick = onAddVisaClick,
                        onAddStay = { _, _, _, _, _ -> },
                    ),
                )
            }
        }
    }
}
