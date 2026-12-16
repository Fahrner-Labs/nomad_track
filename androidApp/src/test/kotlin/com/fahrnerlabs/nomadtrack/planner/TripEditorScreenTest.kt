package com.fahrnerlabs.nomadtrack.planner

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.ui.model.TripEditorPreviewUi
import com.fahrnerlabs.nomadtrack.ui.model.TripEditorSampleData
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.viewmodel.PlannedTripInitial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class TripEditorScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val fileStore = EvidenceFileStore(androidx.test.core.app.ApplicationProvider.getApplicationContext<Application>())

    @Test
    fun `draft before inputs shows the hint and disables save`() {
        setContent(
            initial = TripEditorSampleData.blankInitial,
            preview = TripEditorSampleData.draftPreview,
        )

        composeRule.onNodeWithText("Choose a country and dates to see what this trip does to your limits.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("trip_save_button").assertIsNotEnabled()
    }

    @Test
    fun `filled add shows the live projection and saves the trip`() {
        var saved: List<Any?>? = null
        setContent(
            initial = TripEditorSampleData.addInitial,
            preview = TripEditorSampleData.defaultPreview,
            onSave = { country, start, end, status, notes ->
                saved = listOf(country, start, end, status, notes)
            },
        )

        composeRule.onNodeWithText("New trip").assertIsDisplayed()
        composeRule.onNodeWithText("Country").assertIsDisplayed()
        composeRule.onNodeWithText("Spain").assertIsDisplayed()
        composeRule.onNodeWithText("From").assertIsDisplayed()
        composeRule.onNodeWithText("To").assertIsDisplayed()
        composeRule.onNodeWithText("43 days").assertIsDisplayed()
        composeRule.onNodeWithText("IF YOU SAVE THIS TRIP").assertIsDisplayed()
        composeRule.onNodeWithText("Schengen 90/180 · after this trip").assertIsDisplayed()
        composeRule.onNodeWithText("6").assertIsDisplayed()
        composeRule.onNodeWithText("days left").assertIsDisplayed()
        composeRule.onNodeWithText(
            "84 of 90 days. Your other planned trip, Japan, does not use Schengen days.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("183-day rule · Spain 2027").assertIsDisplayed()
        composeRule.onNodeWithText("43 of 183").assertIsDisplayed()
        composeRule.onNodeWithText("No overlap with your planned trips").assertIsDisplayed()
        composeRule.onNodeWithText("A planned trip never counts in your recorded days.")
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("trip_save_button").assertIsEnabled().performClick()
        assertEquals(
            listOf(
                "ES",
                kotlinx.datetime.LocalDate(2027, 3, 3),
                kotlinx.datetime.LocalDate(2027, 4, 14),
                com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus.TENTATIVE,
                "",
            ),
            saved,
        )
    }

    @Test
    fun `over state names the breach day`() {
        setContent(
            initial = TripEditorSampleData.overInitial,
            preview = TripEditorSampleData.overPreview,
        )

        composeRule.onNodeWithText("10").assertIsDisplayed()
        composeRule.onNodeWithText("days over").assertIsDisplayed()
        composeRule.onNodeWithText(
            "You pass 90 days on 20 Apr 2027. End the trip on that day or earlier to stay within the limit.",
        ).assertIsDisplayed()
    }

    @Test
    fun `ok state shows the normal Schengen row`() {
        setContent(
            initial = TripEditorSampleData.okInitial,
            preview = TripEditorSampleData.okPreview,
        )

        composeRule.onNodeWithText("Schengen 90/180").assertIsDisplayed()
        composeRule.onNodeWithText("49 of 90 days after this trip · 41 left").assertIsDisplayed()
        composeRule.onNodeWithText("8 of 183").assertIsDisplayed()
    }

    @Test
    fun `overlap warns and still allows saving`() {
        setContent(
            initial = TripEditorSampleData.overlapInitial,
            preview = TripEditorSampleData.overlapPreview,
        )

        composeRule.onNodeWithText(
            "Overlaps Japan, 20 Jan – 10 Feb 2027, on 6 days (5 Feb – 10 Feb 2027). " +
                "Those days count once, for Spain, because it starts later.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText(
            "Change the dates, or save anyway. Both trips stay in the list, each with an Overlap marker.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("trip_save_button").assertIsEnabled()
    }

    @Test
    fun `no-data state says only this trip counts and shows the length`() {
        setContent(
            initial = TripEditorSampleData.okInitial,
            preview = TripEditorSampleData.noDataPreview,
        )

        composeRule.onNodeWithText("Based on this trip only").assertIsDisplayed()
        composeRule.onNodeWithText(
            "You have no recorded days yet, so earlier days are not counted. Saving the trip is still possible.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Length of the trip").assertIsDisplayed()
        composeRule.onNodeWithText("No overlap with your planned trips").assertIsDisplayed()
    }

    @Test
    fun `edit shows delete and confirms before deleting`() {
        var deleted = false
        setContent(
            initial = TripEditorSampleData.editInitial,
            preview = TripEditorSampleData.defaultPreview,
            isEditing = true,
            onDelete = { deleted = true },
        )

        composeRule.onNodeWithText("Edit trip").assertIsDisplayed()
        composeRule.onNodeWithTag("trip_delete_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Delete trip?").assertIsDisplayed()
        composeRule.onNodeWithText(
            "This removes the planned trip and its attachments. This cannot be undone.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Delete").performClick()
        assertTrue(deleted)
    }


    @Test
    fun `status and notes are editable and saved`() {
        var saved: List<Any?>? = null
        setContent(
            initial = TripEditorSampleData.addInitial,
            preview = TripEditorSampleData.defaultPreview,
            onSave = { country, start, end, status, notes ->
                saved = listOf(country, start, end, status, notes)
            },
        )

        composeRule.onNodeWithText("Status").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Booked").performScrollTo().performClick()
        composeRule.onNode(hasSetTextAction()).performScrollTo().performTextInput("Booked by phone")
        composeRule.onNodeWithTag("trip_save_button").performClick()
        assertEquals(
            listOf(
                "ES",
                kotlinx.datetime.LocalDate(2027, 3, 3),
                kotlinx.datetime.LocalDate(2027, 4, 14),
                com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus.BOOKED,
                "Booked by phone",
            ),
            saved,
        )
    }

    @Test
    fun `edit shows the stored status and notes`() {
        setContent(
            initial = TripEditorSampleData.editInitial.copy(
                status = com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus.BOOKED,
                notes = "Booking ref 123",
            ),
            preview = TripEditorSampleData.defaultPreview,
            isEditing = true,
        )

        composeRule.onNodeWithText("Booked").performScrollTo().assertIsSelected()
        composeRule.onNodeWithText("Booking ref 123").performScrollTo().assertIsDisplayed()
    }

    private fun setContent(
        initial: PlannedTripInitial,
        preview: TripEditorPreviewUi,
        isEditing: Boolean = false,
        onSave: (
            String,
            kotlinx.datetime.LocalDate,
            kotlinx.datetime.LocalDate,
            com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus,
            String,
        ) -> Unit = { _, _, _, _, _ -> },
        onDelete: () -> Unit = {},
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                PlannedTripEditorContent(
                    state = PlannedTripEditorState(
                        initial = initial,
                        isEditing = isEditing,
                        saving = false,
                        errorMessage = null,
                        evidence = emptyList(),
                        evidenceBusy = false,
                        graduation = null,
                        fileStore = fileStore,
                        preview = preview,
                    ),
                    actions = PlannedTripEditorActions(
                        onDelete = onDelete,
                        onSave = onSave,
                    ),
                )
            }
        }
    }
}
