package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet

@Suppress("LongParameterList")
@Composable
fun SettingsScreen(
    isTrackingEnabled: Boolean,
    hasAllPermissions: Boolean,
    batteryOptimizationIgnored: Boolean,
    homeCountryCode: String?,
    exportInProgress: Boolean,
    exportMessage: String?,
    backupInProgress: Boolean,
    backupMessage: String?,
    onToggleTracking: (Boolean) -> Unit,
    onSetupTrackingClick: () -> Unit,
    onDisableBatteryOptimizationClick: () -> Unit,
    onHomeCountryChange: (String?) -> Unit,
    onDiagnosticsClick: () -> Unit,
    onExportCsvClick: () -> Unit,
    onExportPdfClick: () -> Unit,
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var showHomeCountryPicker by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(16.dp))

        TrackingCard(
            isTrackingEnabled = isTrackingEnabled,
            hasAllPermissions = hasAllPermissions,
            batteryOptimizationIgnored = batteryOptimizationIgnored,
            onToggleTracking = onToggleTracking,
            onSetupTrackingClick = onSetupTrackingClick,
            onDisableBatteryOptimizationClick = onDisableBatteryOptimizationClick,
        )
        Spacer(Modifier.height(12.dp))
        HomeCountryCard(
            homeCountryCode = homeCountryCode,
            onClick = { showHomeCountryPicker = true },
        )
        Spacer(Modifier.height(12.dp))
        ExportCard(
            exportInProgress = exportInProgress,
            exportMessage = exportMessage,
            onExportCsvClick = onExportCsvClick,
            onExportPdfClick = onExportPdfClick,
        )
        Spacer(Modifier.height(12.dp))
        BackupCard(
            backupInProgress = backupInProgress,
            backupMessage = backupMessage,
            onBackupClick = onBackupClick,
            onRestoreClick = onRestoreClick,
        )
        Spacer(Modifier.height(12.dp))
        DiagnosticsCard(onDiagnosticsClick = onDiagnosticsClick)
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
}

@Composable
private fun HomeCountryCard(homeCountryCode: String?, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Home country",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(4.dp))
            val subtitle = homeCountryCode
                ?.let { "$it · ${CountryCatalog.nameFor(it)} — drives the 183-day card" }
                ?: "Not set — the 183-day card uses your current country"
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onClick) {
                Text(if (homeCountryCode == null) "Pick home country" else "Change")
            }
        }
    }
}

@Composable
private fun BackupCard(
    backupInProgress: Boolean,
    backupMessage: String?,
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Backup",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Save a ZIP archive (stays + evidence + pings) to anywhere. " +
                    "Restoring replaces all data on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onBackupClick, enabled = !backupInProgress) {
                Text(if (backupInProgress) "Working…" else "Export backup")
            }
            TextButton(onClick = onRestoreClick, enabled = !backupInProgress) {
                Text("Restore from backup")
            }
            backupMessage?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TrackingCard(
    isTrackingEnabled: Boolean,
    hasAllPermissions: Boolean,
    batteryOptimizationIgnored: Boolean,
    onToggleTracking: (Boolean) -> Unit,
    onSetupTrackingClick: () -> Unit,
    onDisableBatteryOptimizationClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Location tracking",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isTrackingEnabled) {
                            "On — polled every 6 h plus a wake-up on border crossings"
                        } else {
                            "Off"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = isTrackingEnabled,
                    onCheckedChange = onToggleTracking,
                    enabled = hasAllPermissions,
                )
            }
            if (!hasAllPermissions) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Grant location, background, and notification permissions to enable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onSetupTrackingClick) {
                    Text("Set up tracking")
                }
            } else if (!batteryOptimizationIgnored) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "⚠ Battery optimization is active — tracking may pause after a few hours.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onDisableBatteryOptimizationClick) {
                    Text("Disable battery optimization")
                }
            }
        }
    }
}

@Composable
private fun ExportCard(
    exportInProgress: Boolean,
    exportMessage: String?,
    onExportCsvClick: () -> Unit,
    onExportPdfClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Export",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Download your country stays for tax filings or bank requests.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onExportCsvClick, enabled = !exportInProgress) {
                Text(if (exportInProgress) "Exporting…" else "Export stays as CSV")
            }
            TextButton(onClick = onExportPdfClick, enabled = !exportInProgress) {
                Text("Export stays as PDF")
            }
            exportMessage?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DiagnosticsCard(onDiagnosticsClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Diagnostics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "View the raw location pings the tracker has recorded.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onDiagnosticsClick) {
                Text("View recent pings")
            }
        }
    }
}
