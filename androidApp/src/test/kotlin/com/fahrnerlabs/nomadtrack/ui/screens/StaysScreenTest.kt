package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.screenshot.ScreenshotSampleData
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class StaysScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `header has a back arrow and the labelled quiet Add stay action opens the sheet`() {
        var back = false
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                StaysScreen(
                    state = ScreenshotSampleData.staysState,
                    busy = false,
                    onBack = { back = true },
                    onStayClick = {},
                    onAddStay = { _, _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Back").assertIsDisplayed().performClick()
        assertTrue(back)
        composeRule.onNodeWithText("Add stay").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Save stay").assertIsDisplayed()
    }
}
