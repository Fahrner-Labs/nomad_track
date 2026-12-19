package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.applock.AppLockTimeout
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class AppLockScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent(
        ui: AppLockUi,
        onEnabledChange: (Boolean) -> Unit = {},
        onTimeoutChange: (AppLockTimeout) -> Unit = {},
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                AppLockScreen(
                    ui = ui,
                    actions = AppLockActions(
                        onEnabledChange = onEnabledChange,
                        onTimeoutChange = onTimeoutChange,
                        onBack = {},
                    ),
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `off state shows the switch and no lock-after row`() {
        var toggled: Boolean? = null
        setContent(
            ui = AppLockUi(available = true, enabled = false, timeout = AppLockTimeout.IMMEDIATE),
            onEnabledChange = { toggled = it },
        )
        composeRule.onNodeWithText("App lock").assertIsDisplayed()
        composeRule.onNodeWithText("Lock NomadTrack").assertIsDisplayed()
        composeRule.onNodeWithText("Lock after").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Lock NomadTrack").performClick()
        composeRule.runOnIdle { assertEquals(true, toggled) }
    }

    @Test
    fun `on state shows lock after and its picker changes the timeout`() {
        var picked: AppLockTimeout? = null
        setContent(
            ui = AppLockUi(available = true, enabled = true, timeout = AppLockTimeout.IMMEDIATE),
            onTimeoutChange = { picked = it },
        )
        composeRule.onNodeWithText("Immediately").assertIsDisplayed()
        composeRule.onNodeWithTag("applock_lock_after").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("After 30 seconds").performClick()
        composeRule.runOnIdle { assertEquals(AppLockTimeout.AFTER_30_SECONDS, picked) }
    }

    @Test
    fun `unavailable device keeps the switch off and explains why`() {
        var toggled: Boolean? = null
        setContent(
            ui = AppLockUi(available = false, enabled = false, timeout = AppLockTimeout.IMMEDIATE),
            onEnabledChange = { toggled = it },
        )
        composeRule.onNodeWithText("Set up a screen lock on this device first").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Lock NomadTrack").assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(null, toggled) }
    }
}
