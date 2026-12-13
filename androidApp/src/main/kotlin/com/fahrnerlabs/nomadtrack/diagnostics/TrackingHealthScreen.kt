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
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.ui.components.IconLeadRow
import com.fahrnerlabs.nomadtrack.ui.components.IconLeadRowStyle
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.GppBad
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainVerification
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.outlined.BatteryFull
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonthTime
import com.fahrnerlabs.nomadtrack.ui.util.formatRelativeMinutes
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
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.diag_battery_exempt
import com.fahrnerlabs.nomadtrack.ui.resources.diag_battery_not_exempt
import com.fahrnerlabs.nomadtrack.ui.resources.diag_battery_optimization
import com.fahrnerlabs.nomadtrack.ui.resources.diag_evidence_integrity
import com.fahrnerlabs.nomadtrack.ui.resources.diag_fix
import com.fahrnerlabs.nomadtrack.ui.resources.diag_health_title
import com.fahrnerlabs.nomadtrack.ui.resources.diag_integrity_broken
import com.fahrnerlabs.nomadtrack.ui.resources.diag_integrity_none_sealed
import com.fahrnerlabs.nomadtrack.ui.resources.diag_integrity_sealed_through
import com.fahrnerlabs.nomadtrack.ui.resources.diag_integrity_verified
import com.fahrnerlabs.nomadtrack.ui.resources.diag_integrity_verifying
import com.fahrnerlabs.nomadtrack.ui.resources.diag_last_ping
import com.fahrnerlabs.nomadtrack.ui.resources.diag_location_permissions
import com.fahrnerlabs.nomadtrack.ui.resources.diag_no_geocode
import com.fahrnerlabs.nomadtrack.ui.resources.diag_no_pings_yet
import com.fahrnerlabs.nomadtrack.ui.resources.diag_permission_background_missing
import com.fahrnerlabs.nomadtrack.ui.resources.diag_permission_foreground_missing
import com.fahrnerlabs.nomadtrack.ui.resources.diag_permission_notifications_missing
import com.fahrnerlabs.nomadtrack.ui.resources.diag_permissions_all_granted
import com.fahrnerlabs.nomadtrack.ui.resources.diag_pings_counts
import com.fahrnerlabs.nomadtrack.ui.resources.diag_pings_recorded_title
import com.fahrnerlabs.nomadtrack.ui.resources.diag_recent_pings_card_caption
import com.fahrnerlabs.nomadtrack.ui.resources.diag_recent_pings_card_title
import com.fahrnerlabs.nomadtrack.ui.resources.diag_section_data
import com.fahrnerlabs.nomadtrack.ui.resources.diag_section_system
import com.fahrnerlabs.nomadtrack.ui.resources.diag_service_running
import com.fahrnerlabs.nomadtrack.ui.resources.diag_service_stopped
import com.fahrnerlabs.nomadtrack.ui.resources.diag_status_healthy
import com.fahrnerlabs.nomadtrack.ui.resources.diag_status_last_ping_ago
import com.fahrnerlabs.nomadtrack.ui.resources.diag_status_setup_incomplete
import com.fahrnerlabs.nomadtrack.ui.resources.diag_status_tracking_off
import com.fahrnerlabs.nomadtrack.ui.resources.diag_status_waiting_first_fix
import com.fahrnerlabs.nomadtrack.ui.resources.diag_tracking_service
import com.fahrnerlabs.nomadtrack.ui.resources.diag_verify
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_back
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock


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
                title = { Text(stringResource(Res.string.diag_health_title)) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.staydetail_back))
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

            SectionLabel(stringResource(Res.string.diag_section_system))
            HealthRow(
                icon = Icons.Filled.Circle,
                iconTint = if (state.isTracking) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                iconSize = 12.dp,
                title = stringResource(Res.string.diag_tracking_service),
                detail = if (state.isTracking) {
                    stringResource(Res.string.diag_service_running)
                } else {
                    stringResource(Res.string.diag_service_stopped)
                },
            )
            HealthRow(
                icon = if (permissions.isFullyGranted) Icons.Outlined.Lock else Icons.Outlined.WarningAmber,
                iconTint = if (permissions.isFullyGranted) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.tertiary
                },
                title = stringResource(Res.string.diag_location_permissions),
                detail = when {
                    permissions.isFullyGranted -> stringResource(Res.string.diag_permissions_all_granted)
                    !permissions.foregroundGranted -> stringResource(Res.string.diag_permission_foreground_missing)
                    !permissions.backgroundGranted -> stringResource(Res.string.diag_permission_background_missing)
                    !permissions.notificationsGranted ->
                        stringResource(Res.string.diag_permission_notifications_missing)
                    else -> "—"
                },
                action = if (!permissions.isFullyGranted) {
                    stringResource(Res.string.diag_fix) to onFixPermissions
                } else {
                    null
                },
            )
            HealthRow(
                icon = if (permissions.batteryOptimizationIgnored) {
                    Icons.Outlined.BatteryFull
                } else {
                    Icons.Outlined.WarningAmber
                },
                iconTint = if (permissions.batteryOptimizationIgnored) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.tertiary
                },
                title = stringResource(Res.string.diag_battery_optimization),
                detail = if (permissions.batteryOptimizationIgnored) {
                    stringResource(Res.string.diag_battery_exempt)
                } else {
                    stringResource(Res.string.diag_battery_not_exempt)
                },
                action = if (!permissions.batteryOptimizationIgnored) {
                    stringResource(Res.string.diag_fix) to onFixBatteryOptimization
                } else {
                    null
                },
            )

            SectionLabel(stringResource(Res.string.diag_section_data))
            HealthRow(
                icon = Icons.Outlined.MyLocation,
                title = stringResource(Res.string.diag_last_ping),
                detail = state.lastPing?.let { ping ->
                    val time = formatDayMonthTime(ping.timestamp.toEpochMilliseconds())
                    val country = ping.countryCode?.let { "${CountryCatalog.nameFor(it)} ($it)" }
                        ?: stringResource(Res.string.diag_no_geocode)
                    "$time · $country"
                } ?: stringResource(Res.string.diag_no_pings_yet),
                mono = true,
            )
            HealthRow(
                icon = Icons.Outlined.Insights,
                title = stringResource(Res.string.diag_pings_recorded_title),
                detail = stringResource(
                    Res.string.diag_pings_counts,
                    state.pings24h,
                    state.pings7d,
                    state.pingsTotal,
                ),
                mono = true,
            )

            val integrity by viewModel.integrity.collectAsStateWithLifecycle()
            val result = integrity.result
            val sealedThrough = integrity.sealedThrough
            HealthRow(
                icon = when (result) {
                    is ChainVerification.Broken -> Icons.Outlined.GppBad
                    is ChainVerification.Verified -> Icons.Outlined.VerifiedUser
                    else -> Icons.Outlined.Shield
                },
                iconTint = when (result) {
                    is ChainVerification.Broken -> MaterialTheme.colorScheme.error
                    is ChainVerification.Verified -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                title = stringResource(Res.string.diag_evidence_integrity),
                detail = when {
                    integrity.verifying -> stringResource(Res.string.diag_integrity_verifying)
                    result is ChainVerification.Broken ->
                        stringResource(Res.string.diag_integrity_broken, result.atDay, result.reason)
                    result is ChainVerification.Verified ->
                        stringResource(
                            Res.string.diag_integrity_verified,
                            result.sealedDays,
                            result.headHash.take(12),
                        )
                    result is ChainVerification.Empty -> stringResource(Res.string.diag_integrity_none_sealed)
                    sealedThrough != null ->
                        stringResource(
                            Res.string.diag_integrity_sealed_through,
                            sealedThrough,
                            integrity.sealedDays,
                        )
                    else -> stringResource(Res.string.diag_integrity_none_sealed)
                },
                action = stringResource(Res.string.diag_verify) to { viewModel.verifyChain() },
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
                            text = stringResource(Res.string.diag_recent_pings_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(Res.string.diag_recent_pings_card_caption),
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
    val lastPingAgo = state.lastPing?.let { formatRelativeMinutes(it.timestamp.toEpochMilliseconds(), Clock.System.now().toEpochMilliseconds()) }
    val (container, onContainer, icon, headline) = when {
        !permissions.isFullyConfigured -> StatusFacet(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Outlined.WarningAmber, stringResource(Res.string.diag_status_setup_incomplete),
        )
        !state.isTracking -> StatusFacet(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Outlined.PauseCircle, stringResource(Res.string.diag_status_tracking_off),
        )
        lastPingAgo == null -> StatusFacet(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Outlined.Radar, stringResource(Res.string.diag_status_waiting_first_fix),
        )
        else -> StatusFacet(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Outlined.CheckCircle, stringResource(Res.string.diag_status_healthy),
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
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(32.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                lastPingAgo?.let { ago ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(Res.string.diag_status_last_ping_ago, ago),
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
    val icon: ImageVector,
    val headline: String,
)

@Composable
private fun HealthRow(
    icon: ImageVector,
    title: String,
    detail: String,
    action: Pair<String, () -> Unit>? = null,
    mono: Boolean = false,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconSize: Dp = 24.dp,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        IconLeadRow(
            icon = icon,
            title = title,
            subtitle = detail,
            style = IconLeadRowStyle(
                iconTint = iconTint,
                iconSize = iconSize,
                subtitleFontFamily = if (mono) FontFamily.Monospace else null,
            ),
            trailing = action?.let { (label, onClick) ->
                {
                    // TextButton, not clickable Text: 48 dp touch target (review 6.4.3).
                    TextButton(onClick = onClick) { Text(label) }
                }
            },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}


