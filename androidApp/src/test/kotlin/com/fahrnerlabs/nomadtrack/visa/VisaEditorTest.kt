package com.fahrnerlabs.nomadtrack.visa

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.viewmodel.VisaFormFields
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class VisaEditorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `saving an empty add form shows the summary and inline errors`() {
        var saved: VisaFormFields? = null
        setContent(
            initial = VisaFormFields.empty(),
            isEditing = false,
            onSave = { saved = it },
        )

        composeRule.onNodeWithContentDescription("Close").assertIsDisplayed()
        composeRule.onNodeWithTag("visa_save_button").performClick()

        composeRule.onNodeWithText("3 fields need attention").assertIsDisplayed()
        composeRule.onNodeWithText("Fix them to save the visa.").assertIsDisplayed()
        composeRule.onNodeWithText("Choose a country.").assertIsDisplayed()
        composeRule.onNodeWithText("Choose a start date.").assertIsDisplayed()
        composeRule.onNodeWithText("Choose an end date.").assertIsDisplayed()
        assertNull(saved)
    }

    @Test
    fun `valid until before valid from shows the date error`() {
        var saved: VisaFormFields? = null
        setContent(
            initial = VisaFormFields.empty().copy(
                countryCode = "TH",
                validFromEpochMs = 2_000_000L,
                validUntilEpochMs = 1_000_000L,
            ),
            isEditing = true,
            onSave = { saved = it },
        )

        composeRule.onNodeWithTag("visa_save_button").performClick()

        composeRule.onNodeWithText("1 field needs attention").assertIsDisplayed()
        composeRule.onNodeWithText("must be on or after", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        assertNull(saved)
    }

    @Test
    fun `a complete edit form saves the fields`() {
        var saved: VisaFormFields? = null
        val initial = VisaFormFields(
            countryCode = "TH",
            type = VisaType.TOURIST,
            scope = VisaScope.SINGLE,
            documentNumber = "V1",
            issuedAtEpochMs = 1_000L,
            validFromEpochMs = 2_000L,
            validUntilEpochMs = 3_000L,
            maxStayDays = "60",
            multiEntry = true,
            notes = "note",
        )
        setContent(initial = initial, isEditing = true, onSave = { saved = it })

        composeRule.onNodeWithTag("visa_save_button").performClick()

        assertEquals(initial, saved)
    }

    private fun setContent(
        initial: VisaFormFields,
        isEditing: Boolean,
        onSave: (VisaFormFields) -> Unit,
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                VisaEditorContent(
                    initial = initial,
                    isEditing = isEditing,
                    saving = false,
                    errorMessage = null,
                    onBack = {},
                    onSave = onSave,
                )
            }
        }
    }
}
