package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.model.RestoreUiState
import com.fahrnerlabs.nomadtrack.ui.screens.OnboardingWelcomeScreen
import com.fahrnerlabs.nomadtrack.ui.screens.RestoreActions
import com.fahrnerlabs.nomadtrack.ui.screens.RestoreScreen
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.util.Locale
import java.util.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Goldens for the one restore flow and the onboarding welcome choices:
 * every FAH-690 state in en and de, at default and 200 % font scale, in the
 * light and dark pair.
 */
private val noopRestoreActions = RestoreActions(
    onBack = {},
    onCancelChecking = {},
    onChooseAnotherFile = {},
    onRestore = {},
    onRetry = {},
    onOpenToday = {},
    onSetupTracking = {},
)

private fun restoreState(name: String): RestoreUiState = when (name) {
    "checking" -> RestoreSampleData.checking
    "summary_default" -> RestoreSampleData.summaryEmpty
    "summary_warning" -> RestoreSampleData.summaryWarning
    "summary_no_settings" -> RestoreSampleData.summaryOldSettings
    "summary_replaces" -> RestoreSampleData.summaryReplaces
    "summary_long_name" -> RestoreSampleData.summaryLongName
    "restoring" -> RestoreSampleData.restoring
    "done" -> RestoreSampleData.done
    "done_no_settings" -> RestoreSampleData.doneOldSettings
    "failure_storage", "failure_storage_open" -> RestoreSampleData.storageFailure
    "failure_access" -> RestoreSampleData.accessFailure
    "failure_invalid" -> RestoreSampleData.invalidFailure
    "failure_empty_file" -> RestoreSampleData.emptyFileFailure
    "failure_newer" -> RestoreSampleData.newerFailure
    "failure_no_data" -> RestoreSampleData.noDataFailure
    "failure_unknown" -> RestoreSampleData.unknownFailure
    else -> error("unknown restore state: $name")
}

private fun restoreContent(stateName: String): @Composable () -> Unit = {
    when (stateName) {
        "welcome_default" -> OnboardingWelcomeScreen(
            hasData = false,
            onStartFresh = {},
            onRestore = {},
        )
        "welcome_has_data" -> OnboardingWelcomeScreen(
            hasData = true,
            onStartFresh = {},
            onRestore = {},
        )
        else -> RestoreScreen(
            ui = restoreState(stateName),
            actions = noopRestoreActions,
        )
    }
}

private fun ComposeContentTestRule.captureGolden(
    fileName: String,
    stateName: String,
    darkTheme: Boolean,
    fontScale: Float,
) {
    setContent {
        val baseDensity = LocalDensity.current
        NomadTrackTheme(darkTheme = darkTheme) {
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
            ) {
                restoreContent(stateName)()
            }
        }
    }
    if (stateName.endsWith("_open")) {
        onNodeWithTag("restore_problem_tech").performClick()
    }
    waitForIdle()
    onRoot().captureRoboImage("$fileName.png")
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class RestoreScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previousTimeZone: TimeZone
    private lateinit var previousLocale: Locale

    @Before
    fun pinTimeZoneAndLocale() {
        previousTimeZone = TimeZone.getDefault()
        previousLocale = Locale.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        Locale.setDefault(Locale.US)
    }

    @After
    fun restoreTimeZoneAndLocale() {
        TimeZone.setDefault(previousTimeZone)
        Locale.setDefault(previousLocale)
    }

    @Test
    fun welcome_default_en_default_light() = composeRule.captureGolden(
        "restore_welcome_default_en_default_light",
        "welcome_default",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun welcome_default_en_default_dark() = composeRule.captureGolden(
        "restore_welcome_default_en_default_dark",
        "welcome_default",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun welcome_default_en_large_light() = composeRule.captureGolden(
        "restore_welcome_default_en_large_light",
        "welcome_default",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun welcome_default_en_large_dark() = composeRule.captureGolden(
        "restore_welcome_default_en_large_dark",
        "welcome_default",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun welcome_has_data_en_default_light() = composeRule.captureGolden(
        "restore_welcome_has_data_en_default_light",
        "welcome_has_data",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun welcome_has_data_en_default_dark() = composeRule.captureGolden(
        "restore_welcome_has_data_en_default_dark",
        "welcome_has_data",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun welcome_has_data_en_large_light() = composeRule.captureGolden(
        "restore_welcome_has_data_en_large_light",
        "welcome_has_data",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun welcome_has_data_en_large_dark() = composeRule.captureGolden(
        "restore_welcome_has_data_en_large_dark",
        "welcome_has_data",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun checking_en_default_light() = composeRule.captureGolden(
        "restore_checking_en_default_light",
        "checking",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun checking_en_default_dark() = composeRule.captureGolden(
        "restore_checking_en_default_dark",
        "checking",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun checking_en_large_light() = composeRule.captureGolden(
        "restore_checking_en_large_light",
        "checking",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun checking_en_large_dark() = composeRule.captureGolden(
        "restore_checking_en_large_dark",
        "checking",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun summary_default_en_default_light() = composeRule.captureGolden(
        "restore_summary_default_en_default_light",
        "summary_default",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun summary_default_en_default_dark() = composeRule.captureGolden(
        "restore_summary_default_en_default_dark",
        "summary_default",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun summary_default_en_large_light() = composeRule.captureGolden(
        "restore_summary_default_en_large_light",
        "summary_default",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun summary_default_en_large_dark() = composeRule.captureGolden(
        "restore_summary_default_en_large_dark",
        "summary_default",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun summary_long_name_en_large_light() = composeRule.captureGolden(
        "restore_summary_long_name_en_large_light",
        "summary_long_name",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun summary_long_name_en_large_dark() = composeRule.captureGolden(
        "restore_summary_long_name_en_large_dark",
        "summary_long_name",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun summary_warning_en_default_light() = composeRule.captureGolden(
        "restore_summary_warning_en_default_light",
        "summary_warning",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun summary_warning_en_default_dark() = composeRule.captureGolden(
        "restore_summary_warning_en_default_dark",
        "summary_warning",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun summary_warning_en_large_light() = composeRule.captureGolden(
        "restore_summary_warning_en_large_light",
        "summary_warning",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun summary_warning_en_large_dark() = composeRule.captureGolden(
        "restore_summary_warning_en_large_dark",
        "summary_warning",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun summary_no_settings_en_default_light() = composeRule.captureGolden(
        "restore_summary_no_settings_en_default_light",
        "summary_no_settings",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun summary_no_settings_en_default_dark() = composeRule.captureGolden(
        "restore_summary_no_settings_en_default_dark",
        "summary_no_settings",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun summary_no_settings_en_large_light() = composeRule.captureGolden(
        "restore_summary_no_settings_en_large_light",
        "summary_no_settings",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun summary_no_settings_en_large_dark() = composeRule.captureGolden(
        "restore_summary_no_settings_en_large_dark",
        "summary_no_settings",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun summary_replaces_en_default_light() = composeRule.captureGolden(
        "restore_summary_replaces_en_default_light",
        "summary_replaces",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun summary_replaces_en_default_dark() = composeRule.captureGolden(
        "restore_summary_replaces_en_default_dark",
        "summary_replaces",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun summary_replaces_en_large_light() = composeRule.captureGolden(
        "restore_summary_replaces_en_large_light",
        "summary_replaces",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun summary_replaces_en_large_dark() = composeRule.captureGolden(
        "restore_summary_replaces_en_large_dark",
        "summary_replaces",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun restoring_en_default_light() = composeRule.captureGolden(
        "restore_restoring_en_default_light",
        "restoring",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun restoring_en_default_dark() = composeRule.captureGolden(
        "restore_restoring_en_default_dark",
        "restoring",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun restoring_en_large_light() = composeRule.captureGolden(
        "restore_restoring_en_large_light",
        "restoring",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun restoring_en_large_dark() = composeRule.captureGolden(
        "restore_restoring_en_large_dark",
        "restoring",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun done_en_default_light() = composeRule.captureGolden(
        "restore_done_en_default_light",
        "done",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun done_en_default_dark() = composeRule.captureGolden(
        "restore_done_en_default_dark",
        "done",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun done_en_large_light() = composeRule.captureGolden(
        "restore_done_en_large_light",
        "done",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun done_en_large_dark() = composeRule.captureGolden(
        "restore_done_en_large_dark",
        "done",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun done_no_settings_en_default_light() = composeRule.captureGolden(
        "restore_done_no_settings_en_default_light",
        "done_no_settings",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun done_no_settings_en_default_dark() = composeRule.captureGolden(
        "restore_done_no_settings_en_default_dark",
        "done_no_settings",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun done_no_settings_en_large_light() = composeRule.captureGolden(
        "restore_done_no_settings_en_large_light",
        "done_no_settings",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun done_no_settings_en_large_dark() = composeRule.captureGolden(
        "restore_done_no_settings_en_large_dark",
        "done_no_settings",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_storage_en_default_light() = composeRule.captureGolden(
        "restore_failure_storage_en_default_light",
        "failure_storage",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_storage_en_default_dark() = composeRule.captureGolden(
        "restore_failure_storage_en_default_dark",
        "failure_storage",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_storage_en_large_light() = composeRule.captureGolden(
        "restore_failure_storage_en_large_light",
        "failure_storage",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_storage_en_large_dark() = composeRule.captureGolden(
        "restore_failure_storage_en_large_dark",
        "failure_storage",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_storage_open_en_default_light() = composeRule.captureGolden(
        "restore_failure_storage_open_en_default_light",
        "failure_storage_open",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_storage_open_en_default_dark() = composeRule.captureGolden(
        "restore_failure_storage_open_en_default_dark",
        "failure_storage_open",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_storage_open_en_large_light() = composeRule.captureGolden(
        "restore_failure_storage_open_en_large_light",
        "failure_storage_open",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_storage_open_en_large_dark() = composeRule.captureGolden(
        "restore_failure_storage_open_en_large_dark",
        "failure_storage_open",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_access_en_default_light() = composeRule.captureGolden(
        "restore_failure_access_en_default_light",
        "failure_access",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_access_en_default_dark() = composeRule.captureGolden(
        "restore_failure_access_en_default_dark",
        "failure_access",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_access_en_large_light() = composeRule.captureGolden(
        "restore_failure_access_en_large_light",
        "failure_access",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_access_en_large_dark() = composeRule.captureGolden(
        "restore_failure_access_en_large_dark",
        "failure_access",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_invalid_en_default_light() = composeRule.captureGolden(
        "restore_failure_invalid_en_default_light",
        "failure_invalid",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_invalid_en_default_dark() = composeRule.captureGolden(
        "restore_failure_invalid_en_default_dark",
        "failure_invalid",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_invalid_en_large_light() = composeRule.captureGolden(
        "restore_failure_invalid_en_large_light",
        "failure_invalid",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_invalid_en_large_dark() = composeRule.captureGolden(
        "restore_failure_invalid_en_large_dark",
        "failure_invalid",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_empty_file_en_default_light() = composeRule.captureGolden(
        "restore_failure_empty_file_en_default_light",
        "failure_empty_file",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_empty_file_en_default_dark() = composeRule.captureGolden(
        "restore_failure_empty_file_en_default_dark",
        "failure_empty_file",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_empty_file_en_large_light() = composeRule.captureGolden(
        "restore_failure_empty_file_en_large_light",
        "failure_empty_file",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_empty_file_en_large_dark() = composeRule.captureGolden(
        "restore_failure_empty_file_en_large_dark",
        "failure_empty_file",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_newer_en_default_light() = composeRule.captureGolden(
        "restore_failure_newer_en_default_light",
        "failure_newer",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_newer_en_default_dark() = composeRule.captureGolden(
        "restore_failure_newer_en_default_dark",
        "failure_newer",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_newer_en_large_light() = composeRule.captureGolden(
        "restore_failure_newer_en_large_light",
        "failure_newer",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_newer_en_large_dark() = composeRule.captureGolden(
        "restore_failure_newer_en_large_dark",
        "failure_newer",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_no_data_en_default_light() = composeRule.captureGolden(
        "restore_failure_no_data_en_default_light",
        "failure_no_data",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_no_data_en_default_dark() = composeRule.captureGolden(
        "restore_failure_no_data_en_default_dark",
        "failure_no_data",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_no_data_en_large_light() = composeRule.captureGolden(
        "restore_failure_no_data_en_large_light",
        "failure_no_data",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_no_data_en_large_dark() = composeRule.captureGolden(
        "restore_failure_no_data_en_large_dark",
        "failure_no_data",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_unknown_en_default_light() = composeRule.captureGolden(
        "restore_failure_unknown_en_default_light",
        "failure_unknown",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_unknown_en_default_dark() = composeRule.captureGolden(
        "restore_failure_unknown_en_default_dark",
        "failure_unknown",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_unknown_en_large_light() = composeRule.captureGolden(
        "restore_failure_unknown_en_large_light",
        "failure_unknown",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_unknown_en_large_dark() = composeRule.captureGolden(
        "restore_failure_unknown_en_large_dark",
        "failure_unknown",
        darkTheme = true,
        fontScale = 2f,
    )

}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-rDE-w411dp-h891dp-420dpi", application = Application::class)
class RestoreScreenshotDeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previousTimeZone: TimeZone
    private lateinit var previousLocale: Locale

    @Before
    fun pinTimeZoneAndLocale() {
        previousTimeZone = TimeZone.getDefault()
        previousLocale = Locale.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        Locale.setDefault(Locale.GERMANY)
    }

    @After
    fun restoreTimeZoneAndLocale() {
        TimeZone.setDefault(previousTimeZone)
        Locale.setDefault(previousLocale)
    }

    @Test
    fun welcome_default_de_default_light() = composeRule.captureGolden(
        "restore_welcome_default_de_default_light",
        "welcome_default",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun welcome_default_de_default_dark() = composeRule.captureGolden(
        "restore_welcome_default_de_default_dark",
        "welcome_default",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun welcome_default_de_large_light() = composeRule.captureGolden(
        "restore_welcome_default_de_large_light",
        "welcome_default",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun welcome_default_de_large_dark() = composeRule.captureGolden(
        "restore_welcome_default_de_large_dark",
        "welcome_default",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun welcome_has_data_de_default_light() = composeRule.captureGolden(
        "restore_welcome_has_data_de_default_light",
        "welcome_has_data",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun welcome_has_data_de_default_dark() = composeRule.captureGolden(
        "restore_welcome_has_data_de_default_dark",
        "welcome_has_data",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun welcome_has_data_de_large_light() = composeRule.captureGolden(
        "restore_welcome_has_data_de_large_light",
        "welcome_has_data",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun welcome_has_data_de_large_dark() = composeRule.captureGolden(
        "restore_welcome_has_data_de_large_dark",
        "welcome_has_data",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun checking_de_default_light() = composeRule.captureGolden(
        "restore_checking_de_default_light",
        "checking",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun checking_de_default_dark() = composeRule.captureGolden(
        "restore_checking_de_default_dark",
        "checking",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun checking_de_large_light() = composeRule.captureGolden(
        "restore_checking_de_large_light",
        "checking",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun checking_de_large_dark() = composeRule.captureGolden(
        "restore_checking_de_large_dark",
        "checking",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun summary_default_de_default_light() = composeRule.captureGolden(
        "restore_summary_default_de_default_light",
        "summary_default",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun summary_default_de_default_dark() = composeRule.captureGolden(
        "restore_summary_default_de_default_dark",
        "summary_default",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun summary_default_de_large_light() = composeRule.captureGolden(
        "restore_summary_default_de_large_light",
        "summary_default",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun summary_default_de_large_dark() = composeRule.captureGolden(
        "restore_summary_default_de_large_dark",
        "summary_default",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun summary_long_name_de_large_light() = composeRule.captureGolden(
        "restore_summary_long_name_de_large_light",
        "summary_long_name",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun summary_long_name_de_large_dark() = composeRule.captureGolden(
        "restore_summary_long_name_de_large_dark",
        "summary_long_name",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun summary_warning_de_default_light() = composeRule.captureGolden(
        "restore_summary_warning_de_default_light",
        "summary_warning",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun summary_warning_de_default_dark() = composeRule.captureGolden(
        "restore_summary_warning_de_default_dark",
        "summary_warning",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun summary_warning_de_large_light() = composeRule.captureGolden(
        "restore_summary_warning_de_large_light",
        "summary_warning",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun summary_warning_de_large_dark() = composeRule.captureGolden(
        "restore_summary_warning_de_large_dark",
        "summary_warning",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun summary_no_settings_de_default_light() = composeRule.captureGolden(
        "restore_summary_no_settings_de_default_light",
        "summary_no_settings",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun summary_no_settings_de_default_dark() = composeRule.captureGolden(
        "restore_summary_no_settings_de_default_dark",
        "summary_no_settings",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun summary_no_settings_de_large_light() = composeRule.captureGolden(
        "restore_summary_no_settings_de_large_light",
        "summary_no_settings",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun summary_no_settings_de_large_dark() = composeRule.captureGolden(
        "restore_summary_no_settings_de_large_dark",
        "summary_no_settings",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun summary_replaces_de_default_light() = composeRule.captureGolden(
        "restore_summary_replaces_de_default_light",
        "summary_replaces",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun summary_replaces_de_default_dark() = composeRule.captureGolden(
        "restore_summary_replaces_de_default_dark",
        "summary_replaces",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun summary_replaces_de_large_light() = composeRule.captureGolden(
        "restore_summary_replaces_de_large_light",
        "summary_replaces",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun summary_replaces_de_large_dark() = composeRule.captureGolden(
        "restore_summary_replaces_de_large_dark",
        "summary_replaces",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun restoring_de_default_light() = composeRule.captureGolden(
        "restore_restoring_de_default_light",
        "restoring",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun restoring_de_default_dark() = composeRule.captureGolden(
        "restore_restoring_de_default_dark",
        "restoring",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun restoring_de_large_light() = composeRule.captureGolden(
        "restore_restoring_de_large_light",
        "restoring",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun restoring_de_large_dark() = composeRule.captureGolden(
        "restore_restoring_de_large_dark",
        "restoring",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun done_de_default_light() = composeRule.captureGolden(
        "restore_done_de_default_light",
        "done",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun done_de_default_dark() = composeRule.captureGolden(
        "restore_done_de_default_dark",
        "done",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun done_de_large_light() = composeRule.captureGolden(
        "restore_done_de_large_light",
        "done",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun done_de_large_dark() = composeRule.captureGolden(
        "restore_done_de_large_dark",
        "done",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun done_no_settings_de_default_light() = composeRule.captureGolden(
        "restore_done_no_settings_de_default_light",
        "done_no_settings",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun done_no_settings_de_default_dark() = composeRule.captureGolden(
        "restore_done_no_settings_de_default_dark",
        "done_no_settings",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun done_no_settings_de_large_light() = composeRule.captureGolden(
        "restore_done_no_settings_de_large_light",
        "done_no_settings",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun done_no_settings_de_large_dark() = composeRule.captureGolden(
        "restore_done_no_settings_de_large_dark",
        "done_no_settings",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_storage_de_default_light() = composeRule.captureGolden(
        "restore_failure_storage_de_default_light",
        "failure_storage",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_storage_de_default_dark() = composeRule.captureGolden(
        "restore_failure_storage_de_default_dark",
        "failure_storage",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_storage_de_large_light() = composeRule.captureGolden(
        "restore_failure_storage_de_large_light",
        "failure_storage",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_storage_de_large_dark() = composeRule.captureGolden(
        "restore_failure_storage_de_large_dark",
        "failure_storage",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_storage_open_de_default_light() = composeRule.captureGolden(
        "restore_failure_storage_open_de_default_light",
        "failure_storage_open",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_storage_open_de_default_dark() = composeRule.captureGolden(
        "restore_failure_storage_open_de_default_dark",
        "failure_storage_open",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_storage_open_de_large_light() = composeRule.captureGolden(
        "restore_failure_storage_open_de_large_light",
        "failure_storage_open",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_storage_open_de_large_dark() = composeRule.captureGolden(
        "restore_failure_storage_open_de_large_dark",
        "failure_storage_open",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_access_de_default_light() = composeRule.captureGolden(
        "restore_failure_access_de_default_light",
        "failure_access",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_access_de_default_dark() = composeRule.captureGolden(
        "restore_failure_access_de_default_dark",
        "failure_access",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_access_de_large_light() = composeRule.captureGolden(
        "restore_failure_access_de_large_light",
        "failure_access",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_access_de_large_dark() = composeRule.captureGolden(
        "restore_failure_access_de_large_dark",
        "failure_access",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_invalid_de_default_light() = composeRule.captureGolden(
        "restore_failure_invalid_de_default_light",
        "failure_invalid",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_invalid_de_default_dark() = composeRule.captureGolden(
        "restore_failure_invalid_de_default_dark",
        "failure_invalid",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_invalid_de_large_light() = composeRule.captureGolden(
        "restore_failure_invalid_de_large_light",
        "failure_invalid",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_invalid_de_large_dark() = composeRule.captureGolden(
        "restore_failure_invalid_de_large_dark",
        "failure_invalid",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_empty_file_de_default_light() = composeRule.captureGolden(
        "restore_failure_empty_file_de_default_light",
        "failure_empty_file",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_empty_file_de_default_dark() = composeRule.captureGolden(
        "restore_failure_empty_file_de_default_dark",
        "failure_empty_file",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_empty_file_de_large_light() = composeRule.captureGolden(
        "restore_failure_empty_file_de_large_light",
        "failure_empty_file",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_empty_file_de_large_dark() = composeRule.captureGolden(
        "restore_failure_empty_file_de_large_dark",
        "failure_empty_file",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_newer_de_default_light() = composeRule.captureGolden(
        "restore_failure_newer_de_default_light",
        "failure_newer",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_newer_de_default_dark() = composeRule.captureGolden(
        "restore_failure_newer_de_default_dark",
        "failure_newer",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_newer_de_large_light() = composeRule.captureGolden(
        "restore_failure_newer_de_large_light",
        "failure_newer",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_newer_de_large_dark() = composeRule.captureGolden(
        "restore_failure_newer_de_large_dark",
        "failure_newer",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_no_data_de_default_light() = composeRule.captureGolden(
        "restore_failure_no_data_de_default_light",
        "failure_no_data",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_no_data_de_default_dark() = composeRule.captureGolden(
        "restore_failure_no_data_de_default_dark",
        "failure_no_data",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_no_data_de_large_light() = composeRule.captureGolden(
        "restore_failure_no_data_de_large_light",
        "failure_no_data",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_no_data_de_large_dark() = composeRule.captureGolden(
        "restore_failure_no_data_de_large_dark",
        "failure_no_data",
        darkTheme = true,
        fontScale = 2f,
    )

    @Test
    fun failure_unknown_de_default_light() = composeRule.captureGolden(
        "restore_failure_unknown_de_default_light",
        "failure_unknown",
        darkTheme = false,
        fontScale = 1f,
    )

    @Test
    fun failure_unknown_de_default_dark() = composeRule.captureGolden(
        "restore_failure_unknown_de_default_dark",
        "failure_unknown",
        darkTheme = true,
        fontScale = 1f,
    )

    @Test
    fun failure_unknown_de_large_light() = composeRule.captureGolden(
        "restore_failure_unknown_de_large_light",
        "failure_unknown",
        darkTheme = false,
        fontScale = 2f,
    )

    @Test
    fun failure_unknown_de_large_dark() = composeRule.captureGolden(
        "restore_failure_unknown_de_large_dark",
        "failure_unknown",
        darkTheme = true,
        fontScale = 2f,
    )

}
