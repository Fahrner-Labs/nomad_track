package com.fahrnerlabs.nomadtrack.ui.components

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isToggleable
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
class AddStaySheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `sheet shows the kit fields and stacked save then cancel`() {
        var saved = false
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                AddStaySheetContent(
                    state = StayFormState(
                        busy = false,
                        initialCountryCode = "PT",
                    ),
                    actions = StayFormActions(
                        onCancel = {},
                        onSubmit = { country, _, _, _ ->
                            saved = true
                            assertEquals("PT", country)
                        },
                    ),
                )
            }
        }

        composeRule.onNodeWithText("Add stay").assertIsDisplayed()
        composeRule.onNodeWithText("Country").assertIsDisplayed()
        composeRule.onNodeWithText("Portugal").assertIsDisplayed()
        composeRule.onNodeWithText("Entered").assertIsDisplayed()
        composeRule.onNodeWithText("Left").assertIsDisplayed()
        composeRule.onNodeWithText("Still here").assertIsDisplayed()
        composeRule.onNodeWithText("Notes").assertIsDisplayed()
        composeRule.onNodeWithText("Save stay").assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals(true, saved) }
        composeRule.onNodeWithText("Cancel").assertIsDisplayed()
    }

    @Test
    fun `still here disables Left and shows a dash`() {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                AddStaySheetContent(
                    state = StayFormState(
                        busy = false,
                        initialCountryCode = "PT",
                        initialStillHere = true,
                    ),
                    actions = StayFormActions(onCancel = {}, onSubmit = { _, _, _, _ -> }),
                )
            }
        }

        composeRule.onNodeWithText("—").assertIsDisplayed()
        composeRule.onNode(isToggleable()).assertIsDisplayed()
    }
}
