package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.permission.OnboardingBaselineActions
import com.fahrnerlabs.nomadtrack.permission.OnboardingBaselineScreen
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.viewmodel.BaselineResolveState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class OnboardingBaselineScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun actions(
        onUseCurrentLocation: () -> Unit = {},
        onPickCountry: () -> Unit = {},
        onConfirm: () -> Unit = {},
        onRetryResolve: () -> Unit = {},
        onSkip: () -> Unit = {},
        onOpenSettings: () -> Unit = {},
    ) = OnboardingBaselineActions(
        onUseCurrentLocation = onUseCurrentLocation,
        onPickCountry = onPickCountry,
        onConfirm = onConfirm,
        onRetryResolve = onRetryResolve,
        onSkip = onSkip,
        onOpenSettings = onOpenSettings,
    )

    private fun setContent(
        state: BaselineResolveState = BaselineResolveState.Idle,
        permissionDenied: Boolean = false,
        permissionPermanentlyDenied: Boolean = false,
        actions: OnboardingBaselineActions = actions(),
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                OnboardingBaselineScreen(
                    state = state,
                    permissionDenied = permissionDenied,
                    permissionPermanentlyDenied = permissionPermanentlyDenied,
                    actions = actions,
                )
            }
        }
    }

    @Test
    fun `idle offers current location manual pick and skip without asking yet`() {
        var use = 0
        var pick = 0
        var skip = 0
        setContent(
            actions = actions(
                onUseCurrentLocation = { use++ },
                onPickCountry = { pick++ },
                onSkip = { skip++ },
            ),
        )

        composeRule.onNodeWithText("Where are you starting from?").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_use_location").performClick()
        composeRule.onNodeWithTag("onboarding_pick_country").performClick()
        composeRule.onNodeWithTag("onboarding_skip").performClick()
        composeRule.runOnIdle {
            assertEquals(1, use)
            assertEquals(1, pick)
            assertEquals(1, skip)
        }
        assertTrue(
            composeRule.onAllNodesWithText("Open app settings").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `denied location explains the fallbacks and permanent denial offers settings`() {
        var opened = 0
        setContent(
            permissionDenied = true,
            permissionPermanentlyDenied = true,
            actions = actions(onOpenSettings = { opened++ }),
        )

        composeRule.onNodeWithText(
            "Location permission is blocked. Allow it in app settings, or pick a country manually or skip.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_use_location").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_pick_country").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_open_settings").performClick()
        composeRule.runOnIdle { assertEquals(1, opened) }
    }

    @Test
    fun `manual selection resolves to confirm and retry actions`() {
        var confirmed = 0
        setContent(
            state = BaselineResolveState.Resolved("DE", "Germany"),
            actions = actions(onConfirm = { confirmed++ }),
        )

        composeRule.onNodeWithText("Confirm").performClick()
        composeRule.onNodeWithText("Retry").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_pick_country").assertExists()
        composeRule.runOnIdle { assertEquals(1, confirmed) }
    }

    @Test
    fun `confirmed and skipped states are visible`() {
        setContent(state = BaselineResolveState.Confirmed("DE", "Germany"))
        composeRule.onNodeWithText("Starting in 🇩🇪 Germany ✓").assertIsDisplayed()
    }

    @Test
    fun `skipped state explains manual stays`() {
        setContent(state = BaselineResolveState.Skipped)
        composeRule.onNodeWithText("Skipped — you can add stays manually later.").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("onboarding_use_location").fetchSemanticsNodes().isEmpty())
    }
}
