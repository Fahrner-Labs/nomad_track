package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.components.BackupInspectionSummary
import com.fahrnerlabs.nomadtrack.domain.applock.AppLockTimeout
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.domain.backup.BackupInspection
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.fahrnerlabs.nomadtrack.ui.components.Chevron
import com.fahrnerlabs.nomadtrack.ui.components.IconLeadRow
import com.fahrnerlabs.nomadtrack.ui.components.IconLeadRowStyle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.NumericSelector
import com.fahrnerlabs.nomadtrack.ui.components.OptionsBottomSheet
import com.fahrnerlabs.nomadtrack.ui.components.SettingsDivider
import com.fahrnerlabs.nomadtrack.ui.components.SettingsGroup
import com.fahrnerlabs.nomadtrack.ui.components.ConfirmDangerDialog

private const val AUTO_BACKUP_INTERVAL_MIN_DAYS = 1
private const val AUTO_BACKUP_INTERVAL_MAX_DAYS = 90
private const val AUTO_BACKUP_INTERVAL_DEFAULT_DAYS = 7

/** The values the settings screen renders. */
data class SettingsUi(
    val isTrackingEnabled: Boolean,
    val hasAllPermissions: Boolean,
    val batteryOptimizationIgnored: Boolean,
    val useSimplifiedProjection: Boolean,
    val verboseLogging: Boolean,
    val appLockAvailable: Boolean,
    val appLockEnabled: Boolean,
    val appLockTimeout: AppLockTimeout,
    val autoBackupEnabled: Boolean,
    val autoBackupIntervalDays: Int,
    val autoBackupFolderLabel: String?,
    val exportInProgress: Boolean,
    val exportMessage: String?,
    val backupInProgress: Boolean,
    val backupMessage: String?,
    val backupCheckInProgress: Boolean = false,
    val backupCheckResult: BackupInspection? = null,
    val backupCheckError: String? = null,
    val appVersion: String,
    val pdfExportLanguage: PdfExportLanguage = PdfExportLanguage.ENGLISH,
)

/** The callbacks the settings screen raises. */
data class SettingsActions(
    val onToggleTracking: (Boolean) -> Unit,
    val onSetupTrackingClick: () -> Unit,
    val onDisableBatteryOptimizationClick: () -> Unit,
    val onUseSimplifiedProjectionChange: (Boolean) -> Unit,
    val onVerboseLoggingChange: (Boolean) -> Unit,
    val onAppLockEnabledChange: (Boolean) -> Unit,
    val onAppLockTimeoutChange: (AppLockTimeout) -> Unit,
    val onAutoBackupEnabledChange: (Boolean) -> Unit,
    val onAutoBackupIntervalChange: (Int) -> Unit,
    val onAutoBackupFolderClick: () -> Unit,
    val onDiagnosticsClick: () -> Unit,
    val onShareLogsClick: () -> Unit,
    val onAboutClick: () -> Unit,
    val onRemindersAndWarningsClick: () -> Unit,
    val onDeleteAllData: () -> Unit,
    val onExportCsvClick: () -> Unit,
    val onExportPdfClick: (PdfExportLanguage) -> Unit,
    val onBackupClick: () -> Unit,
    val onRestoreClick: () -> Unit,
    val onCheckBackupClick: () -> Unit,
    val onDismissBackupCheck: () -> Unit = {},
    val onOpenExport: (() -> Unit)? = null,
    val onOpenBackup: (() -> Unit)? = null,
    val onBack: () -> Unit,
)

@Composable
fun SettingsScreen(
    ui: SettingsUi,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var showAutoBackupIntervalPicker by remember { mutableStateOf(false) }
    var showAppLockTimeoutPicker by remember { mutableStateOf(false) }
    var showPdfLanguagePicker by remember { mutableStateOf(false) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val openLabel = stringResource(R.string.settings_open)
    LaunchedEffect(ui.exportMessage, actions.onOpenExport) {
        val message = ui.exportMessage ?: return@LaunchedEffect
        val action = actions.onOpenExport
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = if (action != null) openLabel else null,
        )
        if (action != null && result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
            action()
        }
    }
    LaunchedEffect(ui.backupMessage, actions.onOpenBackup) {
        val message = ui.backupMessage ?: return@LaunchedEffect
        val action = actions.onOpenBackup
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = if (action != null) openLabel else null,
        )
        if (action != null && result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
            action()
        }
    }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            // The one tab without a LargeTopAppBar until now (audit 6.5.4).
            LargeTopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back),
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
    ) { innerPadding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TrackingSection(ui, actions)

        // Home country + tax year start moved to Profile: they are facts
        // about the person (Profile = who you are), not app behaviour
        // (Settings = how the app behaves).
        RulesSection(ui, actions.onUseSimplifiedProjectionChange)
        RemindersAndWarningsSection(onClick = actions.onRemindersAndWarningsClick)
        PrivacySection(
            ui = ui,
            onAppLockEnabledChange = actions.onAppLockEnabledChange,
            onAppLockTimeoutClick = { showAppLockTimeoutPicker = true },
            onDeleteAllClick = { showDeleteAllConfirm = true },
        )
        BackupAndExportSection(
            ui = ui,
            actions = actions,
            onPdfLanguageClick = { showPdfLanguagePicker = true },
            onAutoBackupEnabledChange = actions.onAutoBackupEnabledChange,
            onAutoBackupIntervalClick = { showAutoBackupIntervalPicker = true },
            onAutoBackupFolderClick = actions.onAutoBackupFolderClick,
        )
        TroubleshootSection(ui, actions)
        AboutSection(ui = ui, onAboutClick = actions.onAboutClick)
        Spacer(Modifier.height(8.dp))
    }
    }

    if (ui.backupCheckInProgress || ui.backupCheckResult != null || ui.backupCheckError != null) {
        BackupCheckDialog(
            inProgress = ui.backupCheckInProgress,
            inspection = ui.backupCheckResult,
            error = ui.backupCheckError,
            onDismiss = actions.onDismissBackupCheck,
        )
    }

    if (showPdfLanguagePicker) {
        // Endonyms — identical in every UI locale, so they are not translated.
        OptionsBottomSheet(
            title = stringResource(R.string.settings_pdf_language_title),
            options = PdfExportLanguage.entries.toList(),
            selected = ui.pdfExportLanguage,
            labelOf = {
                when (it) {
                    PdfExportLanguage.ENGLISH -> "English"
                    PdfExportLanguage.GERMAN -> "Deutsch"
                }
            },
            onDismiss = { showPdfLanguagePicker = false },
            onSelect = { language ->
                showPdfLanguagePicker = false
                actions.onExportPdfClick(language)
            },
        )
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

    if (showAppLockTimeoutPicker) {
        OptionsBottomSheet(
            title = stringResource(R.string.settings_app_lock_relock_picker_title),
            options = AppLockTimeout.entries.toList(),
            selected = ui.appLockTimeout,
            labelOf = { appLockTimeoutLabel(it) },
            onDismiss = { showAppLockTimeoutPicker = false },
            onSelect = actions.onAppLockTimeoutChange,
        )
    }

    if (showAutoBackupIntervalPicker) {
        NumericSelector(
            label = stringResource(R.string.settings_interval_picker_title),
            unit = stringResource(R.string.settings_interval_unit_days),
            min = AUTO_BACKUP_INTERVAL_MIN_DAYS.toDouble(),
            max = AUTO_BACKUP_INTERVAL_MAX_DAYS.toDouble(),
            step = 1.0,
            value = ui.autoBackupIntervalDays.coerceIn(
                AUTO_BACKUP_INTERVAL_MIN_DAYS,
                AUTO_BACKUP_INTERVAL_MAX_DAYS,
            ).toDouble(),
            defaultValue = AUTO_BACKUP_INTERVAL_DEFAULT_DAYS.toDouble(),
            onConfirm = { days ->
                showAutoBackupIntervalPicker = false
                actions.onAutoBackupIntervalChange(days.roundToInt())
            },
            onCancel = { showAutoBackupIntervalPicker = false },
        )
    }
}

@Composable
private fun TrackingSection(ui: SettingsUi, actions: SettingsActions) {
    SettingsGroup(title = stringResource(R.string.settings_tracking_section)) {
        TrackingToggleRow(
            enabled = ui.isTrackingEnabled,
            hasAllPermissions = ui.hasAllPermissions,
            onToggle = actions.onToggleTracking,
        )
        if (!ui.hasAllPermissions) {
            SettingsDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Lock,
                title = stringResource(R.string.settings_setup_tracking_title),
                subtitle = stringResource(R.string.settings_setup_tracking_subtitle),
                onClick = actions.onSetupTrackingClick,
            )
        } else if (!ui.batteryOptimizationIgnored) {
            SettingsDivider()
            SettingsActionRow(
                icon = Icons.Outlined.BatteryAlert,
                title = stringResource(R.string.settings_battery_title),
                subtitle = stringResource(R.string.settings_battery_subtitle),
                onClick = actions.onDisableBatteryOptimizationClick,
            )
        }
    }
}

@Composable
private fun RulesSection(
    ui: SettingsUi,
    onUseSimplifiedProjectionChange: (Boolean) -> Unit,
) {
    SettingsGroup(title = stringResource(R.string.settings_rules_section)) {
        SettingsToggleRow(
            icon = Icons.Outlined.Calculate,
            title = stringResource(R.string.settings_simplified_projection_title),
            subtitle = if (ui.useSimplifiedProjection) {
                stringResource(R.string.settings_simplified_projection_on)
            } else {
                stringResource(R.string.settings_simplified_projection_off)
            },
            checked = ui.useSimplifiedProjection,
            onCheckedChange = onUseSimplifiedProjectionChange,
        )
    }
}

@Composable
private fun RemindersAndWarningsSection(onClick: () -> Unit) {
    SettingsGroup(title = stringResource(R.string.settings_reminders_section)) {
        SettingsActionRow(
            icon = Icons.Outlined.Notifications,
            title = stringResource(R.string.reminders_title),
            subtitle = stringResource(R.string.settings_reminders_subtitle),
            onClick = onClick,
        )
    }
}

@Composable
private fun PrivacySection(
    ui: SettingsUi,
    onAppLockEnabledChange: (Boolean) -> Unit,
    onAppLockTimeoutClick: () -> Unit,
    onDeleteAllClick: () -> Unit,
) {
    SettingsGroup(title = stringResource(R.string.settings_privacy_section)) {
        AppLockToggleRow(
            available = ui.appLockAvailable,
            enabled = ui.appLockEnabled,
            onToggle = onAppLockEnabledChange,
        )
        if (ui.appLockEnabled) {
            SettingsDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Timer,
                title = stringResource(R.string.settings_app_lock_relock_title),
                subtitle = appLockTimeoutLabel(ui.appLockTimeout),
                onClick = onAppLockTimeoutClick,
            )
        }
        SettingsDivider()
        SettingsActionRow(
            icon = Icons.Outlined.DeleteForever,
            title = stringResource(R.string.settings_delete_all_title),
            subtitle = stringResource(R.string.settings_delete_all_subtitle),
            onClick = onDeleteAllClick,
        )
    }
}

@Composable
private fun BackupAndExportSection(
    ui: SettingsUi,
    actions: SettingsActions,
    onPdfLanguageClick: () -> Unit,
    onAutoBackupEnabledChange: (Boolean) -> Unit,
    onAutoBackupIntervalClick: () -> Unit,
    onAutoBackupFolderClick: () -> Unit,
) {
    SettingsGroup(title = stringResource(R.string.settings_backup_export_section)) {
        SettingsToggleRow(
            icon = Icons.Outlined.Autorenew,
            title = stringResource(R.string.settings_autobackup_title),
            subtitle = if (ui.autoBackupEnabled) {
                if (ui.autoBackupFolderLabel == null) {
                    stringResource(R.string.settings_autobackup_enabled_pick_folder)
                } else {
                    stringResource(
                        R.string.settings_autobackup_schedule,
                        autoBackupIntervalLabel(ui.autoBackupIntervalDays),
                        ui.autoBackupFolderLabel,
                    )
                }
            } else {
                stringResource(R.string.settings_autobackup_off)
            },
            checked = ui.autoBackupEnabled,
            onCheckedChange = onAutoBackupEnabledChange,
        )
        if (ui.autoBackupEnabled) {
            SettingsDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Schedule,
                title = stringResource(R.string.settings_interval_title),
                subtitle = autoBackupIntervalLabel(ui.autoBackupIntervalDays).replaceFirstChar { it.titlecase() },
                onClick = onAutoBackupIntervalClick,
            )
            SettingsDivider()
            SettingsActionRow(
                icon = Icons.Outlined.FolderOpen,
                title = stringResource(R.string.settings_backup_folder_title),
                subtitle = ui.autoBackupFolderLabel ?: stringResource(R.string.settings_backup_folder_pick),
                onClick = onAutoBackupFolderClick,
            )
        }
        SettingsDivider()
        SettingsActionRow(
            icon = Icons.Outlined.Description,
            title = stringResource(R.string.settings_export_csv_title),
            subtitle = if (ui.exportInProgress) stringResource(R.string.settings_working) else null,
            onClick = actions.onExportCsvClick,
            enabled = !ui.exportInProgress,
        )
        SettingsDivider()
        SettingsActionRow(
            icon = Icons.Outlined.PictureAsPdf,
            title = stringResource(R.string.settings_export_pdf_title),
            subtitle = null,
            onClick = onPdfLanguageClick,
            enabled = !ui.exportInProgress,
        )
        SettingsDivider()
        SettingsActionRow(
            icon = Icons.Outlined.Archive,
            title = stringResource(R.string.settings_backup_zip_title),
            subtitle = if (ui.backupInProgress) {
                stringResource(R.string.settings_working)
            } else {
                stringResource(R.string.settings_backup_zip_subtitle)
            },
            onClick = actions.onBackupClick,
            enabled = !ui.backupInProgress,
        )
        SettingsDivider()
        SettingsActionRow(
            icon = Icons.Outlined.Restore,
            title = stringResource(R.string.settings_restore_title),
            subtitle = stringResource(R.string.settings_restore_subtitle),
            onClick = actions.onRestoreClick,
            enabled = !ui.backupInProgress,
        )
        SettingsDivider()
        SettingsActionRow(
            icon = Icons.Outlined.FactCheck,
            title = stringResource(R.string.settings_check_backup_title),
            subtitle = stringResource(R.string.settings_check_backup_subtitle),
            onClick = actions.onCheckBackupClick,
            enabled = !ui.backupInProgress,
        )
    }
}

@Composable
private fun TroubleshootSection(ui: SettingsUi, actions: SettingsActions) {
    SettingsGroup(title = stringResource(R.string.settings_troubleshoot_section)) {
        SettingsActionRow(
            icon = Icons.Outlined.MonitorHeart,
            title = stringResource(R.string.settings_tracking_health_title),
            subtitle = stringResource(R.string.settings_tracking_health_subtitle),
            onClick = actions.onDiagnosticsClick,
        )
        SettingsDivider()
        SettingsToggleRow(
            icon = Icons.Outlined.BugReport,
            title = stringResource(R.string.settings_verbose_logging_title),
            subtitle = stringResource(R.string.settings_verbose_logging_subtitle),
            checked = ui.verboseLogging,
            onCheckedChange = actions.onVerboseLoggingChange,
        )
        SettingsDivider()
        SettingsActionRow(
            icon = Icons.Outlined.Description,
            title = stringResource(R.string.settings_share_logs_title),
            subtitle = stringResource(R.string.settings_share_logs_subtitle),
            onClick = actions.onShareLogsClick,
        )
    }
}

@Composable
private fun AboutSection(ui: SettingsUi, onAboutClick: () -> Unit) {
    SettingsGroup(title = stringResource(R.string.settings_about_section)) {
        SettingsActionRow(
            icon = Icons.Outlined.Info,
            title = stringResource(R.string.about_open),
            subtitle = stringResource(R.string.about_open_subtitle),
            onClick = onAboutClick,
        )
        SettingsDivider()
        AboutRow(version = ui.appVersion)
    }
}

@Composable
private fun autoBackupIntervalLabel(days: Int): String = when (days) {
    1 -> stringResource(R.string.settings_interval_daily)
    7 -> stringResource(R.string.settings_interval_weekly)
    30 -> stringResource(R.string.settings_interval_monthly)
    else -> stringResource(R.string.settings_interval_every_days, days)
}


@Composable
private fun appLockTimeoutLabel(timeout: AppLockTimeout): String = when (timeout) {
    AppLockTimeout.IMMEDIATE -> stringResource(R.string.applock_timeout_immediate)
    AppLockTimeout.AFTER_30_SECONDS -> stringResource(R.string.applock_timeout_30s)
    AppLockTimeout.AFTER_5_MINUTES -> stringResource(R.string.applock_timeout_5min)
    AppLockTimeout.COLD_START_ONLY -> stringResource(R.string.applock_timeout_cold_start)
}

@Composable
private fun AppLockToggleRow(
    available: Boolean,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    IconLeadRow(
        icon = Icons.Outlined.Fingerprint,
        title = stringResource(R.string.settings_app_lock_title),
        subtitle = when {
            !available -> stringResource(R.string.settings_app_lock_unavailable)
            enabled -> stringResource(R.string.settings_app_lock_on)
            else -> stringResource(R.string.settings_app_lock_off)
        },
        trailing = {
            Switch(checked = enabled, onCheckedChange = onToggle, enabled = available)
        },
    )
}

@Composable
private fun TrackingToggleRow(
    enabled: Boolean,
    hasAllPermissions: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    IconLeadRow(
        icon = Icons.Outlined.MyLocation,
        title = stringResource(R.string.settings_location_tracking_title),
        subtitle = if (enabled) {
            stringResource(R.string.settings_tracking_on)
        } else if (!hasAllPermissions) {
            stringResource(R.string.settings_tracking_off_permissions)
        } else {
            stringResource(R.string.settings_tracking_off)
        },
        trailing = {
            Switch(
                checked = enabled,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggle(it)
                },
                enabled = hasAllPermissions,
            )
        },
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    IconLeadRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        style = IconLeadRowStyle(enabled = enabled),
        trailing = { Chevron() },
    )
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    IconLeadRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        trailing = { Switch(checked = checked, onCheckedChange = onCheckedChange) },
    )
}

@Composable
private fun AboutRow(version: String) {
    IconLeadRow(
        icon = Icons.Outlined.Info,
        title = "NomadTrack",
        subtitle = stringResource(R.string.settings_version, version),
    )
}



/**
 * Result of the read-only backup dry run (task: backup checker). The verdict
 * is honest: "restorable" means the real restore code succeeded against a
 * throwaway database, and the chain verdict re-proves the archive's pings.
 */
@Composable
private fun BackupCheckDialog(
    inProgress: Boolean,
    inspection: BackupInspection?,
    error: String?,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            NomadButton(
                text = stringResource(R.string.settings_close),
                onClick = onDismiss,
                style = NomadButtonStyle.Quiet,
            )
        },
        title = { Text(stringResource(R.string.settings_backup_check_title)) },
        text = {
            when {
                inProgress -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text(stringResource(R.string.settings_backup_check_running))
                }
                error != null -> Text(error)
                inspection != null -> BackupInspectionSummary(
                    inspection = inspection,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            }
        },
    )
}
