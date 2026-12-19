package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.WarningLeadKind
import com.fahrnerlabs.nomadtrack.ui.components.ConfirmDangerDialog
import com.fahrnerlabs.nomadtrack.ui.components.IconTile
import com.fahrnerlabs.nomadtrack.ui.components.IconTileTint
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.NomadSwitchRow
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import kotlin.time.Instant

/** The values the regrouped Settings screen renders. */
data class SettingsUi(
    val isTrackingEnabled: Boolean,
    val hasAllPermissions: Boolean,
    val batteryOptimizationIgnored: Boolean,
    val homeCountryCode: String?,
    val taxYearStartMonth: Int,
    val useSimplifiedProjection: Boolean,
    val show183DayOnToday: Boolean = true,
    val showSchengenOnToday: Boolean = true,
    val warningLeads: StatusThresholds = StatusThresholds.Default,
    val appLockAvailable: Boolean,
    val appLockEnabled: Boolean,
    val lastBackupAt: Instant? = null,
    val appVersion: String,
    val appLanguage: String? = null,
    val verboseLogging: Boolean = false,
)

/** The callbacks the Settings screen raises. */
data class SettingsActions(
    val onTrackingClick: () -> Unit,
    val onRulesClick: () -> Unit,
    val onRemindersClick: () -> Unit,
    val onBackupAndExportClick: () -> Unit,
    val onAppLockClick: () -> Unit,
    val onLanguageClick: () -> Unit,
    val onAboutClick: () -> Unit,
    val onDeleteAllData: () -> Unit,
    val onVerboseLoggingChange: (Boolean) -> Unit = {},
    val onShareLogsClick: () -> Unit = {},
    val onBack: () -> Unit,
)

@Composable
fun SettingsScreen(
    ui: SettingsUi,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    val colors = MaterialTheme.nomadColors
    ScreenScaffold(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = stringResource(R.string.settings_title),
                onNavigationClick = actions.onBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCardGroup(title = stringResource(R.string.settings_tracking_section)) {
                TrackingSummaryRow(ui = ui, onClick = actions.onTrackingClick)
            }

            SettingsCardGroup(title = stringResource(R.string.settings_rules_section)) {
                SettingsRow(
                    title = stringResource(R.string.rules_home_country_title),
                    leading = { IconTile(icon = NomadIcons.Flag) },
                    subtitle = ui.homeCountryCode?.let { CountryCatalog.nameFor(it) }
                        ?: stringResource(R.string.settings_rules_home_country_not_set),
                    onClick = actions.onRulesClick,
                    testTag = "settings_rules_home_country",
                )
                SettingsRowDivider()
                SettingsRow(
                    title = stringResource(R.string.rules_tax_year_start_title),
                    leading = { IconTile(icon = NomadIcons.CalendarDays) },
                    subtitle = taxYearStartSummary(ui.taxYearStartMonth),
                    onClick = actions.onRulesClick,
                    testTag = "settings_rules_tax_year",
                )
                SettingsRowDivider()
                SettingsRow(
                    title = stringResource(R.string.rules_183_title),
                    leading = { IconTile(icon = NomadIcons.Gauge) },
                    subtitle = countingSummary(
                        taxYearStartMonth = ui.taxYearStartMonth,
                        simplified = ui.useSimplifiedProjection,
                    ),
                    onClick = actions.onRulesClick,
                    testTag = "settings_rules_183",
                )
                SettingsRowDivider()
                SettingsRow(
                    title = stringResource(R.string.rules_schengen_title),
                    leading = { IconTile(icon = NomadIcons.Globe) },
                    subtitle = if (ui.showSchengenOnToday) {
                        stringResource(R.string.settings_schengen_summary_shown)
                    } else {
                        stringResource(R.string.settings_schengen_summary_hidden)
                    },
                    onClick = actions.onRulesClick,
                    testTag = "settings_rules_schengen",
                )
            }

            SettingsCardGroup(title = stringResource(R.string.settings_reminders_section)) {
                SettingsRow(
                    title = stringResource(R.string.settings_reminders_limits_title),
                    leading = { IconTile(icon = NomadIcons.Bell) },
                    subtitle = stringResource(
                        R.string.settings_reminders_limits_summary,
                        ui.warningLeads.warningLead(WarningLeadKind.STAY_PERMISSION),
                    ),
                    onClick = actions.onRemindersClick,
                    testTag = "settings_reminders_limits",
                )
                SettingsRowDivider()
                SettingsRow(
                    title = stringResource(R.string.settings_reminders_documents_title),
                    leading = { IconTile(icon = NomadIcons.FileClock) },
                    subtitle = stringResource(
                        R.string.settings_reminders_documents_summary,
                        ui.warningLeads.warningLead(WarningLeadKind.PASSPORT),
                        ui.warningLeads.warningLead(WarningLeadKind.RESIDENCE_PERMIT),
                    ),
                    onClick = actions.onRemindersClick,
                    testTag = "settings_reminders_documents",
                )
            }

            SettingsCardGroup(title = stringResource(R.string.settings_privacy_section)) {
                SettingsRow(
                    title = stringResource(R.string.settings_backup_export_section),
                    leading = { IconTile(icon = NomadIcons.DatabaseBackup) },
                    subtitle = ui.lastBackupAt?.let {
                        stringResource(R.string.settings_last_backup, formatDayMonth(it.toEpochMilliseconds()))
                    } ?: stringResource(R.string.settings_no_backup),
                    onClick = actions.onBackupAndExportClick,
                    testTag = "settings_backup_export",
                )
                SettingsRowDivider()
                SettingsRow(
                    title = stringResource(R.string.settings_app_lock_title),
                    leading = { IconTile(icon = NomadIcons.Lock) },
                    subtitle = when {
                        !ui.appLockAvailable -> stringResource(R.string.settings_app_lock_unavailable)
                        ui.appLockEnabled -> stringResource(R.string.settings_app_lock_summary_on)
                        else -> stringResource(R.string.settings_app_lock_off)
                    },
                    onClick = actions.onAppLockClick,
                    testTag = "settings_app_lock",
                )
                SettingsRowDivider()
                SettingsRow(
                    title = stringResource(R.string.settings_delete_all_title),
                    leading = { IconTile(icon = NomadIcons.Trash2, tint = IconTileTint.Danger) },
                    subtitle = stringResource(R.string.settings_delete_all_subtitle),
                    titleColor = colors.danger,
                    onClick = { showDeleteAllConfirm = true },
                    testTag = "settings_delete_all",
                )
            }

            SettingsCardGroup(title = stringResource(R.string.settings_about_section)) {
                SettingsRow(
                    title = stringResource(R.string.settings_language_title),
                    leading = { IconTile(icon = NomadIcons.Languages) },
                    subtitle = appLanguageSummary(ui.appLanguage),
                    onClick = actions.onLanguageClick,
                    testTag = "settings_language",
                )
                SettingsRowDivider()
                SettingsRow(
                    title = "NomadTrack",
                    leading = { IconTile(icon = NomadIcons.Info) },
                    subtitle = stringResource(R.string.settings_about_subtitle, ui.appVersion),
                    onClick = actions.onAboutClick,
                    testTag = "settings_about",
                )
            }

            SettingsCardGroup(title = stringResource(R.string.settings_troubleshoot_section)) {
                    NomadSwitchRow(
                        title = stringResource(R.string.settings_verbose_logging_title),
                        subtitle = stringResource(R.string.settings_verbose_logging_subtitle),
                        checked = ui.verboseLogging,
                        onCheckedChange = actions.onVerboseLoggingChange,
                        leadingIcon = NomadIcons.Bug,
                        switchContentDescription = stringResource(R.string.settings_verbose_logging_title),
                        testTag = "settings_verbose_logging",
                    )
                    SettingsRowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_share_logs_title),
                        leading = { IconTile(icon = NomadIcons.FileText) },
                        subtitle = stringResource(R.string.settings_share_logs_subtitle),
                        onClick = actions.onShareLogsClick,
                        testTag = "settings_share_logs",
                    )
            }
            Spacer(Modifier.height(4.dp))
        }
    }

    if (showDeleteAllConfirm) {
        ConfirmDangerDialog(
            title = stringResource(R.string.settings_delete_all_confirm_title),
            body = stringResource(R.string.settings_delete_all_confirm_body),
            confirmLabel = stringResource(R.string.settings_delete_all_confirm_cta),
            onConfirm = {
                showDeleteAllConfirm = false
                actions.onDeleteAllData()
            },
            onDismiss = { showDeleteAllConfirm = false },
        )
    }
}

@Composable
private fun TrackingSummaryRow(ui: SettingsUi, onClick: () -> Unit) {
    val colors = MaterialTheme.nomadColors
    val attention = when {
        ui.hasAllPermissions && ui.isTrackingEnabled && !ui.batteryOptimizationIgnored ->
            stringResource(R.string.settings_tracking_attention_battery)
        !ui.hasAllPermissions -> stringResource(R.string.settings_tracking_attention_permissions)
        else -> null
    }
    SettingsRow(
        title = stringResource(R.string.settings_tracking_section),
        leading = { IconTile(icon = NomadIcons.MapPin) },
        subtitle = if (attention == null) {
            if (ui.isTrackingEnabled) {
                stringResource(R.string.settings_tracking_summary_on)
            } else {
                stringResource(R.string.settings_tracking_off)
            }
        } else {
            null
        },
        subtitleContent = attention?.let {
            {
                SettingsStatusLine(
                    icon = NomadIcons.StatusWarn,
                    text = it,
                    color = colors.warning,
                )
            }
        },
        onClick = onClick,
        testTag = "settings_tracking",
    )
}

@Composable
private fun taxYearStartSummary(month: Int): String {
    val monthName = settingsMonthName(settingsMonthNames(), month)
    return stringResource(R.string.settings_rules_tax_year_value, 1, monthName)
}

@Composable
private fun countingSummary(taxYearStartMonth: Int, simplified: Boolean): String {
    val period = if (taxYearStartMonth == 1) {
        stringResource(R.string.settings_period_calendar_year)
    } else {
        stringResource(
            R.string.settings_period_tax_year_from,
            settingsMonthName(settingsMonthNames(), taxYearStartMonth),
        )
    }
    val counting = if (simplified) {
        stringResource(R.string.settings_counting_simplified)
    } else {
        stringResource(R.string.settings_counting_cadence)
    }
    return stringResource(R.string.settings_183_summary, period, counting)
}

@Composable
private fun appLanguageSummary(tag: String?): String = when (tag?.substringBefore('-')?.lowercase()) {
    null, "" -> stringResource(R.string.settings_language_system_default)
    "de" -> "Deutsch"
    "en" -> "English"
    else -> tag
}
