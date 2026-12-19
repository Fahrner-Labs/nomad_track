package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.applock.AppLockTimeout
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.ui.components.NumericSelectorContent
import com.fahrnerlabs.nomadtrack.ui.components.NumericSelectorSpec
import com.fahrnerlabs.nomadtrack.ui.components.OptionsSheetContent
import com.fahrnerlabs.nomadtrack.ui.screens.AppLockActions
import com.fahrnerlabs.nomadtrack.ui.screens.AppLockScreen
import com.fahrnerlabs.nomadtrack.ui.screens.AppLockUi
import com.fahrnerlabs.nomadtrack.ui.screens.PickerHandoffKind
import com.fahrnerlabs.nomadtrack.ui.screens.RemindersAndWarningsActions
import com.fahrnerlabs.nomadtrack.ui.screens.RemindersAndWarningsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.RulesActions
import com.fahrnerlabs.nomadtrack.ui.screens.RulesScreen
import com.fahrnerlabs.nomadtrack.ui.screens.RulesUi
import com.fahrnerlabs.nomadtrack.ui.screens.SettingsActions
import com.fahrnerlabs.nomadtrack.ui.screens.SettingsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.SettingsUi
import com.fahrnerlabs.nomadtrack.ui.screens.SystemPickerHandoffScreen
import com.fahrnerlabs.nomadtrack.ui.screens.SystemPickerHandoffUi
import com.fahrnerlabs.nomadtrack.ui.screens.appLockTimeoutLabel
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import java.util.Locale
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.time.Instant

private val goldenSettingsActions = SettingsActions(
    onTrackingClick = {},
    onRulesClick = {},
    onRemindersClick = {},
    onBackupAndExportClick = {},
    onAppLockClick = {},
    onLanguageClick = {},
    onAboutClick = {},
    onDeleteAllData = {},
    onBack = {},
)

private val goldenRulesActions = RulesActions(
    onHomeCountryChange = {},
    onTaxYearStartMonthChange = {},
    onShow183DayOnTodayChange = {},
    onShowSchengenOnTodayChange = {},
    onUseSimplifiedProjectionChange = {},
    onLimitWarningsClick = {},
    onBack = {},
)

private val goldenAppLockActions = AppLockActions(
    onEnabledChange = {},
    onTimeoutChange = {},
    onBack = {},
)

private val goldenRemindersActions = RemindersAndWarningsActions(
    onWarningLeadChange = { _, _ -> },
    onResetWarningLeads = {},
    onDocumentRemindersChange = {},
    onVisaRemindersChange = {},
    onTripVisaRemindersChange = {},
    onLimitRemindersChange = {},
    onBack = {},
)

private fun goldenSettingsUi(attention: Boolean) = SettingsUi(
    isTrackingEnabled = true,
    hasAllPermissions = true,
    batteryOptimizationIgnored = !attention,
    homeCountryCode = "PT",
    taxYearStartMonth = 1,
    useSimplifiedProjection = true,
    show183DayOnToday = true,
    showSchengenOnToday = true,
    warningLeads = StatusThresholds.Default,
    appLockAvailable = true,
    appLockEnabled = true,
    lastBackupAt = Instant.parse("2026-12-03T12:00:00Z"),
    appVersion = "1.0.0",
)

@Composable
private fun SettingsSheetFrame(cornerRadius: Int, content: @Composable () -> Unit) {
    val colors = MaterialTheme.nomadColors
    Box(modifier = Modifier.fillMaxSize().background(colors.page)) {
        Surface(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            shape = RoundedCornerShape(topStart = cornerRadius.dp, topEnd = cornerRadius.dp),
            color = if (cornerRadius == 20) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                colors.card
            },
            contentColor = LocalContentColor.current,
        ) {
            content()
        }
    }
}

@Composable
private fun settingsGoldenContent(name: String) {
    when (name) {
        "settings_default" -> SettingsScreen(
            ui = goldenSettingsUi(attention = false),
            actions = goldenSettingsActions,
        )
        "settings_attention" -> SettingsScreen(
            ui = goldenSettingsUi(attention = true),
            actions = goldenSettingsActions,
        )
        "rules_default" -> RulesScreen(
            ui = RulesUi(
                homeCountryCode = "PT",
                taxYearStartMonth = 1,
                show183DayOnToday = true,
                showSchengenOnToday = true,
                useSimplifiedProjection = true,
            ),
            actions = goldenRulesActions,
        )
        "applock_default" -> AppLockScreen(
            ui = AppLockUi(
                available = true,
                enabled = true,
                timeout = AppLockTimeout.IMMEDIATE,
            ),
            actions = goldenAppLockActions,
        )
        "applock_off" -> AppLockScreen(
            ui = AppLockUi(
                available = true,
                enabled = false,
                timeout = AppLockTimeout.IMMEDIATE,
            ),
            actions = goldenAppLockActions,
        )
        "reminders_default" -> RemindersAndWarningsScreen(
            ui = ScreenshotSampleData.remindersUi,
            actions = goldenRemindersActions,
        )
        "numeric_selector" -> SettingsSheetFrame(cornerRadius = 20) {
            val spec = NumericSelectorSpec(
                label = stringResource(R.string.reminders_schengen_title),
                unit = stringResource(R.string.reminders_unit_days),
                min = 5.0,
                max = 45.0,
                step = 1.0,
                defaultValue = 18.0,
            )
            NumericSelectorContent(
                spec = spec,
                initialValue = 18.0,
                onConfirm = {},
                onCancel = {},
            )
        }
        "relock_picker" -> SettingsSheetFrame(cornerRadius = 28) {
            OptionsSheetContent(
                title = stringResource(R.string.settings_app_lock_relock_picker_title),
                options = AppLockTimeout.entries.toList(),
                selected = AppLockTimeout.IMMEDIATE,
                labelOf = { appLockTimeoutLabel(it) },
                onSelect = {},
            )
        }
        "pdf_language" -> SettingsSheetFrame(cornerRadius = 28) {
            OptionsSheetContent(
                title = stringResource(R.string.settings_pdf_language_title),
                options = PdfExportLanguage.entries.toList(),
                selected = PdfExportLanguage.ENGLISH,
                labelOf = {
                    when (it) {
                        PdfExportLanguage.ENGLISH -> "English"
                        PdfExportLanguage.GERMAN -> "Deutsch"
                    }
                },
                onSelect = {},
            )
        }
        "handoff_zip_default" -> SystemPickerHandoffScreen(
            ui = SystemPickerHandoffUi(
                kind = PickerHandoffKind.ZIP,
                fileName = "nomadtrack-backup-2026-12-15.zip",
            ),
            onChoose = {},
            onBack = {},
        )
        "handoff_zip_cancelled" -> SystemPickerHandoffScreen(
            ui = SystemPickerHandoffUi(
                kind = PickerHandoffKind.ZIP,
                fileName = "nomadtrack-backup-2026-12-15.zip",
                cancelled = true,
            ),
            onChoose = {},
            onBack = {},
        )
        "handoff_pdf_default" -> SystemPickerHandoffScreen(
            ui = SystemPickerHandoffUi(
                kind = PickerHandoffKind.PDF,
                fileName = "nomadtrack-stays-2026-12-15.pdf",
            ),
            onChoose = {},
            onBack = {},
        )
        else -> error("unknown settings golden state $name")
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class Rc3SettingsEnScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()
    private lateinit var previous: Pair<java.util.TimeZone, Locale>

    @Before
    fun pin() {
        previous = pinGoldenLocale(Locale.US)
    }

    @After
    fun restore() {
        restoreGoldenLocale(previous)
    }

    private fun capture(state: String, dark: Boolean, scale: Float) {
        val size = if (scale == 1f) "default" else "large"
        val theme = if (dark) "dark" else "light"
        composeRule.captureFah722Golden(
            fileName = "${state}_en_${size}_${theme}",
            darkTheme = dark,
            fontScale = scale,
        ) {
            settingsGoldenContent(state)
        }
    }

    @Test fun SettingsDefault_En_Default_Light() = capture("settings_default", false, 1f)
    @Test fun SettingsDefault_En_Default_Dark() = capture("settings_default", true, 1f)
    @Test fun SettingsDefault_En_Large_Light() = capture("settings_default", false, 2f)
    @Test fun SettingsDefault_En_Large_Dark() = capture("settings_default", true, 2f)

    @Test fun SettingsAttention_En_Default_Light() = capture("settings_attention", false, 1f)
    @Test fun SettingsAttention_En_Default_Dark() = capture("settings_attention", true, 1f)
    @Test fun SettingsAttention_En_Large_Light() = capture("settings_attention", false, 2f)
    @Test fun SettingsAttention_En_Large_Dark() = capture("settings_attention", true, 2f)

    @Test fun RulesDefault_En_Default_Light() = capture("rules_default", false, 1f)
    @Test fun RulesDefault_En_Default_Dark() = capture("rules_default", true, 1f)
    @Test fun RulesDefault_En_Large_Light() = capture("rules_default", false, 2f)
    @Test fun RulesDefault_En_Large_Dark() = capture("rules_default", true, 2f)

    @Test fun AppLockDefault_En_Default_Light() = capture("applock_default", false, 1f)
    @Test fun AppLockDefault_En_Default_Dark() = capture("applock_default", true, 1f)
    @Test fun AppLockDefault_En_Large_Light() = capture("applock_default", false, 2f)
    @Test fun AppLockDefault_En_Large_Dark() = capture("applock_default", true, 2f)

    @Test fun AppLockOff_En_Default_Light() = capture("applock_off", false, 1f)
    @Test fun AppLockOff_En_Default_Dark() = capture("applock_off", true, 1f)
    @Test fun AppLockOff_En_Large_Light() = capture("applock_off", false, 2f)
    @Test fun AppLockOff_En_Large_Dark() = capture("applock_off", true, 2f)

    @Test fun RemindersDefault_En_Default_Light() = capture("reminders_default", false, 1f)
    @Test fun RemindersDefault_En_Default_Dark() = capture("reminders_default", true, 1f)
    @Test fun RemindersDefault_En_Large_Light() = capture("reminders_default", false, 2f)
    @Test fun RemindersDefault_En_Large_Dark() = capture("reminders_default", true, 2f)

    @Test fun NumericSelector_En_Default_Light() = capture("numeric_selector", false, 1f)
    @Test fun NumericSelector_En_Default_Dark() = capture("numeric_selector", true, 1f)
    @Test fun NumericSelector_En_Large_Light() = capture("numeric_selector", false, 2f)
    @Test fun NumericSelector_En_Large_Dark() = capture("numeric_selector", true, 2f)

    @Test fun RelockPicker_En_Default_Light() = capture("relock_picker", false, 1f)
    @Test fun RelockPicker_En_Default_Dark() = capture("relock_picker", true, 1f)
    @Test fun RelockPicker_En_Large_Light() = capture("relock_picker", false, 2f)
    @Test fun RelockPicker_En_Large_Dark() = capture("relock_picker", true, 2f)

    @Test fun PdfLanguage_En_Default_Light() = capture("pdf_language", false, 1f)
    @Test fun PdfLanguage_En_Default_Dark() = capture("pdf_language", true, 1f)
    @Test fun PdfLanguage_En_Large_Light() = capture("pdf_language", false, 2f)
    @Test fun PdfLanguage_En_Large_Dark() = capture("pdf_language", true, 2f)

    @Test fun HandoffZipDefault_En_Default_Light() = capture("handoff_zip_default", false, 1f)
    @Test fun HandoffZipDefault_En_Default_Dark() = capture("handoff_zip_default", true, 1f)
    @Test fun HandoffZipDefault_En_Large_Light() = capture("handoff_zip_default", false, 2f)
    @Test fun HandoffZipDefault_En_Large_Dark() = capture("handoff_zip_default", true, 2f)

    @Test fun HandoffZipCancelled_En_Default_Light() = capture("handoff_zip_cancelled", false, 1f)
    @Test fun HandoffZipCancelled_En_Default_Dark() = capture("handoff_zip_cancelled", true, 1f)
    @Test fun HandoffZipCancelled_En_Large_Light() = capture("handoff_zip_cancelled", false, 2f)
    @Test fun HandoffZipCancelled_En_Large_Dark() = capture("handoff_zip_cancelled", true, 2f)

    @Test fun HandoffPdfDefault_En_Default_Light() = capture("handoff_pdf_default", false, 1f)
    @Test fun HandoffPdfDefault_En_Default_Dark() = capture("handoff_pdf_default", true, 1f)
    @Test fun HandoffPdfDefault_En_Large_Light() = capture("handoff_pdf_default", false, 2f)
    @Test fun HandoffPdfDefault_En_Large_Dark() = capture("handoff_pdf_default", true, 2f)
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-rDE-w411dp-h891dp-420dpi", application = Application::class)
class Rc3SettingsDeScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()
    private lateinit var previous: Pair<java.util.TimeZone, Locale>

    @Before
    fun pin() {
        previous = pinGoldenLocale(Locale.GERMANY)
    }

    @After
    fun restore() {
        restoreGoldenLocale(previous)
    }

    private fun capture(state: String, dark: Boolean, scale: Float) {
        val size = if (scale == 1f) "default" else "large"
        val theme = if (dark) "dark" else "light"
        composeRule.captureFah722Golden(
            fileName = "${state}_de_${size}_${theme}",
            darkTheme = dark,
            fontScale = scale,
        ) {
            settingsGoldenContent(state)
        }
    }

    @Test fun SettingsDefault_De_Default_Light() = capture("settings_default", false, 1f)
    @Test fun SettingsDefault_De_Default_Dark() = capture("settings_default", true, 1f)
    @Test fun SettingsDefault_De_Large_Light() = capture("settings_default", false, 2f)
    @Test fun SettingsDefault_De_Large_Dark() = capture("settings_default", true, 2f)

    @Test fun SettingsAttention_De_Default_Light() = capture("settings_attention", false, 1f)
    @Test fun SettingsAttention_De_Default_Dark() = capture("settings_attention", true, 1f)
    @Test fun SettingsAttention_De_Large_Light() = capture("settings_attention", false, 2f)
    @Test fun SettingsAttention_De_Large_Dark() = capture("settings_attention", true, 2f)

    @Test fun RulesDefault_De_Default_Light() = capture("rules_default", false, 1f)
    @Test fun RulesDefault_De_Default_Dark() = capture("rules_default", true, 1f)
    @Test fun RulesDefault_De_Large_Light() = capture("rules_default", false, 2f)
    @Test fun RulesDefault_De_Large_Dark() = capture("rules_default", true, 2f)

    @Test fun AppLockDefault_De_Default_Light() = capture("applock_default", false, 1f)
    @Test fun AppLockDefault_De_Default_Dark() = capture("applock_default", true, 1f)
    @Test fun AppLockDefault_De_Large_Light() = capture("applock_default", false, 2f)
    @Test fun AppLockDefault_De_Large_Dark() = capture("applock_default", true, 2f)

    @Test fun AppLockOff_De_Default_Light() = capture("applock_off", false, 1f)
    @Test fun AppLockOff_De_Default_Dark() = capture("applock_off", true, 1f)
    @Test fun AppLockOff_De_Large_Light() = capture("applock_off", false, 2f)
    @Test fun AppLockOff_De_Large_Dark() = capture("applock_off", true, 2f)

    @Test fun RemindersDefault_De_Default_Light() = capture("reminders_default", false, 1f)
    @Test fun RemindersDefault_De_Default_Dark() = capture("reminders_default", true, 1f)
    @Test fun RemindersDefault_De_Large_Light() = capture("reminders_default", false, 2f)
    @Test fun RemindersDefault_De_Large_Dark() = capture("reminders_default", true, 2f)

    @Test fun NumericSelector_De_Default_Light() = capture("numeric_selector", false, 1f)
    @Test fun NumericSelector_De_Default_Dark() = capture("numeric_selector", true, 1f)
    @Test fun NumericSelector_De_Large_Light() = capture("numeric_selector", false, 2f)
    @Test fun NumericSelector_De_Large_Dark() = capture("numeric_selector", true, 2f)

    @Test fun RelockPicker_De_Default_Light() = capture("relock_picker", false, 1f)
    @Test fun RelockPicker_De_Default_Dark() = capture("relock_picker", true, 1f)
    @Test fun RelockPicker_De_Large_Light() = capture("relock_picker", false, 2f)
    @Test fun RelockPicker_De_Large_Dark() = capture("relock_picker", true, 2f)

    @Test fun PdfLanguage_De_Default_Light() = capture("pdf_language", false, 1f)
    @Test fun PdfLanguage_De_Default_Dark() = capture("pdf_language", true, 1f)
    @Test fun PdfLanguage_De_Large_Light() = capture("pdf_language", false, 2f)
    @Test fun PdfLanguage_De_Large_Dark() = capture("pdf_language", true, 2f)

    @Test fun HandoffZipDefault_De_Default_Light() = capture("handoff_zip_default", false, 1f)
    @Test fun HandoffZipDefault_De_Default_Dark() = capture("handoff_zip_default", true, 1f)
    @Test fun HandoffZipDefault_De_Large_Light() = capture("handoff_zip_default", false, 2f)
    @Test fun HandoffZipDefault_De_Large_Dark() = capture("handoff_zip_default", true, 2f)

    @Test fun HandoffZipCancelled_De_Default_Light() = capture("handoff_zip_cancelled", false, 1f)
    @Test fun HandoffZipCancelled_De_Default_Dark() = capture("handoff_zip_cancelled", true, 1f)
    @Test fun HandoffZipCancelled_De_Large_Light() = capture("handoff_zip_cancelled", false, 2f)
    @Test fun HandoffZipCancelled_De_Large_Dark() = capture("handoff_zip_cancelled", true, 2f)

    @Test fun HandoffPdfDefault_De_Default_Light() = capture("handoff_pdf_default", false, 1f)
    @Test fun HandoffPdfDefault_De_Default_Dark() = capture("handoff_pdf_default", true, 1f)
    @Test fun HandoffPdfDefault_De_Large_Light() = capture("handoff_pdf_default", false, 2f)
    @Test fun HandoffPdfDefault_De_Large_Dark() = capture("handoff_pdf_default", true, 2f)
}
