package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.model.OverviewSampleData
import com.fahrnerlabs.nomadtrack.ui.screens.OverviewScreen
import com.fahrnerlabs.nomadtrack.ui.screens.ProfileScreen
import com.fahrnerlabs.nomadtrack.ui.screens.SettingsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.StatsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.StaysScreen
import com.fahrnerlabs.nomadtrack.ui.screens.VisasScreen
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.github.takahirom.roborazzi.captureRoboImage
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
 * The real Application is replaced: its onCreate wires MapLibre, whose native
 * library does not exist in a JVM test, and none of these screens need it.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "w411dp-h891dp-420dpi",
    application = Application::class,
)
class ScreenScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun overviewLight() = capture("overview_light", darkTheme = false) {
        OverviewScreen(
            state = OverviewSampleData.state,
            busy = false,
            onSeeAllStaysClick = {},
            on183DayCardClick = {},
            onSchengenCardClick = {},
            onStayClick = {},
            onCountryClick = {},
            onAddVisaClick = {},
            onBackupStatusClick = {},
            onWeakDaysClick = {},
            onVisaExpiryClick = {},
            onProfileClick = {},
            onSettingsClick = {},
            onFillGap = { _, _, _, _, _ -> },
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewDark() = capture("overview_dark", darkTheme = true) {
        OverviewScreen(
            state = OverviewSampleData.state,
            busy = false,
            onSeeAllStaysClick = {},
            on183DayCardClick = {},
            onSchengenCardClick = {},
            onStayClick = {},
            onCountryClick = {},
            onAddVisaClick = {},
            onBackupStatusClick = {},
            onWeakDaysClick = {},
            onVisaExpiryClick = {},
            onProfileClick = {},
            onSettingsClick = {},
            onFillGap = { _, _, _, _, _ -> },
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun staysLight() = capture("stays_light", darkTheme = false) {
        StaysScreen(
            state = ScreenshotSampleData.staysState,
            busy = false,
            onStayClick = {},
            onAddStay = { _, _, _, _, _ -> },
        )
    }

    @Test
    fun staysDark() = capture("stays_dark", darkTheme = true) {
        StaysScreen(
            state = ScreenshotSampleData.staysState,
            busy = false,
            onStayClick = {},
            onAddStay = { _, _, _, _, _ -> },
        )
    }

    @Test
    fun visasLight() = capture("visas_light", darkTheme = false) {
        VisasScreen(
            state = ScreenshotSampleData.visasState,
            onVisaClick = {},
            onAddVisaClick = {},
            onProfileClick = {},
            onSettingsClick = {},
        )
    }

    @Test
    fun visasDark() = capture("visas_dark", darkTheme = true) {
        VisasScreen(
            state = ScreenshotSampleData.visasState,
            onVisaClick = {},
            onAddVisaClick = {},
            onProfileClick = {},
            onSettingsClick = {},
        )
    }

    @Test
    fun statsLight() = capture("stats_light", darkTheme = false) {
        StatsScreen(
            state = ScreenshotSampleData.statsState,
            onMapClick = {},
            onPlanTripClick = {},
            onBack = {},
        )
    }

    @Test
    fun statsDark() = capture("stats_dark", darkTheme = true) {
        StatsScreen(
            state = ScreenshotSampleData.statsState,
            onMapClick = {},
            onPlanTripClick = {},
            onBack = {},
        )
    }

    @Test
    fun profileLight() = capture("profile_light", darkTheme = false) {
        ProfileScreen(
            state = ScreenshotSampleData.profileState,
            homeCountryCode = "DE",
            taxYearStartMonth = 1,
            onHomeCountryChange = {},
            onTaxYearStartMonthChange = {},
            onDocumentClick = {},
            onAddDocumentClick = {},
            onStatsClick = {},
            onBack = {},
        )
    }

    @Test
    fun profileDark() = capture("profile_dark", darkTheme = true) {
        ProfileScreen(
            state = ScreenshotSampleData.profileState,
            homeCountryCode = "DE",
            taxYearStartMonth = 1,
            onHomeCountryChange = {},
            onTaxYearStartMonthChange = {},
            onDocumentClick = {},
            onAddDocumentClick = {},
            onStatsClick = {},
            onBack = {},
        )
    }

    @Test
    fun settingsLight() = capture("settings_light", darkTheme = false) {
        SettingsScreen(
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
            onDeleteAllData = {},
            onExportCsvClick = {},
            onExportPdfClick = {},
            onBackupClick = {},
            onRestoreClick = {},
            onCheckBackupClick = {},
            onOpenExport = null,
            onOpenBackup = null,
            appVersion = "1.0.0",
            onBack = {},
        )
    }

    @Test
    fun settingsDark() = capture("settings_dark", darkTheme = true) {
        SettingsScreen(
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
            onDeleteAllData = {},
            onExportCsvClick = {},
            onExportPdfClick = {},
            onBackupClick = {},
            onRestoreClick = {},
            onCheckBackupClick = {},
            onOpenExport = null,
            onOpenBackup = null,
            appVersion = "1.0.0",
            onBack = {},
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
