package com.fahrnerlabs.nomadtrack.permission

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.viewmodel.BaselineResolveState
import com.fahrnerlabs.nomadtrack.viewmodel.OnboardingViewModel
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_all_set
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_baseline_confirmed
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_baseline_resolved
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_baseline_resolved_caption
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_baseline_resolving
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_baseline_skipped
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_baseline_waiting
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_confirm
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_escape_hatch_question
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_finish_setup
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_granted
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_hero_body
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_hero_title
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_open_app_settings
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_retry
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_section_baseline
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_section_recommended
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_section_required
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_skip
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_step_background_cta
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_step_background_desc
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_step_background_title
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_step_battery_cta
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_step_battery_desc
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_step_battery_title
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_step_foreground_cta
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_step_foreground_desc
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_step_foreground_title
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_step_notifications_cta
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_step_notifications_desc
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_step_notifications_title
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_try_again
import org.koin.compose.viewmodel.koinViewModel

private data class Step(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val granted: Boolean,
    val active: Boolean,
    val cta: String,
    val onCta: () -> Unit,
)

@Composable
fun PermissionOnboardingScreen(
    onFinished: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val state = rememberLocationPermissionsState()
    val onboardingVm: OnboardingViewModel = koinViewModel()
    val baselineState by onboardingVm.state.collectAsStateWithLifecycle()
    // Kick off the country resolve the first time the user reaches a state
    // where they've granted the foreground permission. The resolve is one-
    // shot and idempotent.
    LaunchedEffect(state.foregroundGranted, baselineState) {
        if (state.foregroundGranted && baselineState is BaselineResolveState.Idle) {
            onboardingVm.resolveCurrentCountry()
        }
    }
    val foregroundLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { }
    val singlePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    val foreground = Step(
        icon = Icons.Outlined.LocationOn,
        title = stringResource(Res.string.onboarding_step_foreground_title),
        description = stringResource(Res.string.onboarding_step_foreground_desc),
        granted = state.foregroundGranted,
        active = state.nextNeeded == PermissionStep.Foreground,
        cta = stringResource(Res.string.onboarding_step_foreground_cta),
        onCta = {
            foregroundLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        },
    )
    val background = Step(
        icon = Icons.Outlined.Public,
        title = stringResource(Res.string.onboarding_step_background_title),
        description = stringResource(Res.string.onboarding_step_background_desc),
        granted = state.backgroundGranted,
        active = state.nextNeeded == PermissionStep.Background,
        cta = stringResource(Res.string.onboarding_step_background_cta),
        onCta = { singlePermissionLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION) },
    )
    val notifications = Step(
        icon = Icons.Outlined.NotificationsActive,
        title = stringResource(Res.string.onboarding_step_notifications_title),
        description = stringResource(Res.string.onboarding_step_notifications_desc),
        granted = state.notificationsGranted,
        active = state.nextNeeded == PermissionStep.Notifications,
        cta = stringResource(Res.string.onboarding_step_notifications_cta),
        onCta = { singlePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
    )
    val battery = Step(
        icon = Icons.Outlined.BatteryAlert,
        title = stringResource(Res.string.onboarding_step_battery_title),
        description = stringResource(Res.string.onboarding_step_battery_desc),
        granted = state.batteryOptimizationIgnored,
        active = state.nextNeeded == PermissionStep.BatteryOptimization,
        cta = stringResource(Res.string.onboarding_step_battery_cta),
        onCta = { launchBatteryOptimizationRequest(context) },
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Hero()
        Spacer(Modifier.height(24.dp))

        SectionLabel(stringResource(Res.string.onboarding_section_required))
        Spacer(Modifier.height(8.dp))
        StepRow(foreground)
        StepRow(background)
        StepRow(notifications)

        Spacer(Modifier.height(20.dp))
        SectionLabel(stringResource(Res.string.onboarding_section_recommended))
        Spacer(Modifier.height(8.dp))
        StepRow(battery)

        Spacer(Modifier.height(20.dp))
        SectionLabel(stringResource(Res.string.onboarding_section_baseline))
        Spacer(Modifier.height(8.dp))
        BaselineCountryRow(
            state = baselineState,
            onConfirm = onboardingVm::confirmBaseline,
            onRetry = onboardingVm::resolveCurrentCountry,
            onSkip = onboardingVm::skip,
        )

        Spacer(Modifier.height(20.dp))
        EscapeHatch()

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onFinished,
            enabled = state.isFullyGranted && baselineState.isResolvedOrSkipped,
            modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 56.dp),
        ) {
            Text(
                text = if (state.isFullyConfigured && baselineState is BaselineResolveState.Confirmed) {
                    stringResource(Res.string.onboarding_all_set)
                } else {
                    stringResource(Res.string.onboarding_finish_setup)
                },
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

private val BaselineResolveState.isResolvedOrSkipped: Boolean
    get() = this is BaselineResolveState.Confirmed || this is BaselineResolveState.Skipped

@Composable
private fun BaselineCountryRow(
    state: BaselineResolveState,
    onConfirm: () -> Unit,
    onRetry: () -> Unit,
    onSkip: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Public,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp).size(24.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            when (state) {
                BaselineResolveState.Idle -> {
                    Text(
                        text = stringResource(Res.string.onboarding_baseline_waiting),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                BaselineResolveState.Resolving -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.height(16.dp).sizeIn(maxWidth = 16.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.height(0.dp))
                        Text(
                            text = "  " + stringResource(Res.string.onboarding_baseline_resolving),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                is BaselineResolveState.Resolved -> {
                    Text(
                        text = stringResource(
                            Res.string.onboarding_baseline_resolved,
                            countryCodeToFlag(state.countryCode),
                            state.countryName,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(Res.string.onboarding_baseline_resolved_caption),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = onConfirm) {
                            Text(stringResource(Res.string.onboarding_confirm))
                        }
                        OutlinedButton(onClick = onRetry) {
                            Text(stringResource(Res.string.onboarding_retry))
                        }
                        TextButton(onClick = onSkip) {
                            Text(stringResource(Res.string.onboarding_skip))
                        }
                    }
                }
                is BaselineResolveState.Confirmed -> {
                    Text(
                        text = stringResource(
                            Res.string.onboarding_baseline_confirmed,
                            countryCodeToFlag(state.countryCode),
                            state.countryName,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
                is BaselineResolveState.Failed -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = onRetry) {
                            Text(stringResource(Res.string.onboarding_try_again))
                        }
                        TextButton(onClick = onSkip) {
                            Text(stringResource(Res.string.onboarding_skip))
                        }
                    }
                }
                BaselineResolveState.Skipped -> {
                    Text(
                        text = stringResource(Res.string.onboarding_baseline_skipped),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Hero() {
    Text(
        text = stringResource(Res.string.onboarding_hero_title),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(Res.string.onboarding_hero_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun StepRow(step: Step) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = step.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp).size(24.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                if (step.granted) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = stringResource(Res.string.onboarding_granted),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = step.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!step.granted) {
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = step.onCta,
                    enabled = step.active,
                ) {
                    Text(step.cta)
                }
            }
        }
    }
}

@Composable
private fun EscapeHatch() {
    val context = LocalContext.current
    Text(
        text = stringResource(Res.string.onboarding_escape_hatch_question),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(4.dp))
    TextButton(
        onClick = {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            context.startActivity(intent)
        },
        contentPadding = PaddingValues(0.dp),
    ) {
        Text(stringResource(Res.string.onboarding_open_app_settings))
    }
}

@Suppress("DEPRECATION")
private fun launchBatteryOptimizationRequest(context: Context) {
    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.fromParts("package", context.packageName, null)
    }
    context.startActivity(intent)
}
