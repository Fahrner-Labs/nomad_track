package com.fahrnerlabs.nomadtrack.profile

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.viewmodel.PersonalDocumentFormFields
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class PersonalDocumentEditorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `saving without an issuing country shows summary and inline error`() {
        var saved: PersonalDocumentFormFields? = null
        setContent(initial = PersonalDocumentFormFields.empty(), onSave = { saved = it })

        composeRule.onNodeWithContentDescription("Close").assertIsDisplayed()
        composeRule.onNodeWithTag("document_save_button").performClick()

        composeRule.onNodeWithText("1 field needs attention").assertIsDisplayed()
        composeRule.onNodeWithText("Fix it to save the document.").assertIsDisplayed()
        composeRule.onNodeWithText("Issuing country is required").assertIsDisplayed()
        assertNull(saved)
    }

    @Test
    fun `a complete edit form saves the fields`() {
        var saved: PersonalDocumentFormFields? = null
        val initial = PersonalDocumentFormFields(
            type = PersonalDocumentType.PASSPORT,
            countryCode = "DE",
            documentNumber = "P1",
            fullName = "Sample Holder",
            nationality = "DE",
            issuedAtEpochMs = 1_000L,
            validUntilEpochMs = 2_000L,
            notes = "note",
        )
        setContent(initial = initial, onSave = { saved = it })

        composeRule.onNodeWithTag("document_save_button").performClick()

        assertEquals(initial, saved)
    }

    private fun setContent(
        initial: PersonalDocumentFormFields,
        onSave: (PersonalDocumentFormFields) -> Unit,
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                PersonalDocumentEditorContent(
                    initial = initial,
                    isEditing = false,
                    saving = false,
                    errorMessage = null,
                    onBack = {},
                    onSave = onSave,
                )
            }
        }
    }
}
