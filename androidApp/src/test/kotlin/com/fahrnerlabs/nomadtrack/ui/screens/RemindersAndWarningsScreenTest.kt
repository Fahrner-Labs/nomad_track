package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.WarningLeadKind
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class RemindersAndWarningsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val defaultUi = RemindersAndWarningsUi(
        warningLeads = StatusThresholds.Default,
        documentRemindersEnabled = true,
        visaRemindersEnabled = true,
        tripVisaRemindersEnabled = true,
        limitRemindersEnabled = false,
    )

    private fun actions(
        onWarningLeadChange: (WarningLeadKind, Int) -> Unit = { _, _ -> },
        onResetWarningLeads: () -> Unit = {},
        onDocumentRemindersChange: (Boolean) -> Unit = {},
        onVisaRemindersChange: (Boolean) -> Unit = {},
        onTripVisaRemindersChange: (Boolean) -> Unit = {},
        onLimitRemindersChange: (Boolean) -> Unit = {},
    ) = RemindersAndWarningsActions(
        onWarningLeadChange = onWarningLeadChange,
        onResetWarningLeads = onResetWarningLeads,
        onDocumentRemindersChange = onDocumentRemindersChange,
        onVisaRemindersChange = onVisaRemindersChange,
        onTripVisaRemindersChange = onTripVisaRemindersChange,
        onLimitRemindersChange = onLimitRemindersChange,
        onBack = {},
    )

    private fun setContent(
        ui: RemindersAndWarningsUi = defaultUi,
        actions: RemindersAndWarningsActions = actions(),
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                RemindersAndWarningsScreen(ui = ui, actions = actions)
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `warn rows announce title default and value in order`() {
        setContent(
            ui = defaultUi.copy(
                warningLeads = StatusThresholds.Default.withWarningLead(
                    WarningLeadKind.SCHENGEN,
                    30,
                ),
            ),
        )
        composeRule.onNodeWithContentDescription(
            "Schengen 90/180, Default 18 days left · changed, 30 days",
        ).assertIsDisplayed()
    }

    @Test
    fun `tapping a warning lead opens the numeric selector and confirms the new value`() {
        var changed: Pair<WarningLeadKind, Int>? = null
        setContent(
            actions = actions(onWarningLeadChange = { kind, value -> changed = kind to value }),
        )
        composeRule.onNodeWithContentDescription(
            "Schengen 90/180, Default 18 days left, 18 days",
        ).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetText))
            .performTextReplacement("25")
        composeRule.onNodeWithText("Done").performClick()
        composeRule.runOnIdle {
            assertEquals(WarningLeadKind.SCHENGEN to 25, changed)
        }
    }

    @Test
    fun `reminder switches are labelled and only working kinds are shown`() {
        var documentReminders: Boolean? = null
        var limitReminders: Boolean? = null
        setContent(
            actions = actions(
                onDocumentRemindersChange = { documentReminders = it },
                onLimitRemindersChange = { limitReminders = it },
            ),
        )
        composeRule.onAllNodes(isToggleable()).assertCountEquals(4)
        composeRule.onNodeWithContentDescription("Passport and other documents")
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithContentDescription("Limits")
            .performScrollTo()
            .performClick()
        composeRule.runOnIdle {
            assertEquals(false, documentReminders)
            assertEquals(true, limitReminders)
        }
    }

    @Test
    fun `visa reminder steps follow the warning and danger points`() {
        setContent()
        composeRule.onNodeWithText("At the warning point, the danger point, 7 days and on the day")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("At 180, 90, 30 days and on the day").assertExists()
        composeRule.onNodeWithText("At the warning point, the danger point, 7 days and the day the limit is reached")
            .assertExists()
        composeRule.onNodeWithText("At 60, 30 and 14 days before the trip").assertExists()
    }

    @Test
    fun `turning a reminder on without notification permission asks first and keeps it off`() {
        var documentReminders: Boolean? = null
        setContent(
            ui = defaultUi.copy(
                documentRemindersEnabled = false,
                notificationsGranted = false,
            ),
            actions = actions(onDocumentRemindersChange = { documentReminders = it }),
        )

        composeRule.onNodeWithText("Notifications are off").assertExists()
        composeRule.onNodeWithContentDescription("Passport and other documents")
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithText("Allow notifications for reminders?").assertIsDisplayed()
        composeRule.onNodeWithText("Not now").performClick()
        composeRule.waitForIdle()
        assertEquals(null, documentReminders)
    }

    @Test
    fun `turning a reminder off needs no notification permission`() {
        var documentReminders: Boolean? = null
        setContent(
            ui = defaultUi.copy(notificationsGranted = false),
            actions = actions(onDocumentRemindersChange = { documentReminders = it }),
        )
        composeRule.onNodeWithContentDescription("Passport and other documents")
            .assertIsDisplayed()
            .performClick()
        composeRule.runOnIdle { assertEquals(false, documentReminders) }
    }

    @Test
    fun `reset to defaults raises the reset action`() {
        var reset = false
        setContent(actions = actions(onResetWarningLeads = { reset = true }))
        composeRule.onNodeWithText("Reset to defaults").performScrollTo().performClick()
        composeRule.runOnIdle {
            assertEquals(true, reset)
        }
    }
}
