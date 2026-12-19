package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.screenshot.RestoreSampleData
import com.fahrnerlabs.nomadtrack.ui.model.RestoreUiState
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class RestoreScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun setContent(
        state: RestoreUiState,
        actions: RestoreActions = RestoreActions(
            onBack = {},
            onCancelChecking = {},
            onChooseAnotherFile = {},
            onRestore = {},
            onRetry = {},
            onOpenToday = {},
            onSetupTracking = {},
        ),
        fontScale: Float = 1f,
    ) {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            NomadTrackTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalDensity provides Density(baseDensity.density, fontScale),
                ) {
                    RestoreScreen(ui = state, actions = actions)
                }
            }
        }
    }

    @Test
    fun `summary shows the readable backup counts settings and what does not come back`() {
        var restored = false
        var another = false
        var backs = false
        setContent(
            RestoreSampleData.summaryEmpty,
            RestoreActions(
                onBack = { backs = true },
                onCancelChecking = {},
                onChooseAnotherFile = { another = true },
                onRestore = { restored = true },
                onRetry = {},
                onOpenToday = {},
                onSetupTracking = {},
            ),
        )

        composeRule.onNodeWithText("Restore from a backup").assertIsDisplayed()
        composeRule.onNodeWithTag("restore_file").assertIsDisplayed()
        composeRule.onNodeWithText("nomadtrack-backup-2026-12-15.zip").assertIsDisplayed()
        composeRule.onNodeWithText("Readable backup").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Format v9 · exported 15 Dec 2026\nCovers 19 Sep 2026 – 3 Dec 2026",
        ).assertIsDisplayed()
        composeRule.onNodeWithText(
            "This phone has no data yet, so nothing is overwritten.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("IN THIS BACKUP").assertIsDisplayed()
        composeRule.onNodeWithText("Stays").assertIsDisplayed()
        composeRule.onNodeWithTag("restore_rows").performScrollTo()
        composeRule.onNodeWithText("Integrity chain: none (backup before v6)").assertIsDisplayed()
        composeRule.onNodeWithText("Settings come back too").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Not part of a backup").performScrollTo().assertIsDisplayed()
        val notPart = composeRule.onNodeWithText(
            "The auto-backup folder, app lock (PIN or biometrics), notification channels, " +
                "permissions, verbose logging and tracking state. Set these up again.",
            substring = true,
        )
        notPart.performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("restore_do_restore").performClick()
        assertTrue(restored)
        composeRule.onNodeWithTag("restore_another").performClick()
        assertTrue(another)
        composeRule.onNodeWithContentDescription("Back").performClick()
        assertTrue(backs)
    }

    @Test
    fun `system back is swallowed while restoring so the import is not cancelled`() {
        var backs = 0
        val actions = RestoreActions(
            onBack = { backs++ },
            onCancelChecking = {},
            onChooseAnotherFile = {},
            onRestore = {},
            onRetry = {},
            onOpenToday = {},
            onSetupTracking = {},
        )
        setContent(RestoreSampleData.restoring, actions)

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()

        assertTrue(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
        assertFalse(composeRule.activity.isFinishing)
        assertEquals(0, backs)
    }

    @Test
    fun `system back on done opens today so the restore leaves through fresh screens`() {
        var openToday = 0
        setContent(
            RestoreSampleData.done,
            RestoreActions(
                onBack = {},
                onCancelChecking = {},
                onChooseAnotherFile = {},
                onRestore = {},
                onRetry = {},
                onOpenToday = { openToday++ },
                onSetupTracking = {},
            ),
        )

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()

        assertEquals(1, openToday)
    }

    @Test
    fun `idle after process death shows the header and a way to pick a file`() {
        var backs = false
        var another = false
        setContent(
            RestoreUiState.Idle,
            RestoreActions(
                onBack = { backs = true },
                onCancelChecking = {},
                onChooseAnotherFile = { another = true },
                onRestore = {},
                onRetry = {},
                onOpenToday = {},
                onSetupTracking = {},
            ),
        )

        composeRule.onNodeWithText("Restore from a backup").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()
        assertTrue(backs)
        composeRule.onNodeWithTag("restore_choose_file").performClick()
        assertTrue(another)
    }

    @Test
    fun `non-empty database uses the hold-to-confirm button instead of the plain restore button`() {
        setContent(RestoreSampleData.summaryReplaces)

        composeRule.onNodeWithTag("restore_hold").assertIsDisplayed()
        composeRule.onNodeWithText("Hold to replace all data").assertIsDisplayed()
        composeRule.onNodeWithText("Press and hold for 2 seconds. Letting go stops it.")
            .assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithTag("restore_do_restore").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `empty database uses the plain primary restore button with no hold`() {
        setContent(RestoreSampleData.summaryEmpty)

        composeRule.onNodeWithTag("restore_do_restore").assertIsDisplayed()
        composeRule.onNodeWithText("Restore").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithTag("restore_hold").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("Hold to replace all data").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `non-empty database shows the stronger replaces-your-records warning instead of the empty sentence`() {
        setContent(RestoreSampleData.summaryReplaces)

        composeRule.onNodeWithTag("restore_replaces_warning").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("This replaces your records").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Your stays, documents and trips on this phone are replaced by the backup. This cannot be undone.",
        ).assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText(
                "This phone has no data yet, so nothing is overwritten.",
            ).fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `summary warnings list missing evidence and the first broken chain day`() {
        setContent(RestoreSampleData.summaryWarning)

        composeRule.onNodeWithTag("restore_evidence_warning").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("2 evidence files are missing").assertIsDisplayed()
        composeRule.onNodeWithText("The records come back without those files.").assertIsDisplayed()
        composeRule.onNodeWithTag("restore_chain_warning").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Integrity chain broken from 14 Oct 2026").assertIsDisplayed()
        composeRule.onNodeWithText(
            "You can still restore. Pings after that date cannot be shown as unchanged.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("1,204", substring = true).assertExists()
    }

    @Test
    fun `summary of an older backup says it has no settings and shows its real format`() {
        setContent(RestoreSampleData.summaryOldSettings)

        composeRule.onNodeWithText("Format v8 · exported 15 Dec 2026", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithTag("restore_settings_notice").performScrollTo()
        composeRule.onNodeWithText("This backup has no settings").assertIsDisplayed()
        composeRule.onNodeWithText(
            "It was made before backups included settings. Your records come back; set your settings up again.",
        ).assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("Settings come back too").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `checking screen has cancel and back paths`() {
        var cancelled = false
        var backs = false
        setContent(
            RestoreSampleData.checking,
            RestoreActions(
                onBack = { backs = true },
                onCancelChecking = { cancelled = true },
                onChooseAnotherFile = {},
                onRestore = {},
                onRetry = {},
                onOpenToday = {},
                onSetupTracking = {},
            ),
        )

        composeRule.onNodeWithText("Checking the backup…").assertIsDisplayed()
        composeRule.onNodeWithText("Nothing is changed while NomadTrack reads the file.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("restore_progress").assertIsDisplayed()
        composeRule.onNodeWithTag("restore_cancel").performClick()
        assertTrue(cancelled)
        composeRule.onNodeWithContentDescription("Back").performClick()
        assertTrue(backs)
    }

    @Test
    fun `restoring screen disables back and has no cancel action`() {
        setContent(RestoreSampleData.restoring)

        composeRule.onNodeWithText("Restoring…").assertIsDisplayed()
        composeRule.onNodeWithText("Keep the app open. This takes a few seconds.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("12 stays, 17 crossings, 2 documents, 1 planned trip")
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").assertIsNotEnabled()
        assertTrue(
            composeRule.onAllNodesWithText("Cancel").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `done screen shows counts tracking notice settings notice and both actions`() {
        var today = false
        var setup = false
        setContent(
            RestoreSampleData.done,
            RestoreActions(
                onBack = {},
                onCancelChecking = {},
                onChooseAnotherFile = {},
                onRestore = {},
                onRetry = {},
                onOpenToday = { today = true },
                onSetupTracking = { setup = true },
            ),
        )

        composeRule.onNodeWithText("Backup restored").assertIsDisplayed()
        composeRule.onNodeWithText("Your records are back on this phone.").assertIsDisplayed()
        composeRule.onNodeWithText("Tracking needs permission again").performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(
            "Tracking was on in this backup. NomadTrack records nothing new until you turn tracking on again on this phone.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Settings come back too").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Not part of a backup").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("restore_open_today").performClick()
        assertTrue(today)
        composeRule.onNodeWithTag("restore_setup_tracking").performClick()
        assertTrue(setup)
    }

    @Test
    fun `done screen hides tracking notice when restored settings did not have tracking on`() {
        setContent(
            RestoreSampleData.done.copy(
                inspection = RestoreSampleData.done.inspection.copy(trackingEnabled = false),
            ),
        )
        assertTrue(
            composeRule.onAllNodesWithTag("restore_tracking_notice").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `done screen for an older backup shows the no-settings notice`() {
        setContent(RestoreSampleData.doneOldSettings)
        composeRule.onNodeWithText("This backup has no settings").performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `failure screen shows calm copy recommended action and collapsed copyable technical details`() {
        var retried = false
        var back = false
        setContent(
            RestoreSampleData.storageFailure,
            RestoreActions(
                onBack = { back = true },
                onCancelChecking = {},
                onChooseAnotherFile = {},
                onRestore = {},
                onRetry = { retried = true },
                onOpenToday = {},
                onSetupTracking = {},
            ),
        )

        composeRule.onNodeWithText("Not enough storage").assertIsDisplayed()
        composeRule.onNodeWithText("NomadTrack stopped because this phone ran out of space.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Your data").assertIsDisplayed()
        composeRule.onNodeWithText("The restore was undone. This phone still has no data.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Your backup file").assertIsDisplayed()
        composeRule.onNodeWithText("Your backup file is untouched.").assertIsDisplayed()
        composeRule.onNodeWithText("What to do").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "Free up some space (delete photos, videos or apps you no longer need), then try again.",
        ).performScrollTo().assertIsDisplayed()

        assertTrue(
            composeRule.onAllNodesWithText("java.io.IOException: No space left on device (ENOSPC)")
                .fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithTag("restore_problem_tech").performScrollTo().performClick()
        composeRule.onNodeWithText("java.io.IOException: No space left on device (ENOSPC)")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Copy").performClick()
        val clipboard = RuntimeEnvironment.getApplication()
            .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals(
            "java.io.IOException: No space left on device (ENOSPC)",
            clipboard.primaryClip?.getItemAt(0)?.text?.toString(),
        )

        composeRule.onNodeWithTag("restore_problem_primary").performClick()
        assertTrue(retried)
        composeRule.onNodeWithTag("restore_problem_start").performClick()
        assertTrue(back)
    }

    @Test
    fun `file-picker failures use the right primary action and wording`() {
        var chosen = false
        setContent(
            RestoreSampleData.invalidFailure,
            RestoreActions(
                onBack = {},
                onCancelChecking = {},
                onChooseAnotherFile = { chosen = true },
                onRestore = {},
                onRetry = {},
                onOpenToday = {},
                onSetupTracking = {},
            ),
        )
        composeRule.onNodeWithText("This is not a readable backup").assertIsDisplayed()
        composeRule.onNodeWithText("Choose another file").assertIsDisplayed()
        composeRule.onNodeWithTag("restore_problem_primary").performClick()
        assertTrue(chosen)
    }

    @Test
    fun `unreadable file asks to choose the file again`() {
        setContent(RestoreSampleData.accessFailure)
        composeRule.onNodeWithText("The file can’t be opened").assertIsDisplayed()
        composeRule.onNodeWithText("Choose the file again").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Choose the file again from the file picker. If it is in a cloud app, download it to this phone first.",
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `newer format names both versions in the body and technical details`() {
        setContent(RestoreSampleData.newerFailure)
        composeRule.onNodeWithText("Made by a newer version").assertIsDisplayed()
        composeRule.onNodeWithText(
            "This backup uses format v99. This version of NomadTrack reads up to v9.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Update NomadTrack, then try again.")
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("restore_problem_tech").performScrollTo().performClick()
        composeRule.onNodeWithText(
            "Format v99 is newer than this app understands (up to v9)",
        ).assertIsDisplayed()
    }

    @Test
    fun `technical details exposes collapsed and expanded state`() {
        setContent(RestoreSampleData.storageFailure)

        val details = composeRule.onNodeWithTag("restore_problem_tech")
        details.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        details.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))

        details.performScrollTo().performClick()
        details.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))

        details.performClick()
        details.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
    }

    @Test
    fun `no-data failure has no technical details expander`() {
        setContent(RestoreSampleData.noDataFailure)
        composeRule.onNodeWithText("This backup holds no data").assertIsDisplayed()
        composeRule.onNodeWithText("Nothing was changed. This phone still has no data.")
            .assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithTag("restore_problem_tech").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `unknown failure is danger and retryable with its real error`() {
        setContent(RestoreSampleData.unknownFailure)
        composeRule.onNodeWithText("Something went wrong").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").assertIsDisplayed()
        composeRule.onNodeWithTag("restore_problem_tech").performScrollTo().performClick()
        composeRule.onNodeWithText(
            "java.lang.IllegalStateException: stay 14 references unknown crossing 31",
        ).assertIsDisplayed()
    }

    @Test
    fun `talkback order on the summary matches the mockup`() {
        setContent(RestoreSampleData.summaryEmpty)
        assertOrder(
            "restore_file",
            "restore_readable_card",
            "restore_empty_data",
            "restore_contains",
            "restore_rows",
            "restore_settings_notice",
            "restore_not_part_notice",
        )
    }

    @Test
    fun `talkback order on a failure matches the mockup`() {
        setContent(RestoreSampleData.storageFailure)
        assertOrder(
            "restore_problem_badge",
            "restore_problem_title",
            "restore_problem_body",
            "restore_problem_card",
            "restore_problem_tech",
        )
    }

    @Test
    fun `talkback order on done matches the mockup`() {
        setContent(RestoreSampleData.done)
        assertOrder(
            "restore_done_badge",
            "restore_done_title",
            "restore_done_body",
            "restore_done_summary",
            "restore_tracking_notice",
            "restore_settings_notice",
            "restore_not_part_notice",
        )
    }


    @Test
    fun `file name wraps at hyphens without splitting numbers at 2x font`() {
        setContent(RestoreSampleData.summaryLongName, fontScale = 2f)

        val name = RestoreSampleData.longFileName
        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(name)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        val layout = results.single()
        val lines = (0 until layout.lineCount).map { line ->
            name.substring(layout.getLineStart(line), layout.getLineEnd(line))
        }

        assertTrue("long file name must wrap", lines.size > 1)
        assertEquals(name, lines.joinToString(""))
        lines.dropLast(1).forEach { line ->
            assertTrue("line '$line' must break at a hyphen", line.endsWith("-"))
        }
    }

    @Test
    fun `standard file name wraps at hyphens without splitting a number at 2x font`() {
        setContent(RestoreSampleData.summaryEmpty, fontScale = 2f)

        val name = RestoreSampleData.fileName
        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(name)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        val layout = results.single()
        val lines = (0 until layout.lineCount).map { line ->
            name.substring(layout.getLineStart(line), layout.getLineEnd(line))
        }

        assertTrue("standard file name must wrap at 2x", lines.size > 1)
        assertEquals(name, lines.joinToString(""))
        lines.dropLast(1).forEach { line ->
            assertTrue("line '$line' must break at a hyphen", line.endsWith("-"))
        }
    }

    @Test
    fun `large font keeps the primary actions visible and the content scrollable`() {
        setContent(RestoreSampleData.summaryEmpty, fontScale = 2f)

        composeRule.onNodeWithTag("restore_do_restore").assertIsDisplayed()
        composeRule.onNodeWithTag("restore_another").assertIsDisplayed()
        composeRule.onNodeWithTag("restore_readable_card").assertIsDisplayed()
        composeRule.onNodeWithTag("restore_not_part_notice").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `large font keeps failure actions visible and technical details reachable`() {
        setContent(RestoreSampleData.storageFailure, fontScale = 2f)

        composeRule.onNodeWithTag("restore_problem_title").assertIsDisplayed()
        composeRule.onNodeWithTag("restore_problem_primary").assertIsDisplayed()
        composeRule.onNodeWithTag("restore_problem_start").assertIsDisplayed()
        composeRule.onNodeWithTag("restore_problem_tech").performScrollTo().performClick()
        composeRule.onNodeWithText("Copy").performScrollTo().assertIsDisplayed()
    }

    private fun assertOrder(vararg tags: String) {
        val tops = tags.map { tag ->
            composeRule.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y
        }
        for (i in 1 until tops.size) {
            assertTrue(
                "${tags[i - 1]} (${tops[i - 1]}) must be above ${tags[i]} (${tops[i]})",
                tops[i - 1] < tops[i],
            )
        }
    }
}
