package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.LargeTopAppBar
import com.fahrnerlabs.nomadtrack.ui.components.Chevron
import com.fahrnerlabs.nomadtrack.ui.components.IconLeadRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet
import com.fahrnerlabs.nomadtrack.ui.components.OptionsBottomSheet
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel

@Suppress("LongParameterList")
@Composable
fun SettingsScreen(
    isTrackingEnabled: Boolean,
    hasAllPermissions: Boolean,
    batteryOptimizationIgnored: Boolean,
    homeCountryCode: String?,
    taxYearStartMonth: Int,
    useSimplifiedProjection: Boolean,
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
    onHomeCountryChange: (String?) -> Unit,
    onTaxYearStartMonthChange: (Int) -> Unit,
    onUseSimplifiedProjectionChange: (Boolean) -> Unit,
    onAutoBackupEnabledChange: (Boolean) -> Unit,
    onAutoBackupIntervalChange: (Int) -> Unit,
    onAutoBackupFolderClick: () -> Unit,
    onDiagnosticsClick: () -> Unit,
    onExportCsvClick: () -> Unit,
    onExportPdfClick: () -> Unit,
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onOpenExport: (() -> Unit)?,
    onOpenBackup: (() -> Unit)?,
    appVersion: String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var showHomeCountryPicker by remember { mutableStateOf(false) }
    var showTaxYearStartPicker by remember { mutableStateOf(false) }
    var showAutoBackupIntervalPicker by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(exportMessage, onOpenExport) {
        val message = exportMessage ?: return@LaunchedEffect
        val action = onOpenExport
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = if (action != null) "Open" else null,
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
            actionLabel = if (action != null) "Open" else null,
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
                title = { Text("Settings") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        SectionLabel("Tracking")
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
                title = "Set up tracking",
                subtitle = "Grant location, background, and notification permissions",
                onClick = onSetupTrackingClick,
            )
        } else if (!batteryOptimizationIgnored) {
            SectionDivider()
            SettingsActionRow(
                icon = Icons.Outlined.BatteryAlert,
                title = "Disable battery optimization",
                subtitle = "Doze mode can pause tracking after a few hours",
                onClick = onDisableBatteryOptimizationClick,
            )
        }
        SectionSpacer()

        SectionLabel("Personalization")
        Spacer(Modifier.height(4.dp))
        SettingsActionRow(
            icon = Icons.Outlined.Home,
            title = "Home country",
            subtitle = homeCountryCode
                ?.let { "$it · ${CountryCatalog.nameFor(it)}" }
                ?: "Not set — 183-day card follows current country",
            onClick = { showHomeCountryPicker = true },
        )
        SectionDivider()
        SettingsActionRow(
            icon = Icons.Outlined.CalendarMonth,
            title = "Tax year start",
            subtitle = "${monthName(taxYearStartMonth)} · " +
                if (taxYearStartMonth == 1) "calendar year" else "cross-year",
            onClick = { showTaxYearStartPicker = true },
        )
        SectionDivider()
        SettingsToggleRow(
            icon = Icons.Outlined.Calculate,
            title = "Simplified 183-day estimate",
            subtitle = if (useSimplifiedProjection) {
                "Assumes 100% future presence in each country — easier to read while you build intuition."
            } else {
                "Uses last-90-day cadence (1.0 only for countries you're currently in)."
            },
            checked = useSimplifiedProjection,
            onCheckedChange = onUseSimplifiedProjectionChange,
        )
        SectionSpacer()

        SectionLabel("Auto-backup")
        Spacer(Modifier.height(4.dp))
        SettingsToggleRow(
            icon = Icons.Outlined.Autorenew,
            title = "Auto-backup ZIP",
            subtitle = if (autoBackupEnabled) {
                if (autoBackupFolderLabel == null) {
                    "Enabled — pick a folder below to start the schedule"
                } else {
                    "Every ${autoBackupIntervalLabel(autoBackupIntervalDays)} into $autoBackupFolderLabel"
                }
            } else {
                "Off — backup runs only when you tap manually"
            },
            checked = autoBackupEnabled,
            onCheckedChange = onAutoBackupEnabledChange,
        )
        if (autoBackupEnabled) {
            SectionDivider()
            SettingsActionRow(
                icon = Icons.Outlined.Schedule,
                title = "Interval",
                subtitle = autoBackupIntervalLabel(autoBackupIntervalDays).replaceFirstChar { it.titlecase() },
                onClick = { showAutoBackupIntervalPicker = true },
            )
            SectionDivider()
            SettingsActionRow(
                icon = Icons.Outlined.FolderOpen,
                title = "Backup folder",
                subtitle = autoBackupFolderLabel ?: "Tap to pick a folder",
                onClick = onAutoBackupFolderClick,
            )
        }
        SectionSpacer()

        SectionLabel("Data")
        Spacer(Modifier.height(4.dp))
        SettingsActionRow(
            icon = Icons.Outlined.Description,
            title = "Export stays as CSV",
            subtitle = if (exportInProgress) "Working…" else null,
            onClick = onExportCsvClick,
            enabled = !exportInProgress,
        )
        SectionDivider()
        SettingsActionRow(
            icon = Icons.Outlined.PictureAsPdf,
            title = "Export stays as PDF",
            subtitle = null,
            onClick = onExportPdfClick,
            enabled = !exportInProgress,
        )
        SectionDivider()
        SettingsActionRow(
            icon = Icons.Outlined.Archive,
            title = "Backup to ZIP",
            subtitle = if (backupInProgress) "Working…" else "Stays, evidence, visas, pings",
            onClick = onBackupClick,
            enabled = !backupInProgress,
        )
        SectionDivider()
        SettingsActionRow(
            icon = Icons.Outlined.Restore,
            title = "Restore from backup",
            subtitle = "Replaces all data on this device",
            onClick = onRestoreClick,
            enabled = !backupInProgress,
        )
        SectionSpacer()

        SectionLabel("Troubleshoot")
        Spacer(Modifier.height(4.dp))
        SettingsActionRow(
            icon = Icons.Outlined.MonitorHeart,
            title = "Tracking health",
            subtitle = "System status, permissions, last ping, ping counts",
            onClick = onDiagnosticsClick,
        )
        SectionSpacer()

        SectionLabel("About")
        Spacer(Modifier.height(4.dp))
        AboutRow(version = appVersion)
        // Clears the translucent nav bar the screen now draws beneath.
        Spacer(Modifier.height(contentPadding.calculateBottomPadding() + 16.dp))
        Spacer(Modifier.height(24.dp))
    }
    }

    if (showHomeCountryPicker) {
        CountrySearchSheet(
            currentSelection = homeCountryCode,
            title = "Home country",
            onDismiss = { showHomeCountryPicker = false },
            onSelect = onHomeCountryChange,
            allowNone = true,
            noneLabel = "None — use current country",
            noneDescription = "The 183-day card will follow whichever country you're currently in.",
        )
    }

    if (showTaxYearStartPicker) {
        OptionsBottomSheet(
            title = "Tax year starts in",
            options = (1..12).toList(),
            selected = taxYearStartMonth,
            labelOf = { monthName(it) },
            onDismiss = { showTaxYearStartPicker = false },
            onSelect = onTaxYearStartMonthChange,
        )
    }

    if (showAutoBackupIntervalPicker) {
        OptionsBottomSheet(
            title = "Auto-backup interval",
            options = listOf(1, 7, 30),
            selected = autoBackupIntervalDays.coerceAtLeast(1),
            labelOf = ::autoBackupIntervalLabel,
            onDismiss = { showAutoBackupIntervalPicker = false },
            onSelect = onAutoBackupIntervalChange,
        )
    }
}

private fun autoBackupIntervalLabel(days: Int): String = when (days) {
    1 -> "daily"
    7 -> "weekly"
    30 -> "monthly"
    else -> "every $days days"
}

private fun monthName(month: Int): String = when (month) {
    1 -> "January"
    2 -> "February"
    3 -> "March"
    4 -> "April"
    5 -> "May"
    6 -> "June"
    7 -> "July"
    8 -> "August"
    9 -> "September"
    10 -> "October"
    11 -> "November"
    12 -> "December"
    else -> month.toString()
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
        title = "Location tracking",
        subtitle = if (enabled) {
            "On — polled every 6h plus border-crossing wake-ups"
        } else if (!hasAllPermissions) {
            "Off — permissions needed first"
        } else {
            "Off"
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
        subtitle = "Version $version",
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
