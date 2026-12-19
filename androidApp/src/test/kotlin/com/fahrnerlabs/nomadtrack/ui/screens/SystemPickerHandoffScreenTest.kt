package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
class SystemPickerHandoffScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent(ui: SystemPickerHandoffUi, onChoose: () -> Unit = {}) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                SystemPickerHandoffScreen(ui = ui, onChoose = onChoose, onBack = {})
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `default handoff names the file and explains the system picker`() {
        var chosen = 0
        setContent(
            ui = SystemPickerHandoffUi(
                kind = PickerHandoffKind.ZIP,
                fileName = "nomadtrack-backup-2026-12-15.zip",
            ),
            onChoose = { chosen++ },
        )
        composeRule.onNodeWithText("Back up to a file").assertIsDisplayed()
        composeRule.onNodeWithText("nomadtrack-backup-2026-12-15.zip").assertIsDisplayed()
        composeRule.onNodeWithText(
            "NomadTrack hands over to Android’s file picker. You choose the folder and the file " +
                "name. NomadTrack cannot see other files there.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Choose location").assertIsDisplayed()
        composeRule.onNodeWithTag("handoff_choose").performClick()
        composeRule.runOnIdle { assertEquals(1, chosen) }
    }

    @Test
    fun `cancelled handoff explains nothing was saved and offers retry`() {
        var chosen = 0
        setContent(
            ui = SystemPickerHandoffUi(
                kind = PickerHandoffKind.ZIP,
                fileName = "nomadtrack-backup-2026-12-15.zip",
                cancelled = true,
            ),
            onChoose = { chosen++ },
        )
        composeRule.onNodeWithText("No file chosen").assertIsDisplayed()
        composeRule.onNodeWithText("Nothing was saved and nothing changed. You can try again.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Choose location again").assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals(1, chosen) }
    }
}
