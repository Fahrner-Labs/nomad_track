package com.fahrnerlabs.nomadtrack.permission

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.viewmodel.BaselineResolveState
import com.fahrnerlabs.nomadtrack.viewmodel.OnboardingViewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_all_set
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_back
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_baseline_confirmed
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_baseline_resolved
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_baseline_resolved_caption
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_baseline_resolving
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_baseline_skipped
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_baseline_waiting
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_confirm
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_continue
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_escape_hatch_question
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_finish_setup
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_granted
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
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_welcome_body
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_welcome_cta
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_welcome_privacy
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_welcome_disclaimer
import com.fahrnerlabs.nomadtrack.ui.resources.onboarding_welcome_title
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

private const val PAGE_WELCOME = 0
private const val PAGE_FOREGROUND = 1
private const val PAGE_BACKGROUND = 2
private const val PAGE_NOTIFICATIONS = 3
private const val PAGE_BATTERY = 4
private const val PAGE_BASELINE = 5
private const val PAGE_COUNT = 6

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
    // Kick off the country resolve the first time the user has granted the
    // foreground permission. The resolve is one-shot and idempotent.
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

    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val current = pagerState.currentPage

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            key = { it },
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (page) {
                    PAGE_WELCOME -> WelcomePage()
                    PAGE_FOREGROUND ->
                        PermissionPage(foreground, Res.string.onboarding_section_required, escapeHatch = true)
                    PAGE_BACKGROUND ->
                        PermissionPage(background, Res.string.onboarding_section_required, escapeHatch = true)
                    PAGE_NOTIFICATIONS ->
                        PermissionPage(notifications, Res.string.onboarding_section_required, escapeHatch = true)
                    PAGE_BATTERY ->
                        PermissionPage(battery, Res.string.onboarding_section_recommended, escapeHatch = false)
                    PAGE_BASELINE -> BaselinePage(
                        state = baselineState,
                        onConfirm = onboardingVm::confirmBaseline,
                        onRetry = onboardingVm::resolveCurrentCountry,
                        onSkip = onboardingVm::skip,
                    )
                }
            }
        }
        OnboardingNav(
            current = current,
            primaryEnabled = when (current) {
                PAGE_FOREGROUND -> state.foregroundGranted
                PAGE_BACKGROUND -> state.backgroundGranted
                PAGE_NOTIFICATIONS -> state.notificationsGranted
                PAGE_BASELINE -> state.isFullyGranted && baselineState.isResolvedOrSkipped
                else -> true // Welcome and the recommended battery page are skippable
            },
            allSet = state.isFullyConfigured && baselineState is BaselineResolveState.Confirmed,
            onBack = { scope.launch { pagerState.animateScrollToPage(current - 1) } },
            onNext = { scope.launch { pagerState.animateScrollToPage(current + 1) } },
            onFinish = onFinished,
        )
    }
}

private val BaselineResolveState.isResolvedOrSkipped: Boolean
    get() = this is BaselineResolveState.Confirmed || this is BaselineResolveState.Skipped

@Composable
private fun WelcomePage() {
    Spacer(Modifier.height(24.dp))
    IconBadge(Icons.Outlined.Public)
    Spacer(Modifier.height(28.dp))
    Text(
        text = stringResource(Res.string.onboarding_welcome_title),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(14.dp))
    Text(
        text = stringResource(Res.string.onboarding_welcome_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(18.dp))
    Text(
        text = stringResource(Res.string.onboarding_welcome_privacy),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(14.dp))
    Text(
        text = stringResource(Res.string.onboarding_welcome_disclaimer),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun PermissionPage(
    step: Step,
    sectionLabel: StringResource,
    escapeHatch: Boolean,
) {
    Spacer(Modifier.height(16.dp))
    Text(
        text = stringResource(sectionLabel).uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.height(20.dp))
    IconBadge(step.icon)
    Spacer(Modifier.height(24.dp))
    Text(
        text = step.title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(12.dp))
    Text(
        text = step.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(24.dp))
    if (step.granted) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(Res.string.onboarding_granted),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    } else {
        FilledTonalButton(
            onClick = step.onCta,
            enabled = step.active,
            modifier = Modifier.sizeIn(minHeight = 52.dp),
        ) {
            Text(step.cta)
        }
    }
    if (escapeHatch) {
        Spacer(Modifier.height(28.dp))
        EscapeHatch()
    }
}

@Composable
private fun BaselinePage(
    state: BaselineResolveState,
    onConfirm: () -> Unit,
    onRetry: () -> Unit,
    onSkip: () -> Unit,
) {
    Spacer(Modifier.height(16.dp))
    Text(
        text = stringResource(Res.string.onboarding_section_baseline),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(24.dp))
    IconBadge(Icons.Outlined.Public)
    Spacer(Modifier.height(24.dp))
    when (state) {
        BaselineResolveState.Idle ->
            CenterText(stringResource(Res.string.onboarding_baseline_waiting))
        BaselineResolveState.Resolving -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(Res.string.onboarding_baseline_resolving),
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
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            CenterText(stringResource(Res.string.onboarding_baseline_resolved_caption))
            Spacer(Modifier.height(16.dp))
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
        is BaselineResolveState.Confirmed ->
            Text(
                text = stringResource(
                    Res.string.onboarding_baseline_confirmed,
                    countryCodeToFlag(state.countryCode),
                    state.countryName,
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        is BaselineResolveState.Failed -> {
            CenterText(state.message)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onRetry) {
                    Text(stringResource(Res.string.onboarding_try_again))
                }
                TextButton(onClick = onSkip) {
                    Text(stringResource(Res.string.onboarding_skip))
                }
            }
        }
        BaselineResolveState.Skipped ->
            CenterText(stringResource(Res.string.onboarding_baseline_skipped))
    }
}

@Composable
private fun CenterText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun IconBadge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(44.dp),
        )
    }
}

@Composable
private fun OnboardingNav(
    current: Int,
    primaryEnabled: Boolean,
    allSet: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
) {
    val isLast = current == PAGE_BASELINE
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(PAGE_COUNT) { index ->
                val selected = index == current
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (selected) 9.dp else 7.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (current > 0) {
                TextButton(onClick = onBack) {
                    Text(stringResource(Res.string.onboarding_back))
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }
            Button(
                onClick = { if (isLast) onFinish() else onNext() },
                enabled = primaryEnabled,
                modifier = Modifier.sizeIn(minHeight = 52.dp),
            ) {
                Text(
                    text = when {
                        current == PAGE_WELCOME -> stringResource(Res.string.onboarding_welcome_cta)
                        isLast && allSet -> stringResource(Res.string.onboarding_all_set)
                        isLast -> stringResource(Res.string.onboarding_finish_setup)
                        else -> stringResource(Res.string.onboarding_continue)
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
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
        textAlign = TextAlign.Center,
    )
    TextButton(
        onClick = {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            context.startActivity(intent)
        },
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
