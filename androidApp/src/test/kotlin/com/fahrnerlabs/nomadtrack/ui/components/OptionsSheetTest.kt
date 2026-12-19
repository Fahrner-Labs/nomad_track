package com.fahrnerlabs.nomadtrack.ui.components

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class OptionsSheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `selected option carries the check and tapping another reports it`() {
        var picked = ""
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                OptionsSheetContent(
                    title = "Visa type",
                    options = listOf("Tourist", "Business", "Other"),
                    selected = "Tourist",
                    labelOf = { it },
                    onSelect = { picked = it },
                )
            }
        }

        composeRule.onNodeWithText("Visa type").assertIsDisplayed()
        composeRule.onNodeWithText("Tourist").assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithText("Business").performClick()
        assertEquals("Business", picked)
    }

    @Test
    fun `a long option list scrolls to its last option`() {
        val options = (1..20).map { "Option $it" }
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                OptionsSheetContent(
                    title = "Visa type",
                    options = options,
                    selected = "Option 1",
                    labelOf = { it },
                    onSelect = {},
                )
            }
        }

        composeRule.onNodeWithText("Option 20").performScrollTo().assertIsDisplayed()
    }
}
