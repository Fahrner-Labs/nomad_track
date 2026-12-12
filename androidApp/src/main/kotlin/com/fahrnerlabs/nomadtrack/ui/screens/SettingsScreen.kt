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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.material3.TextButton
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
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
import com.fahrnerlabs.nomadtrack.ui.components.OptionsBottomSheet
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.components.ConfirmDangerDialog

@Suppress("LongParameterList", "LongMethod", "CyclomaticComplexMethod")
// TODO(FAH-613): remove this suppression
@Composable
fun SettingsScreen(
    isTrackingEnabled: Boolean,
    hasAllPermissions: Boolean,
    batteryOptimizationIgnored: Boolean,
    useSimplifiedProjection: Boolean,
    verboseLogging: Boolean,
    appLockAvailable: Boolean,
    appLockEnabled: Boolean,
    appLockTimeout: AppLockTimeout,
    autoBackupEnabled: Boolean,
    autoBackupIntervalDays: Int,
    autoBackupFolderLabel: String?,
    exportInProgress: Boolean,
    exportMessage: String?,
    backupInProgress: Boolean,
    backupMessage: String?,
    onToggleTracking: (Boolean) -> Unit,
    onSetupTrackingClick: () -> Unit,
    onDisableBatteryOptimizationClick: () -> Unit,
    onUseSimplifiedProjectionChange: (Boolean) -> Unit,
    onVerboseLoggingChange: (Boolean) -> Unit,
    onAppLockEnabledChange: (Boolean) -> Unit,
    onAppLockTimeoutChange: (AppLockTimeout) -> Unit,
    onAutoBackupEnabledChange: (Boolean) -> Unit,
    onAutoBackupIntervalChange: (Int) -> Unit,
    onAutoBackupFolderClick: () -> Unit,
    onDiagnosticsClick: () -> Unit,
    onShareLogsClick: () -> Unit,
    onAboutClick: () -> Unit,
    onDeleteAllData: () -> Unit,
    onExportCsvClick: () -> Unit,
    onExportPdfClick: (PdfExportLanguage) -> Unit,
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onCheckBackupClick: () -> Unit,
    backupCheckInProgress: Boolean = false,
    backupCheckResult: BackupInspection? = null,
    backupCheckError: String? = null,
    onDismissBackupCheck: () -> Unit = {},
    onOpenExport: (() -> Unit)?,
    onOpenBackup: (() -> Unit)?,
    appVersion: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var showAutoBackupIntervalPicker by remember { mutableStateOf(false) }
    var showAppLockTimeoutPicker by remember { mutableStateOf(false) }
    var showPdfLanguagePicker by remember { mutableStateOf(false) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val openLabel = stringResource(R.string.settings_open)
    LaunchedEffect(exportMessage, onOpenExport) {
        val message = exportMessage ?: return@LaunchedEffect
        val action = onOpenExport
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = if (action != null) openLabel else null,
        )
        if (action != null && result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
            action()
        }
    }
    LaunchedEffect(backupMessage, onOpenBackup) {
        val message = backupMessage ?: return@LaunchedEffect
        val action = onOpenBackup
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
        // Frost underlap (brief batch 7): pad only the top; the list draws
    // beneath the translucent nav bar and pads its own bottom instead.
        modifier = modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            // The one tab without a LargeTopAppBar until now (audit 6.5.4).
            LargeTopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
            // Frost underlap (brief batch 7): the content area extends beneath
            // the translucent nav bar, so the snackbar must be lifted above it
            // — same treatment the FABs got.
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
            )
        },
    ) { innerPadding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        SectionLabel(stringResource(R.string.settings_tracking_section))
        Spacer(Modifier.height(4.dp))
        TrackingToggleRow(
            enabled = isTrackingEnabled,
            hasAllPermissions = hasAllPermissions,
            onToggle = onToggleTracking,
        )
        if (!hasAllPermissions) {
            SectionDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Lock,
                title = stringResource(R.string.settings_setup_tracking_title),
                subtitle = stringResource(R.string.settings_setup_tracking_subtitle),
                onClick = onSetupTrackingClick,
            )
        } else if (!batteryOptimizationIgnored) {
            SectionDivider()
            SettingsActionRow(
                icon = Icons.Outlined.BatteryAlert,
                title = stringResource(R.string.settings_battery_title),
                subtitle = stringResource(R.string.settings_battery_subtitle),
                onClick = onDisableBatteryOptimizationClick,
            )
        }
        SectionSpacer()

        // Home country + tax year start moved to Profile: they are facts
        // about the person (Profile = who you are), not app behaviour
        // (Settings = how the app behaves).
        SectionLabel(stringResource(R.string.settings_personalization_section))
        Spacer(Modifier.height(4.dp))
        SettingsToggleRow(
            icon = Icons.Outlined.Calculate,
            title = stringResource(R.string.settings_simplified_projection_title),
            subtitle = if (useSimplifiedProjection) {
                stringResource(R.string.settings_simplified_projection_on)
            } else {
                stringResource(R.string.settings_simplified_projection_off)
            },
            checked = useSimplifiedProjection,
            onCheckedChange = onUseSimplifiedProjectionChange,
        )
        SectionSpacer()

        SectionLabel(stringResource(R.string.settings_security_section))
        Spacer(Modifier.height(4.dp))
        AppLockToggleRow(
            available = appLockAvailable,
            enabled = appLockEnabled,
            onToggle = onAppLockEnabledChange,
        )
        if (appLockEnabled) {
            SectionDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Timer,
                title = stringResource(R.string.settings_app_lock_relock_title),
                subtitle = appLockTimeoutLabel(appLockTimeout),
                onClick = { showAppLockTimeoutPicker = true },
            )
        }
        SectionSpacer()

        SectionLabel(stringResource(R.string.settings_autobackup_section))
        Spacer(Modifier.height(4.dp))
        SettingsToggleRow(
            icon = Icons.Outlined.Autorenew,
            title = stringResource(R.string.settings_autobackup_title),
            subtitle = if (autoBackupEnabled) {
                if (autoBackupFolderLabel == null) {
                    stringResource(R.string.settings_autobackup_enabled_pick_folder)
                } else {
                    stringResource(
                        R.string.settings_autobackup_schedule,
                        autoBackupIntervalLabel(autoBackupIntervalDays),
                        autoBackupFolderLabel,
                    )
                }
            } else {
                stringResource(R.string.settings_autobackup_off)
            },
            checked = autoBackupEnabled,
            onCheckedChange = onAutoBackupEnabledChange,
        )
        if (autoBackupEnabled) {
            SectionDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Schedule,
                title = stringResource(R.string.settings_interval_title),
                subtitle = autoBackupIntervalLabel(autoBackupIntervalDays).replaceFirstChar { it.titlecase() },
                onClick = { showAutoBackupIntervalPicker = true },
            )
            SectionDivider()
            SettingsActionRow(
                icon = Icons.Outlined.FolderOpen,
                title = stringResource(R.string.settings_backup_folder_title),
                subtitle = autoBackupFolderLabel ?: stringResource(R.string.settings_backup_folder_pick),
                onClick = onAutoBackupFolderClick,
            )
        }
        SectionSpacer()

        SectionLabel(stringResource(R.string.settings_data_section))
        Spacer(Modifier.height(4.dp))
        SettingsActionRow(
            icon = Icons.Outlined.Description,
            title = stringResource(R.string.settings_export_csv_title),
            subtitle = if (exportInProgress) stringResource(R.string.settings_working) else null,
            onClick = onExportCsvClick,
            enabled = !exportInProgress,
        )
        SectionDivider()
        SettingsActionRow(
            icon = Icons.Outlined.PictureAsPdf,
            title = stringResource(R.string.settings_export_pdf_title),
            subtitle = null,
            onClick = { showPdfLanguagePicker = true },
            enabled = !exportInProgress,
        )
        SectionDivider()
        SettingsActionRow(
            icon = Icons.Outlined.Archive,
            title = stringResource(R.string.settings_backup_zip_title),
            subtitle = if (backupInProgress) {
                stringResource(R.string.settings_working)
            } else {
                stringResource(R.string.settings_backup_zip_subtitle)
            },
            onClick = onBackupClick,
            enabled = !backupInProgress,
        )
        SectionDivider()
        SettingsActionRow(
            icon = Icons.Outlined.Restore,
            title = stringResource(R.string.settings_restore_title),
            subtitle = stringResource(R.string.settings_restore_subtitle),
            onClick = onRestoreClick,
            enabled = !backupInProgress,
        )
        SectionDivider()
        SettingsActionRow(
            icon = Icons.Outlined.FactCheck,
            title = stringResource(R.string.settings_check_backup_title),
            subtitle = stringResource(R.string.settings_check_backup_subtitle),
            onClick = onCheckBackupClick,
            enabled = !backupInProgress,
        )
        SectionDivider()
        SettingsActionRow(
            icon = Icons.Outlined.DeleteForever,
            title = stringResource(R.string.settings_delete_all_title),
            subtitle = stringResource(R.string.settings_delete_all_subtitle),
            onClick = { showDeleteAllConfirm = true },
        )
        SectionSpacer()

        SectionLabel(stringResource(R.string.settings_troubleshoot_section))
        Spacer(Modifier.height(4.dp))
        SettingsActionRow(
            icon = Icons.Outlined.MonitorHeart,
            title = stringResource(R.string.settings_tracking_health_title),
            subtitle = stringResource(R.string.settings_tracking_health_subtitle),
            onClick = onDiagnosticsClick,
        )
        SettingsToggleRow(
            icon = Icons.Outlined.BugReport,
            title = stringResource(R.string.settings_verbose_logging_title),
            subtitle = stringResource(R.string.settings_verbose_logging_subtitle),
            checked = verboseLogging,
            onCheckedChange = onVerboseLoggingChange,
        )
        SettingsActionRow(
            icon = Icons.Outlined.Description,
            title = stringResource(R.string.settings_share_logs_title),
            subtitle = stringResource(R.string.settings_share_logs_subtitle),
            onClick = onShareLogsClick,
        )
        SectionSpacer()

        SectionLabel(stringResource(R.string.settings_about_section))
        Spacer(Modifier.height(4.dp))
        SettingsActionRow(
            icon = Icons.Outlined.Info,
            title = stringResource(R.string.about_open),
            subtitle = stringResource(R.string.about_open_subtitle),
            onClick = onAboutClick,
        )
        SectionDivider()
        AboutRow(version = appVersion)
        // Clears the translucent nav bar the screen now draws beneath.
        Spacer(Modifier.height(contentPadding.calculateBottomPadding() + 16.dp))
        Spacer(Modifier.height(24.dp))
    }
    }

    if (backupCheckInProgress || backupCheckResult != null || backupCheckError != null) {
        BackupCheckDialog(
            inProgress = backupCheckInProgress,
            inspection = backupCheckResult,
            error = backupCheckError,
            onDismiss = onDismissBackupCheck,
        )
    }

    if (showPdfLanguagePicker) {
        // Endonyms — identical in every UI locale, so they are not translated.
        OptionsBottomSheet(
            title = stringResource(R.string.settings_pdf_language_title),
            options = PdfExportLanguage.entries.toList(),
            selected = PdfExportLanguage.ENGLISH,
            labelOf = {
                when (it) {
                    PdfExportLanguage.ENGLISH -> "English"
                    PdfExportLanguage.GERMAN -> "Deutsch"
                }
            },
            onDismiss = { showPdfLanguagePicker = false },
            onSelect = { language ->
                showPdfLanguagePicker = false
                onExportPdfClick(language)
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
                onDeleteAllData()
            },
            onDismiss = { showDeleteAllConfirm = false },
        )
    }

    if (showAppLockTimeoutPicker) {
        OptionsBottomSheet(
            title = stringResource(R.string.settings_app_lock_relock_picker_title),
            options = AppLockTimeout.entries.toList(),
            selected = appLockTimeout,
            labelOf = { appLockTimeoutLabel(it) },
            onDismiss = { showAppLockTimeoutPicker = false },
            onSelect = onAppLockTimeoutChange,
        )
    }

    if (showAutoBackupIntervalPicker) {
        // labelOf is a plain (non-composable) lambda — resolve the labels at
        // composition time and look them up inside it.
        val intervalOptions = listOf(1, 7, 30)
        val intervalLabels = mapOf(
            1 to autoBackupIntervalLabel(1),
            7 to autoBackupIntervalLabel(7),
            30 to autoBackupIntervalLabel(30),
        )
        OptionsBottomSheet(
            title = stringResource(R.string.settings_interval_picker_title),
            options = intervalOptions,
            selected = autoBackupIntervalDays.coerceAtLeast(1),
            labelOf = { intervalLabels.getValue(it) },
            onDismiss = { showAutoBackupIntervalPicker = false },
            onSelect = onAutoBackupIntervalChange,
        )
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
        enabled = enabled,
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

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(start = 40.dp),
    )
}

@Composable
private fun SectionSpacer() {
    Spacer(Modifier.height(24.dp))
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
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_close)) } },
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
