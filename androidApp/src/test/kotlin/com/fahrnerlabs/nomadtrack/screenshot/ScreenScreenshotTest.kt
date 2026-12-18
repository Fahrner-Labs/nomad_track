package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.model.OverviewSampleData
import com.fahrnerlabs.nomadtrack.ui.model.StatsUiState
import com.fahrnerlabs.nomadtrack.ui.screens.OverviewScreen
import com.fahrnerlabs.nomadtrack.ui.screens.OverviewScreenActions
import com.fahrnerlabs.nomadtrack.ui.screens.RemindersAndWarningsActions
import com.fahrnerlabs.nomadtrack.ui.screens.RemindersAndWarningsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.SettingsActions
import com.fahrnerlabs.nomadtrack.ui.screens.SettingsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.SettingsUi
import com.fahrnerlabs.nomadtrack.ui.screens.StatsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.StatsScreenActions
import com.fahrnerlabs.nomadtrack.ui.screens.StaysScreen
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
 * Golden screenshots of the main screens in both themes.
 *
 * Record with `./gradlew :androidApp:recordRoborazziDebug`; the gate runs
 * `verifyRoborazziDebug` and fails on any pixel change, so a deliberate UI
 * change commits the re-recorded PNGs under `androidApp/src/test/screenshots`.
 *
 * The real Application is replaced so these screen tests start from an empty,
 * Koin-free slate.
 *
 * The goldens depend on the date formatters, which read the default time zone and
 * locale. Both are pinned for each test and restored afterwards so a run on a
 * machine with another zone or language still produces the same pixels; the app
 * itself keeps using the system defaults at runtime.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "en-rUS-w411dp-h891dp-420dpi",
    application = Application::class,
)
class ScreenScreenshotTest {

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
    fun overviewLight() = capture("overview_light", darkTheme = false) {
        OverviewScreen(
            state = OverviewSampleData.insideState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewDark() = capture("overview_dark", darkTheme = true) {
        OverviewScreen(
            state = OverviewSampleData.insideState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewOutsideLight() = capture("overview_outside_light", darkTheme = false) {
        OverviewScreen(
            state = OverviewSampleData.outsideState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewOutsideDark() = capture("overview_outside_dark", darkTheme = true) {
        OverviewScreen(
            state = OverviewSampleData.outsideState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewClearLight() = capture("overview_clear_light", darkTheme = false) {
        OverviewScreen(
            state = OverviewSampleData.clearState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewClearDark() = capture("overview_clear_dark", darkTheme = true) {
        OverviewScreen(
            state = OverviewSampleData.clearState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewLittleDataLight() = capture("overview_little_data_light", darkTheme = false) {
        OverviewScreen(
            state = OverviewSampleData.littleDataState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewLittleDataDark() = capture("overview_little_data_dark", darkTheme = true) {
        OverviewScreen(
            state = OverviewSampleData.littleDataState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewForecastSimpleLight() = capture("overview_forecast_simple_light", darkTheme = false) {
        OverviewScreen(
            state = OverviewSampleData.forecastSimpleState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewForecastSimpleDark() = capture("overview_forecast_simple_dark", darkTheme = true) {
        OverviewScreen(
            state = OverviewSampleData.forecastSimpleState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewForecastLimitReachedLight() = capture("overview_forecast_limit_reached_light", darkTheme = false) {
        OverviewScreen(
            state = OverviewSampleData.forecastLimitReachedState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewForecastLimitReachedDark() = capture("overview_forecast_limit_reached_dark", darkTheme = true) {
        OverviewScreen(
            state = OverviewSampleData.forecastLimitReachedState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewEmptyLight() = capture("overview_empty_light", darkTheme = false) {
        OverviewScreen(
            state = OverviewSampleData.emptyState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewEmptyDark() = capture("overview_empty_dark", darkTheme = true) {
        OverviewScreen(
            state = OverviewSampleData.emptyState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewLoadingLight() = capture("overview_loading_light", darkTheme = false) {
        OverviewScreen(
            state = OverviewSampleData.loadingState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewLoadingDark() = capture("overview_loading_dark", darkTheme = true) {
        OverviewScreen(
            state = OverviewSampleData.loadingState,
            busy = false,
            actions = overviewActions(),
            clock = OverviewSampleData.clock,
        )
    }

    private fun overviewActions() = OverviewScreenActions(
        onSeeAllStaysClick = {},
        on183DayCardClick = {},
        onSchengenCardClick = {},
        onStayClick = {},
        onCountryClick = {},
        onAddVisaClick = {},
        onBackupStatusClick = {},
        onWeakDaysClick = {},
        onVisaExpiryClick = {},
        onPersonalDocumentClick = {},
        onProfileClick = {},
        onSettingsClick = {},
        onCheckTrackingClick = {},
        onAddStay = { _, _, _, _, _ -> },
    )

    @Test
    fun staysLight() = capture("stays_light", darkTheme = false) {
        StaysScreen(
            state = ScreenshotSampleData.staysState,
            busy = false,
            onBack = {},
            onStayClick = {},
            onAddStay = { _, _, _, _, _ -> },
        )
    }

    @Test
    fun staysDark() = capture("stays_dark", darkTheme = true) {
        StaysScreen(
            state = ScreenshotSampleData.staysState,
            busy = false,
            onBack = {},
            onStayClick = {},
            onAddStay = { _, _, _, _, _ -> },
        )
    }

    @Test
    fun statsLight() = capture("stats_light", darkTheme = false) {
        statsScreen(ScreenshotSampleData.statsState)
    }

    @Test
    fun statsDark() = capture("stats_dark", darkTheme = true) {
        statsScreen(ScreenshotSampleData.statsState)
    }

    @Test
    fun statsLittleDataLight() = capture("stats_little_data_light", darkTheme = false) {
        statsScreen(ScreenshotSampleData.statsLittleDataState)
    }

    @Test
    fun statsLittleDataDark() = capture("stats_little_data_dark", darkTheme = true) {
        statsScreen(ScreenshotSampleData.statsLittleDataState)
    }

    @Test
    fun statsEmptyLight() = capture("stats_empty_light", darkTheme = false) {
        statsScreen(ScreenshotSampleData.statsEmptyState)
    }

    @Test
    fun statsEmptyDark() = capture("stats_empty_dark", darkTheme = true) {
        statsScreen(ScreenshotSampleData.statsEmptyState)
    }

    @Test
    fun statsLoadingLight() = capture("stats_loading_light", darkTheme = false) {
        statsScreen(ScreenshotSampleData.statsLoadingState)
    }

    @Test
    fun statsLoadingDark() = capture("stats_loading_dark", darkTheme = true) {
        statsScreen(ScreenshotSampleData.statsLoadingState)
    }

    @Test
    fun statsWarningLight() = capture("stats_warning_light", darkTheme = false) {
        statsScreen(ScreenshotSampleData.statsWarningState)
    }

    @Test
    fun statsWarningDark() = capture("stats_warning_dark", darkTheme = true) {
        statsScreen(ScreenshotSampleData.statsWarningState)
    }

    @Composable
    private fun statsScreen(state: StatsUiState) {
        StatsScreen(
            state = state,
            busy = false,
            actions = StatsScreenActions(
                onBack = {},
                onCheckTrackingClick = {},
                onAddStay = { _, _, _, _, _ -> },
            ),
        )
    }

    @Test
    fun settingsLight() = capture("settings_light", darkTheme = false) {
        SettingsScreen(
            ui = SettingsUi(
                isTrackingEnabled = true,
                hasAllPermissions = true,
                batteryOptimizationIgnored = true,
                useSimplifiedProjection = false,
                verboseLogging = false,
                appLockAvailable = true,
                appLockEnabled = false,
                appLockTimeout = ScreenshotSampleData.appLockTimeout,
                autoBackupEnabled = true,
                autoBackupIntervalDays = 7,
                autoBackupFolderLabel = "Documents/NomadTrack",
                exportInProgress = false,
                exportMessage = null,
                backupInProgress = false,
                backupMessage = null,
                appVersion = "1.0.0",
            ),
            actions = SettingsActions(
                onToggleTracking = {},
                onSetupTrackingClick = {},
                onDisableBatteryOptimizationClick = {},
                onUseSimplifiedProjectionChange = {},
                onVerboseLoggingChange = {},
                onAppLockEnabledChange = {},
                onAppLockTimeoutChange = {},
                onAutoBackupEnabledChange = {},
                onAutoBackupIntervalChange = {},
                onAutoBackupFolderClick = {},
                onDiagnosticsClick = {},
                onShareLogsClick = {},
                onAboutClick = {},
                onRemindersAndWarningsClick = {},
                onDeleteAllData = {},
                onExportCsvClick = {},
                onExportPdfClick = {},
                onBackupClick = {},
                onRestoreClick = {},
                onCheckBackupClick = {},
                onOpenExport = null,
                onOpenBackup = null,
                onBack = {},
            ),
        )
    }

    @Test
    fun remindersLight() = capture("reminders_light", darkTheme = false) {
        RemindersAndWarningsScreen(
            ui = ScreenshotSampleData.remindersUi,
            actions = remindersActions(),
        )
    }

    @Test
    fun remindersDark() = capture("reminders_dark", darkTheme = true) {
        RemindersAndWarningsScreen(
            ui = ScreenshotSampleData.remindersUi,
            actions = remindersActions(),
        )
    }

    private fun remindersActions() = RemindersAndWarningsActions(
        onWarningLeadChange = { _, _ -> },
        onResetWarningLeads = {},
        onDocumentRemindersChange = {},
        onVisaRemindersChange = {},
        onTripVisaRemindersChange = {},
        onLimitRemindersChange = {},
        onBack = {},
    )

    @Test
    fun settingsDark() = capture("settings_dark", darkTheme = true) {
        SettingsScreen(
            ui = SettingsUi(
                isTrackingEnabled = true,
                hasAllPermissions = true,
                batteryOptimizationIgnored = true,
                useSimplifiedProjection = false,
                verboseLogging = false,
                appLockAvailable = true,
                appLockEnabled = false,
                appLockTimeout = ScreenshotSampleData.appLockTimeout,
                autoBackupEnabled = true,
                autoBackupIntervalDays = 7,
                autoBackupFolderLabel = "Documents/NomadTrack",
                exportInProgress = false,
                exportMessage = null,
                backupInProgress = false,
                backupMessage = null,
                appVersion = "1.0.0",
            ),
            actions = SettingsActions(
                onToggleTracking = {},
                onSetupTrackingClick = {},
                onDisableBatteryOptimizationClick = {},
                onUseSimplifiedProjectionChange = {},
                onVerboseLoggingChange = {},
                onAppLockEnabledChange = {},
                onAppLockTimeoutChange = {},
                onAutoBackupEnabledChange = {},
                onAutoBackupIntervalChange = {},
                onAutoBackupFolderClick = {},
                onDiagnosticsClick = {},
                onShareLogsClick = {},
                onAboutClick = {},
                onRemindersAndWarningsClick = {},
                onDeleteAllData = {},
                onExportCsvClick = {},
                onExportPdfClick = {},
                onBackupClick = {},
                onRestoreClick = {},
                onCheckBackupClick = {},
                onOpenExport = null,
                onOpenBackup = null,
                onBack = {},
            ),
        )
    }


    private fun capture(
        name: String,
        darkTheme: Boolean,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = darkTheme) {
                content()
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("$name.png")
    }
}
