package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.Locale
import java.util.TimeZone as JavaTimeZone
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previousZone: JavaTimeZone
    private lateinit var previousLocale: Locale

    @Before
    fun pin() {
        previousZone = JavaTimeZone.getDefault()
        previousLocale = Locale.getDefault()
        JavaTimeZone.setDefault(JavaTimeZone.getTimeZone("UTC"))
        Locale.setDefault(Locale.US)
    }

    @After
    fun restore() {
        JavaTimeZone.setDefault(previousZone)
        Locale.setDefault(previousLocale)
    }

    private val defaultUi = SettingsUi(
        isTrackingEnabled = true,
        hasAllPermissions = true,
        batteryOptimizationIgnored = true,
        homeCountryCode = "PT",
        taxYearStartMonth = 1,
        useSimplifiedProjection = true,
        appLockAvailable = true,
        appLockEnabled = false,
        lastBackupAt = Instant.parse("2026-12-03T12:00:00Z"),
        appVersion = "1.0.0",
    )

    private class Recorder {
        var tracking = 0
        var rules = 0
        var reminders = 0
        var backup = 0
        var appLock = 0
        var language = 0
        var about = 0
        var deleteAll = 0
        var verbose: Boolean? = null

        fun actions() = SettingsActions(
            onTrackingClick = { tracking++ },
            onRulesClick = { rules++ },
            onRemindersClick = { reminders++ },
            onBackupAndExportClick = { backup++ },
            onAppLockClick = { appLock++ },
            onLanguageClick = { language++ },
            onAboutClick = { about++ },
            onDeleteAllData = { deleteAll++ },
            onVerboseLoggingChange = { verbose = it },
            onBack = {},
        )
    }

    private fun setContent(ui: SettingsUi = defaultUi, actions: SettingsActions = Recorder().actions()) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                SettingsScreen(ui = ui, actions = actions)
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `grouped rows summarise the current settings and open their destinations`() {
        val recorder = Recorder()
        setContent(actions = recorder.actions())

        composeRule.onNodeWithText("Tracking").assertIsDisplayed()
        composeRule.onNodeWithText("On · all checks fine").assertIsDisplayed()
        composeRule.onNodeWithText("Portugal").assertIsDisplayed()
        composeRule.onNodeWithText("1 January").assertIsDisplayed()
        composeRule.onNodeWithText("Calendar year · simplified").assertIsDisplayed()
        composeRule.onNodeWithText("90 days in 180 · shown on Today").assertIsDisplayed()
        composeRule.onNodeWithText("Warn at 20% left · at least 7 days").assertIsDisplayed()
        composeRule.onNodeWithText("Passport 180 days · permits 90 days").assertIsDisplayed()
        composeRule.onNodeWithText("Last backup 03 Dec").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("settings_tracking").performClick()
        composeRule.onNodeWithTag("settings_rules_home_country").performClick()
        composeRule.onNodeWithTag("settings_rules_tax_year").performClick()
        composeRule.onNodeWithTag("settings_rules_183").performClick()
        composeRule.onNodeWithTag("settings_rules_schengen").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_reminders_limits").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_backup_export").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_app_lock").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_language").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_about").performScrollTo().performClick()
        composeRule.runOnIdle {
            assertEquals(1, recorder.tracking)
            assertEquals(4, recorder.rules)
            assertEquals(1, recorder.reminders)
            assertEquals(1, recorder.backup)
            assertEquals(1, recorder.appLock)
            assertEquals(1, recorder.language)
            assertEquals(1, recorder.about)
        }
    }

    @Test
    fun `attention state names the restricted battery use with the warning mark`() {
        setContent(ui = defaultUi.copy(batteryOptimizationIgnored = false))
        composeRule.onNodeWithText("Needs attention · battery use is restricted").assertIsDisplayed()
    }

    @Test
    fun `delete all data row is last in data and privacy and asks before deleting`() {
        val recorder = Recorder()
        setContent(actions = recorder.actions())
        composeRule.onNodeWithTag("settings_delete_all").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Delete all data?").assertIsDisplayed()
        composeRule.onNodeWithText("Delete everything").performClick()
        composeRule.runOnIdle { assertEquals(1, recorder.deleteAll) }
    }

    @Test
    fun `verbose logging uses the kit pill switch`() {
        val recorder = Recorder()
        setContent(actions = recorder.actions())
        composeRule.onNodeWithContentDescription("Detailed logging").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(true, recorder.verbose) }
    }
}

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "de-rDE-w411dp-h891dp-420dpi", application = Application::class)
class SettingsGermanWordingTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `document reminders subtitle names residence permits in the app's German term`() {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                SettingsScreen(
                    ui = SettingsUi(
                        isTrackingEnabled = true,
                        hasAllPermissions = true,
                        batteryOptimizationIgnored = true,
                        homeCountryCode = "PT",
                        taxYearStartMonth = 1,
                        useSimplifiedProjection = true,
                        appLockAvailable = true,
                        appLockEnabled = false,
                        lastBackupAt = Instant.parse("2026-12-03T12:00:00Z"),
                        appVersion = "1.0.0",
                    ),
                    actions = SettingsActions(
                        onTrackingClick = {},
                        onRulesClick = {},
                        onRemindersClick = {},
                        onBackupAndExportClick = {},
                        onAppLockClick = {},
                        onLanguageClick = {},
                        onAboutClick = {},
                        onDeleteAllData = {},
                        onBack = {},
                    ),
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Reisepass 180 Tage · Aufenthaltstitel 90 Tage")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
