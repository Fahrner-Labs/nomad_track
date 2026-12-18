package com.fahrnerlabs.nomadtrack.evidence

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.DayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.viewmodel.MergeCandidates
import com.fahrnerlabs.nomadtrack.viewmodel.StayDetailState
import java.io.File
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class StayDetailContentTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val stay = CountryStay(
        id = 7,
        countryCode = "PT",
        entryAt = Instant.parse("2026-12-03T12:00:00Z"),
        exitAt = Instant.parse("2026-12-15T12:00:00Z"),
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.HIGH,
        notes = "Hotel near the river",
    )

    private fun state(
        merge: MergeCandidates = MergeCandidates(),
        confidence: StayConfidence = StayConfidence.HIGH,
    ) = StayDetailState(
        stay = stay.copy(confidence = confidence),
        evidence = emptyList(),
        mergeCandidates = merge,
        dayConfidences = listOf(
            DayConfidence(
                date = LocalDate(2026, 12, 3),
                score = 0.9,
                band = confidence,
                pingFactor = 1.0,
                docFactor = 0.8,
                pingCount = 8,
                coverageBuckets = 4,
                evidenceTypes = setOf(EvidenceType.LODGING),
            ),
        ),
        derivedConfidence = confidence,
    )

    @Test
    fun `header has back, edit and only Split in the overflow - no delete icon`() {
        var split = false
        setContent(
            state = state(),
            actions = StayDetailActions(onSplit = { split = true }),
        )

        composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Edit stay").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithContentDescription("Delete stay").fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithContentDescription("More actions").performClick()
        composeRule.onNodeWithText("Split stay").assertIsDisplayed().performClick()
        assertTrue(split)
    }

    @Test
    fun `detail shows the confidence block, facts and delete at the end`() {
        setContent(state = state())

        composeRule.onNodeWithText("Confidence: High").assertIsDisplayed()
        composeRule.onNodeWithText("Entered 03 Dec 2026 · 13 days.").assertIsDisplayed()
        composeRule.onNodeWithText("DETAILS").assertIsDisplayed()
        composeRule.onAllNodesWithText("Portugal")[0].assertIsDisplayed()
        composeRule.onNodeWithText("03 Dec 2026").assertIsDisplayed()
        composeRule.onNodeWithText("15 Dec 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Hotel near the river").assertIsDisplayed()
        composeRule.onNodeWithText("No evidence yet. Attach a photo (passport stamp, boarding pass) or a PDF.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("stay_detail_list").performScrollToNode(hasTestTag("stay_delete_button"))
        composeRule.onNodeWithTag("stay_delete_button").assertIsDisplayed()
    }

    @Test
    fun `delete opens the destructive confirm dialog and confirms`() {
        var deleted = false
        setContent(state = state(), actions = StayDetailActions(onDelete = { deleted = true }))

        composeRule.onNodeWithTag("stay_detail_list").performScrollToNode(hasTestTag("stay_delete_button"))
        composeRule.onNodeWithTag("stay_delete_button").performClick()

        composeRule.onNodeWithText("Delete this stay?").assertIsDisplayed()
        composeRule.onNodeWithText(
            "The stay, its 0 evidence files and its crossings are removed from this phone. " +
                "Day counts change. This cannot be undone.",
        ).assertIsDisplayed()
        composeRule.onNode(
            hasText("Delete stay") and hasAnyAncestor(hasTestTag("nomad_dialog")),
        ).performClick()
        composeRule.runOnIdle { assertTrue(deleted) }
    }

    @Test
    fun `merge section opens its confirm dialog`() {
        var merged: Long? = null
        val previous = stay.copy(id = 6)
        setContent(
            state = state(merge = MergeCandidates(previous = previous)),
            actions = StayDetailActions(onConfirmMerge = { merged = it }),
        )

        composeRule.onNodeWithTag("stay_detail_list").performScrollToNode(hasText("Merge with previous"))
        composeRule.onNodeWithText("Merge with previous").performClick()
        composeRule.onNodeWithText("Merge stays?").assertIsDisplayed()
        composeRule.onNodeWithText("Merge").performClick()
        composeRule.runOnIdle { assertEquals(6L, merged) }
    }

    @Test
    fun `low confidence uses the warning status line`() {
        setContent(state = state(confidence = StayConfidence.LOW))

        composeRule.onNodeWithText("Confidence: Low").assertIsDisplayed()
        composeRule.onNodeWithText("Entered 03 Dec 2026 · 13 days.").assertIsDisplayed()
    }

    @Test
    fun `editor has a close X, no cancel, and a bottom save bar`() {
        var saved: List<Any?>? = null
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                StayEditContent(
                    stay = stay,
                    busy = false,
                    submitError = null,
                    onClose = {},
                    onSave = { country, entry, exit, notes ->
                        saved = listOf(country, entry, exit, notes)
                    },
                )
            }
        }

        composeRule.onNodeWithText("Edit stay").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Cancel").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("stay_save_button").assertIsDisplayed().performClick()
        composeRule.runOnIdle {
            assertEquals(
                listOf(
                    "PT",
                    Instant.parse("2026-12-03T12:00:00Z"),
                    Instant.parse("2026-12-15T12:00:00Z"),
                    "Hotel near the river",
                ),
                saved,
            )
        }
    }

    @Test
    fun `closing an unchanged editor calls onClose immediately`() {
        var closed = false
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                StayEditContent(
                    stay = stay,
                    busy = false,
                    submitError = null,
                    onClose = { closed = true },
                    onSave = { _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.runOnIdle { assertTrue(closed) }
    }

    @Test
    fun `closing a changed editor asks before discarding`() {
        var closed = false
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                StayEditContent(
                    stay = stay,
                    busy = false,
                    submitError = null,
                    onClose = { closed = true },
                    onSave = { _, _, _, _ -> },
                )
            }
        }

        composeRule.onNode(hasSetTextAction()).performTextInput(" — changed")
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        composeRule.onNodeWithText("Keep editing").performClick()
        composeRule.onNodeWithText("Discard changes?").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.onNodeWithText("Discard").performClick()
        composeRule.runOnIdle { assertTrue(closed) }
    }

    @Test
    fun `system back closes an unchanged editor`() {
        var closed = false
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                StayEditContent(
                    stay = stay,
                    busy = false,
                    submitError = null,
                    onClose = { closed = true },
                    onSave = { _, _, _, _ -> },
                )
            }
        }

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()

        composeRule.runOnIdle { assertTrue(closed) }
    }

    @Test
    fun `system back in a changed editor asks before discarding`() {
        var closed = false
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                StayEditContent(
                    stay = stay,
                    busy = false,
                    submitError = null,
                    onClose = { closed = true },
                    onSave = { _, _, _, _ -> },
                )
            }
        }

        composeRule.onNode(hasSetTextAction()).performTextInput(" — changed")
        composeRule.waitForIdle()
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        composeRule.runOnIdle { assertTrue(!closed) }
        composeRule.onNodeWithText("Discard").performClick()
        composeRule.runOnIdle { assertTrue(closed) }
    }

    @Test
    fun `closing the open stay externally clears Still here so Save keeps it closed`() {
        val openStay = stay.copy(exitAt = null)
        var currentStay by mutableStateOf(openStay)
        var savedExit: Instant? = stay.exitAt
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                StayEditContent(
                    stay = currentStay,
                    busy = false,
                    submitError = null,
                    onClose = {},
                    onSave = { _, _, exit, _ -> savedExit = exit },
                )
            }
        }

        composeRule.runOnIdle { currentStay = stay }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stay_save_button").performClick()
        composeRule.runOnIdle { assertEquals(stay.exitAt, savedExit) }
    }

    private fun setContent(
        state: StayDetailState?,
        actions: StayDetailActions = StayDetailActions(),
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                StayDetailContent(
                    state = state,
                    busy = false,
                    actions = actions,
                    fileFor = { File("/nonexistent") },
                )
            }
        }
    }
}
