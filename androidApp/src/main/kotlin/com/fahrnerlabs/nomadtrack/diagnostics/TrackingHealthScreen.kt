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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.ui.components.IconLeadRow
import com.fahrnerlabs.nomadtrack.ui.components.IconLeadRowStyle
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonSize
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainVerification
import com.fahrnerlabs.nomadtrack.ui.util.chainSegmentsText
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
import androidx.compose.ui.res.stringResource
import com.fahrnerlabs.nomadtrack.R
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons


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
                title = { Text(stringResource(R.string.diag_health_title)) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        NomadIcon(NomadIcons.ChevronLeft, stringResource(R.string.staydetail_back))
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

            SectionLabel(stringResource(R.string.diag_section_system))
            HealthRow(
                icon = NomadIcons.Circle,
                iconTint = if (state.isTracking) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                iconSize = 12.dp,
                title = stringResource(R.string.diag_tracking_service),
                detail = if (state.isTracking) {
                    stringResource(R.string.diag_service_running)
                } else {
                    stringResource(R.string.diag_service_stopped)
                },
            )
            HealthRow(
                icon = if (permissions.isFullyGranted) NomadIcons.Lock else NomadIcons.StatusWarn,
                iconTint = if (permissions.isFullyGranted) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.tertiary
                },
                title = stringResource(R.string.diag_location_permissions),
                detail = when {
                    permissions.isFullyGranted -> stringResource(R.string.diag_permissions_all_granted)
                    !permissions.foregroundGranted -> stringResource(R.string.diag_permission_foreground_missing)
                    !permissions.backgroundGranted -> stringResource(R.string.diag_permission_background_missing)
                    !permissions.notificationsGranted ->
                        stringResource(R.string.diag_permission_notifications_missing)
                    else -> "—"
                },
                action = if (!permissions.isFullyGranted) {
                    stringResource(R.string.diag_fix) to onFixPermissions
                } else {
                    null
                },
            )
            HealthRow(
                icon = if (permissions.batteryOptimizationIgnored) {
                    NomadIcons.BatteryFull
                } else {
                    NomadIcons.StatusWarn
                },
                iconTint = if (permissions.batteryOptimizationIgnored) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.tertiary
                },
                title = stringResource(R.string.diag_battery_optimization),
                detail = if (permissions.batteryOptimizationIgnored) {
                    stringResource(R.string.diag_battery_exempt)
                } else {
                    stringResource(R.string.diag_battery_not_exempt)
                },
                action = if (!permissions.batteryOptimizationIgnored) {
                    stringResource(R.string.diag_fix) to onFixBatteryOptimization
                } else {
                    null
                },
            )

            SectionLabel(stringResource(R.string.diag_section_data))
            HealthRow(
                icon = NomadIcons.LocateFixed,
                title = stringResource(R.string.diag_last_ping),
                detail = state.lastPing?.let { ping ->
                    val time = formatDayMonthTime(ping.timestamp.toEpochMilliseconds())
                    val country = ping.countryCode?.let { "${CountryCatalog.nameFor(it)} ($it)" }
                        ?: stringResource(R.string.diag_no_geocode)
                    "$time · $country"
                } ?: stringResource(R.string.diag_no_pings_yet),
                mono = true,
            )
            HealthRow(
                icon = NomadIcons.ChartNoAxesCombined,
                title = stringResource(R.string.diag_pings_recorded_title),
                detail = stringResource(
                    R.string.diag_pings_counts,
                    state.pings24h,
                    state.pings7d,
                    state.pingsTotal,
                ),
                mono = true,
            )

            val integrity by viewModel.integrity.collectAsStateWithLifecycle()
            val result = integrity.result
            val sealedThrough = integrity.sealedThrough
            val hasBroken = result is ChainVerification.Segments && result.hasBroken
            val allVerified = result is ChainVerification.Segments && result.allVerified
            HealthRow(
                icon = when {
                    hasBroken -> NomadIcons.ShieldX
                    allVerified -> NomadIcons.ShieldCheck
                    else -> NomadIcons.Shield
                },
                iconTint = when {
                    hasBroken -> MaterialTheme.colorScheme.error
                    allVerified -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                title = stringResource(R.string.diag_evidence_integrity),
                detail = when {
                    integrity.verifying -> stringResource(R.string.diag_integrity_verifying)
                    result is ChainVerification.Segments -> chainSegmentsText(result.segments)
                    result is ChainVerification.Empty -> stringResource(R.string.diag_integrity_none_sealed)
                    sealedThrough != null ->
                        stringResource(
                            R.string.diag_integrity_sealed_through,
                            sealedThrough,
                            integrity.sealedDays,
                        )
                    else -> stringResource(R.string.diag_integrity_none_sealed)
                },
                action = stringResource(R.string.diag_verify) to { viewModel.verifyChain() },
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
                            text = stringResource(R.string.diag_recent_pings_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.diag_recent_pings_card_caption),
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
    val facet = when {
        !permissions.isFullyConfigured -> StatusFacet(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            NomadIcons.StatusWarn, stringResource(R.string.diag_status_setup_incomplete),
        )
        !state.isTracking -> StatusFacet(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            NomadIcons.CirclePause, stringResource(R.string.diag_status_tracking_off),
        )
        lastPingAgo == null -> StatusFacet(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            NomadIcons.Radar, stringResource(R.string.diag_status_waiting_first_fix),
        )
        else -> StatusFacet(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            NomadIcons.StatusGood, stringResource(R.string.diag_status_healthy),
        )
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = facet.container,
            contentColor = facet.onContainer,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            NomadIcon(icon = facet.icon, contentDescription = null, size = 32.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = facet.headline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                lastPingAgo?.let { ago ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.diag_status_last_ping_ago, ago),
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
                    NomadButton(
                        text = label,
                        onClick = onClick,
                        style = NomadButtonStyle.Quiet,
                        size = NomadButtonSize.Compact,
                    )
                }
            },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}


