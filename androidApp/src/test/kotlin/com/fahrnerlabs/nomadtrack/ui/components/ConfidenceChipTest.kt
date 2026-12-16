package com.fahrnerlabs.nomadtrack.ui.components

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "de-rDE", application = Application::class)
class ConfidenceChipTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun confidenceLabelsAreGerman() {
        composeRule.setContent {
            NomadTrackTheme {
                Column {
                    StayConfidence.entries.forEach { ConfidenceChip(it) }
                }
            }
        }

        composeRule.onNodeWithText("Verifiziert").assertIsDisplayed()
        composeRule.onNodeWithText("Hoch").assertIsDisplayed()
        composeRule.onNodeWithText("Mittel").assertIsDisplayed()
        composeRule.onNodeWithText("Niedrig").assertIsDisplayed()
    }
}
