package com.fahrnerlabs.nomadtrack.ui.components

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class NomadSegmentedFieldTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `selecting an option updates the selected state and raises the callback`() {
        var picked = ""
        composeRule.setContent {
            var selected by remember { mutableStateOf("Tentative") }
            NomadTrackTheme(darkTheme = false) {
                NomadSegmentedField(
                    label = "Status",
                    options = listOf("Tentative", "Booked"),
                    selected = selected,
                    onSelect = {
                        selected = it
                        picked = it
                    },
                    optionLabel = { it },
                )
            }
        }

        composeRule.onNodeWithText("Status").assertIsDisplayed()
        composeRule.onNodeWithText("Tentative").assertIsSelected()
        composeRule.onNodeWithText("Booked").assertIsNotSelected().performClick()
        composeRule.onNodeWithText("Booked").assertIsSelected()
        composeRule.onNodeWithText("Tentative").assertIsNotSelected()
        assertEquals("Booked", picked)
    }
}
