package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.permission.LocationPermissionsState
import com.fahrnerlabs.nomadtrack.permission.TrackingSetupActions
import com.fahrnerlabs.nomadtrack.permission.TrackingSetupContent
import com.fahrnerlabs.nomadtrack.permission.TrackingSetupDenied
import com.fahrnerlabs.nomadtrack.permission.TrackingSetupStep
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class TrackingSetupScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val denied = LocationPermissionsState(
        foregroundGranted = false,
        backgroundGranted = false,
        notificationsGranted = false,
        batteryOptimizationIgnored = false,
    )
    private val granted = LocationPermissionsState(
        foregroundGranted = true,
        backgroundGranted = true,
        notificationsGranted = true,
        batteryOptimizationIgnored = true,
    )

    @Suppress("LongParameterList")
    private fun actions(
        onTurnOnClick: () -> Unit = {},
        onRetryForeground: () -> Unit = {},
        onAllowBackground: () -> Unit = {},
        onRetryBackground: () -> Unit = {},
        onAllowBattery: () -> Unit = {},
        onSkipBattery: () -> Unit = {},
        onContinueBattery: () -> Unit = {},
        onAllowNotifications: () -> Unit = {},
        onSkipNotifications: () -> Unit = {},
        onOpenSettings: () -> Unit = {},
        onClose: () -> Unit = {},
    ) = TrackingSetupActions(
        onTurnOnClick = onTurnOnClick,
        onRetryForeground = onRetryForeground,
        onAllowBackground = onAllowBackground,
        onRetryBackground = onRetryBackground,
        onAllowBattery = onAllowBattery,
        onSkipBattery = onSkipBattery,
        onContinueBattery = onContinueBattery,
        onAllowNotifications = onAllowNotifications,
        onSkipNotifications = onSkipNotifications,
        onOpenSettings = onOpenSettings,
        onClose = onClose,
    )

    private fun setContent(
        step: TrackingSetupStep,
        permissions: LocationPermissionsState = denied,
        actions: TrackingSetupActions = actions(),
        deniedState: TrackingSetupDenied = TrackingSetupDenied(),
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                TrackingSetupContent(
                    step = step,
                    permissions = permissions,
                    actions = actions,
                    denied = deniedState,
                )
            }
        }
    }

    @Test
    fun `intro asks nothing until turn on tracking is tapped`() {
        var turnedOn = 0
        var closed = 0
        setContent(
            TrackingSetupStep.Intro,
            actions = actions(onTurnOnClick = { turnedOn++ }, onClose = { closed++ }),
        )

        composeRule.onNodeWithTag("tracking_turn_on").assertIsDisplayed()
        composeRule.onNodeWithText(
            "NomadTrack records which country you are in with a location check every 6 hours " +
                "and wakes when you cross a border. Everything stays on this device.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("tracking_turn_on").performClick()
        composeRule.onNodeWithTag("tracking_intro_not_now").performClick()
        composeRule.runOnIdle {
            assertEquals(1, turnedOn)
            assertEquals(1, closed)
        }
    }

    @Test
    fun `background rationale explains the reason before the system dialog`() {
        var allowed = 0
        setContent(TrackingSetupStep.Background, actions = actions(onAllowBackground = { allowed++ }))

        composeRule.onNodeWithText("Location in the background").assertIsDisplayed()
        composeRule.onNodeWithText(
            "To notice border crossings while you are not using the app, Android needs background location. " +
                "Choose “Allow all the time” on the next screen. Tracking stays off until you do.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("tracking_background_allow").performClick()
        composeRule.runOnIdle { assertEquals(1, allowed) }
    }

    @Test
    fun `denied steps offer retry and settings and hide retry after permanent denial`() {
        var retried = 0
        var opened = 0
        setContent(
            TrackingSetupStep.ForegroundDenied,
            actions = actions(
                onRetryForeground = { retried++ },
                onOpenSettings = { opened++ },
            ),
        )
        composeRule.onNodeWithTag("tracking_foreground_retry").performClick()
        composeRule.onNodeWithTag("tracking_foreground_settings").performClick()
        composeRule.runOnIdle {
            assertEquals(1, retried)
            assertEquals(1, opened)
        }
    }

    @Test
    fun `permanently denied background hides retry and keeps settings`() {
        setContent(
            TrackingSetupStep.BackgroundDenied,
            deniedState = TrackingSetupDenied(backgroundPermanentlyDenied = true),
        )
        assertTrue(composeRule.onAllNodesWithTag("tracking_background_retry").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("tracking_background_settings").assertIsDisplayed()
    }

    @Test
    fun `battery rationale is optional and skipping moves on`() {
        var skipped = 0
        setContent(TrackingSetupStep.Battery, actions = actions(onSkipBattery = { skipped++ }))

        composeRule.onNodeWithText("Battery optimization").assertIsDisplayed()
        composeRule.onNodeWithTag("tracking_battery_allow").assertIsDisplayed()
        composeRule.onNodeWithTag("tracking_battery_skip").performClick()
        composeRule.runOnIdle { assertEquals(1, skipped) }
    }

    @Test
    fun `notifications rationale is skippable`() {
        var allowed = 0
        var skipped = 0
        setContent(
            TrackingSetupStep.Notifications,
            actions = actions(
                onAllowNotifications = { allowed++ },
                onSkipNotifications = { skipped++ },
            ),
        )
        composeRule.onNodeWithText("Notifications").assertIsDisplayed()
        composeRule.onNodeWithTag("tracking_notifications_allow").performClick()
        composeRule.onNodeWithTag("tracking_notifications_skip").performClick()
        composeRule.runOnIdle {
            assertEquals(1, allowed)
            assertEquals(1, skipped)
        }
    }

    @Test
    fun `done confirms tracking is on and notes skipped optional permissions`() {
        var closed = 0
        setContent(
            TrackingSetupStep.Done,
            permissions = granted.copy(
                batteryOptimizationIgnored = false,
                notificationsGranted = false,
            ),
            actions = actions(onClose = { closed++ }),
        )
        composeRule.onNodeWithText("Tracking is on").assertIsDisplayed()
        composeRule.onNodeWithTag("tracking_done_battery_note").assertIsDisplayed()
        composeRule.onNodeWithText("Battery optimization is still on — Android may stretch poll intervals.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("tracking_done_notifications_note").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Notifications are off — the tracking notice and border-crossing prompts stay silent.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("tracking_done").performClick()
        composeRule.runOnIdle { assertEquals(1, closed) }
    }
}
