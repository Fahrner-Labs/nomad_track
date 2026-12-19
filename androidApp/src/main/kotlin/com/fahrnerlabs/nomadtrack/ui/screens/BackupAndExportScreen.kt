package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.ui.components.IconTile
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.NomadSwitchRow
import com.fahrnerlabs.nomadtrack.ui.components.NumericSelector
import com.fahrnerlabs.nomadtrack.ui.components.OptionsBottomSheet
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import kotlin.math.roundToInt

private const val AUTO_BACKUP_INTERVAL_MIN_DAYS = 1
private const val AUTO_BACKUP_INTERVAL_MAX_DAYS = 90
private const val AUTO_BACKUP_INTERVAL_DEFAULT_DAYS = 7

data class BackupAndExportUi(
    val autoBackupEnabled: Boolean,
    val autoBackupIntervalDays: Int,
    val autoBackupFolderLabel: String?,
    val exportInProgress: Boolean,
    val exportMessage: String?,
    val backupInProgress: Boolean,
    val backupMessage: String?,
    val pdfExportLanguage: PdfExportLanguage = PdfExportLanguage.ENGLISH,
)

data class BackupAndExportActions(
    val onAutoBackupEnabledChange: (Boolean) -> Unit,
    val onAutoBackupIntervalChange: (Int) -> Unit,
    val onAutoBackupFolderClick: () -> Unit,
    val onExportCsvClick: () -> Unit,
    val onExportPdfClick: (PdfExportLanguage) -> Unit,
    val onBackupClick: () -> Unit,
    val onRestoreClick: () -> Unit,
    val onCheckBackupClick: () -> Unit,
    val onOpenExport: (() -> Unit)? = null,
    val onOpenBackup: (() -> Unit)? = null,
    val onBack: () -> Unit,
)

@Composable
fun BackupAndExportScreen(
    ui: BackupAndExportUi,
    actions: BackupAndExportActions,
    handoff: SystemPickerHandoffUi? = null,
    onHandoffChoose: () -> Unit = {},
    onHandoffBack: () -> Unit = {},
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    if (handoff != null) {
        SystemPickerHandoffScreen(
            ui = handoff,
            onChoose = onHandoffChoose,
            onBack = onHandoffBack,
            modifier = modifier,
            contentPadding = contentPadding,
        )
        return
    }
    var showAutoBackupIntervalPicker by remember { mutableStateOf(false) }
    var showPdfLanguagePicker by remember { mutableStateOf(false) }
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
    ScreenScaffold(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = stringResource(R.string.settings_backup_export_section),
                onNavigationClick = actions.onBack,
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
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCardGroup(title = stringResource(R.string.settings_backup_export_section)) {
                val autoBackupTitle = stringResource(R.string.settings_autobackup_title)
                NomadSwitchRow(
                    title = autoBackupTitle,
                    subtitle = autoBackupSubtitle(ui),
                    checked = ui.autoBackupEnabled,
                    onCheckedChange = actions.onAutoBackupEnabledChange,
                    leadingIcon = NomadIcons.RefreshCw,
                    switchContentDescription = autoBackupTitle,
                    testTag = "backup_auto_backup",
                )
                if (ui.autoBackupEnabled) {
                    SettingsRowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_interval_title),
                        leading = { IconTile(icon = NomadIcons.Clock) },
                        subtitle = autoBackupIntervalLabel(ui.autoBackupIntervalDays)
                            .replaceFirstChar { it.titlecase() },
                        onClick = { showAutoBackupIntervalPicker = true },
                        testTag = "backup_interval",
                    )
                    SettingsRowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_backup_folder_title),
                        leading = { IconTile(icon = NomadIcons.FolderOpen) },
                        subtitle = ui.autoBackupFolderLabel
                            ?: stringResource(R.string.settings_backup_folder_pick),
                        onClick = actions.onAutoBackupFolderClick,
                        testTag = "backup_folder",
                    )
                }
                SettingsRowDivider()
                SettingsRow(
                    title = stringResource(R.string.settings_export_csv_title),
                    leading = { IconTile(icon = NomadIcons.FileText) },
                    subtitle = if (ui.exportInProgress) stringResource(R.string.settings_working) else null,
                    enabled = !ui.exportInProgress,
                    onClick = actions.onExportCsvClick,
                    testTag = "backup_export_csv",
                )
                SettingsRowDivider()
                SettingsRow(
                    title = stringResource(R.string.settings_export_pdf_title),
                    leading = { IconTile(icon = NomadIcons.FileDown) },
                    enabled = !ui.exportInProgress,
                    onClick = { showPdfLanguagePicker = true },
                    testTag = "backup_export_pdf",
                )
                SettingsRowDivider()
                SettingsRow(
                    title = stringResource(R.string.settings_backup_zip_title),
                    leading = { IconTile(icon = NomadIcons.Archive) },
                    subtitle = if (ui.backupInProgress) {
                        stringResource(R.string.settings_working)
                    } else {
                        stringResource(R.string.settings_backup_zip_subtitle)
                    },
                    enabled = !ui.backupInProgress,
                    onClick = actions.onBackupClick,
                    testTag = "backup_zip",
                )
                SettingsRowDivider()
                SettingsRow(
                    title = stringResource(R.string.settings_restore_title),
                    leading = { IconTile(icon = NomadIcons.History) },
                    subtitle = stringResource(R.string.settings_restore_subtitle),
                    enabled = !ui.backupInProgress,
                    onClick = actions.onRestoreClick,
                    testTag = "backup_restore",
                )
                SettingsRowDivider()
                SettingsRow(
                    title = stringResource(R.string.settings_check_backup_title),
                    leading = { IconTile(icon = NomadIcons.ClipboardCheck) },
                    subtitle = stringResource(R.string.settings_check_backup_subtitle),
                    enabled = !ui.backupInProgress,
                    onClick = actions.onCheckBackupClick,
                    testTag = "backup_check",
                )
            }
        }
    }

    if (showPdfLanguagePicker) {
        OptionsBottomSheet(
            title = stringResource(R.string.settings_pdf_language_title),
            options = PdfExportLanguage.entries.toList(),
            selected = ui.pdfExportLanguage,
            labelOf = { pdfLanguageLabel(it) },
            onDismiss = { showPdfLanguagePicker = false },
            onSelect = { language ->
                showPdfLanguagePicker = false
                actions.onExportPdfClick(language)
            },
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
private fun autoBackupSubtitle(ui: BackupAndExportUi): String = if (ui.autoBackupEnabled) {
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
}

private fun pdfLanguageLabel(language: PdfExportLanguage): String = when (language) {
    PdfExportLanguage.ENGLISH -> "English"
    PdfExportLanguage.GERMAN -> "Deutsch"
}

@Composable
private fun autoBackupIntervalLabel(days: Int): String = when (days) {
    1 -> stringResource(R.string.settings_interval_daily)
    7 -> stringResource(R.string.settings_interval_weekly)
    30 -> stringResource(R.string.settings_interval_monthly)
    else -> stringResource(R.string.settings_interval_every_days, days)
}
