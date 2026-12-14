package com.fahrnerlabs.nomadtrack.planner

import android.app.Application
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.viewmodel.PlannedTripInitial
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS", application = Application::class)
class PlannedTripEditorErrorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `save failure error is displayed and announced in English`() = assertError(
        expected = "Could not save. Please try again.",
    )

    @Test
    @Config(sdk = [36], qualifiers = "de-rDE", application = Application::class)
    fun `save failure error is displayed and announced in German`() = assertError(
        expected = "Speichern fehlgeschlagen. Bitte versuche es erneut.",
    )

    private fun assertError(expected: String) {
        val context = RuntimeEnvironment.getApplication()
        val fileStore = EvidenceFileStore(context)
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                EditorForm(
                    state = PlannedTripEditorState(
                        initial = PlannedTripInitial(
                            countryCode = "",
                            startDate = null,
                            endDate = null,
                            status = PlannedTripStatus.TENTATIVE,
                            notes = "",
                        ),
                        isEditing = false,
                        saving = false,
                        errorMessage = R.string.comp_save_failed,
                        evidence = emptyList(),
                        evidenceBusy = false,
                        graduation = null,
                        fileStore = fileStore,
                    ),
                    actions = PlannedTripEditorActions(
                        onGraduate = {},
                        onSave = { _, _, _, _, _ -> },
                        onAddPhoto = {},
                        onAddDocument = {},
                        onOpenEvidence = {},
                        onDeleteEvidence = {},
                    ),
                    innerPadding = PaddingValues(),
                )
            }
        }
        composeRule.onNodeWithText(expected)
            .performScrollTo()
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }
}
