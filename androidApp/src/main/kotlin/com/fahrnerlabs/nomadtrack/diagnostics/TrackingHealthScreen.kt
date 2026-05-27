package com.fahrnerlabs.nomadtrack.diagnostics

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.permission.LocationPermissionsState
import com.fahrnerlabs.nomadtrack.permission.rememberLocationPermissionsState
import com.fahrnerlabs.nomadtrack.viewmodel.TrackingHealthState
import com.fahrnerlabs.nomadtrack.viewmodel.TrackingHealthViewModel
import org.koin.compose.viewmodel.koinViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Clock

private val lastPingFormat = SimpleDateFormat("dd MMM HH:mm", Locale.US)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackingHealthScreen(
    onBack: () -> Unit,
    onFixPermissions: () -> Unit,
    onFixBatteryOptimization: () -> Unit,
    onOpenRecentPings: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: TrackingHealthViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val permissions = rememberLocationPermissionsState()

    Scaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Tracking health") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatusCard(state = state, permissions = permissions)
            Spacer(Modifier.height(4.dp))

            SectionLabel("System")
            HealthRow(
                emoji = if (state.isTracking) "🟢" else "⚪",
                title = "Tracking service",
                detail = if (state.isTracking) "Running" else "Stopped",
            )
            HealthRow(
                emoji = permissions.statusEmoji(),
                title = "Location permissions",
                detail = when {
                    permissions.isFullyGranted -> "All granted"
                    !permissions.foregroundGranted -> "Foreground location missing"
                    !permissions.backgroundGranted -> "Background location missing"
                    !permissions.notificationsGranted -> "Notification permission missing"
                    else -> "—"
                },
                action = if (!permissions.isFullyGranted) "Fix" to onFixPermissions else null,
            )
            HealthRow(
                emoji = if (permissions.batteryOptimizationIgnored) "🔋" else "⚠️",
                title = "Battery optimization",
                detail = if (permissions.batteryOptimizationIgnored) {
                    "Exempt — tracking won't be Doze-killed"
                } else {
                    "Not exempt — Doze may pause tracking after a few hours"
                },
                action = if (!permissions.batteryOptimizationIgnored) "Fix" to onFixBatteryOptimization else null,
            )

            SectionLabel("Data")
            HealthRow(
                emoji = "📍",
                title = "Last ping",
                detail = state.lastPing?.let { ping ->
                    val time = lastPingFormat.format(Date(ping.timestamp.toEpochMilliseconds()))
                    val country = ping.countryCode?.let { "${CountryCatalog.nameFor(it)} ($it)" } ?: "no geocode"
                    "$time · $country"
                } ?: "No pings yet",
                mono = true,
            )
            HealthRow(
                emoji = "📊",
                title = "Pings recorded",
                detail = "${state.pings24h} in last 24 h · ${state.pings7d} in 7 d · ${state.pingsTotal} total",
                mono = true,
            )

            Spacer(Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenRecentPings),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Recent pings (raw data)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Last 50 location fixes with coordinates and accuracy",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Text(text = "›", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

@Composable
private fun StatusCard(state: TrackingHealthState, permissions: LocationPermissionsState) {
    val lastPingAgo = state.lastPing?.let { describeRelativeTime(it.timestamp.toEpochMilliseconds()) }
    val (container, onContainer, emoji, headline) = when {
        !permissions.isFullyConfigured -> StatusFacet(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "⚠️", "Setup incomplete",
        )
        !state.isTracking -> StatusFacet(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            "⏸", "Tracking is off",
        )
        lastPingAgo == null -> StatusFacet(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            "📡", "Waiting for first fix",
        )
        else -> StatusFacet(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "✅", "Tracking is healthy",
        )
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = container,
            contentColor = onContainer,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(text = emoji, style = MaterialTheme.typography.displaySmall)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                lastPingAgo?.let { ago ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Last ping $ago",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

private data class StatusFacet(
    val container: androidx.compose.ui.graphics.Color,
    val onContainer: androidx.compose.ui.graphics.Color,
    val emoji: String,
    val headline: String,
)

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
    )
}

@Composable
private fun HealthRow(
    emoji: String,
    title: String,
    detail: String,
    action: Pair<String, () -> Unit>? = null,
    mono: Boolean = false,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = emoji, style = MaterialTheme.typography.titleLarge)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = if (mono) FontFamily.Monospace else null,
                )
            }
            if (action != null) {
                Text(
                    text = action.first,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable(onClick = action.second)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

private fun LocationPermissionsState.statusEmoji(): String = when {
    isFullyGranted -> "🔐"
    else -> "⚠️"
}

private fun describeRelativeTime(timestampMs: Long): String {
    val nowMs = Clock.System.now().toEpochMilliseconds()
    val deltaSec = (nowMs - timestampMs) / 1000
    return when {
        deltaSec < 60 -> "just now"
        deltaSec < 3600 -> "${deltaSec / 60} min ago"
        deltaSec < 86_400 -> "${deltaSec / 3600} h ago"
        else -> "${deltaSec / 86_400} d ago"
    }
}
