package com.fahrnerlabs.nomadtrack.ui.components

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "de-rDE", application = Application::class)
class DatePickerDialogsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val initialDate = LocalDate(2026, 12, 15)

    @Test
    fun `single date picker uses German buttons and material descriptions`() {
        composeRule.setContent {
            NomadTrackTheme {
                AppDatePickerDialog(
                    initialDate = initialDate,
                    onDismiss = {},
                    onPicked = {},
                )
            }
        }

        composeRule.onNodeWithText("Fertig").assertIsDisplayed()
        composeRule.onNodeWithText("Abbrechen").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("In den Texteingabemodus wechseln").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Zum vorherigen Monat wechseln").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Zum nächsten Monat wechseln").assertIsDisplayed()
    }

    @Test
    fun `skip date picker uses German skip label`() {
        composeRule.setContent {
            NomadTrackTheme {
                AppDatePickerDialog(
                    initialDate = initialDate,
                    onDismiss = {},
                    onPicked = {},
                    onSkip = {},
                )
            }
        }

        composeRule.onNodeWithText("Fertig").assertIsDisplayed()
        composeRule.onNodeWithText("Überspringen").assertIsDisplayed()
    }

    @Test
    fun `range date picker uses German buttons`() {
        composeRule.setContent {
            NomadTrackTheme {
                AppDateRangePickerDialog(
                    initialStart = initialDate,
                    initialEnd = initialDate,
                    onDismiss = {},
                    onPicked = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("Fertig").assertIsDisplayed()
        composeRule.onNodeWithText("Abbrechen").assertIsDisplayed()
    }
}
