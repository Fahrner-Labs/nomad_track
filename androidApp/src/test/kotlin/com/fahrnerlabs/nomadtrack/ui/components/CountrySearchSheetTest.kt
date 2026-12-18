package com.fahrnerlabs.nomadtrack.ui.components

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class CountrySearchSheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `search narrows the list and selecting a country reports its code`() {
        var picked: String? = "unset"
        composeRule.setContent {
            var query by remember { mutableStateOf("") }
            NomadTrackTheme(darkTheme = false) {
                CountrySearchSheetContent(
                    title = "Country",
                    query = query,
                    onQueryChange = { query = it },
                    currentSelection = "PT",
                    onSelect = { picked = it },
                )
            }
        }

        composeRule.onNodeWithText("Country").assertIsDisplayed()
        composeRule.onNodeWithText("Search by name or code").performTextInput("Port")
        composeRule.onNodeWithText("Portugal").assertIsDisplayed().assertIsSelected().performClick()
        assertEquals("PT", picked)
    }

    @Test
    fun `no matches state names the query and explains how to search`() {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                CountrySearchSheetContent(
                    title = "Country",
                    query = "Xyz",
                    onQueryChange = {},
                    currentSelection = null,
                    onSelect = {},
                )
            }
        }

        composeRule.onNodeWithText("No country matches “Xyz”").assertIsDisplayed()
        composeRule.onNodeWithText("Check the spelling or search by code, for example “TH”.")
            .assertIsDisplayed()
    }

    @Test
    fun `none row selects null only when allowed`() {
        var picked: String? = "unset"
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                CountrySearchSheetContent(
                    title = "Country",
                    query = "",
                    onQueryChange = {},
                    currentSelection = "PT",
                    onSelect = { picked = it },
                    allowNone = true,
                )
            }
        }

        composeRule.onNodeWithText("None — use current country").assertIsDisplayed().performClick()
        assertEquals(null, picked)
    }
}
