package com.fahrnerlabs.nomadtrack.permission

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold

/** Guided tracking setup, opened only when the user chooses to turn tracking on. */
@Composable
fun TrackingSetupScreen(
    onClose: () -> Unit,
    onStartTracking: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    startAtBattery: Boolean = false,
) {
    val context = LocalContext.current
    val permissions = rememberLocationPermissionsState()
    val latestStartTracking by rememberUpdatedState(onStartTracking)
    val state = remember(startAtBattery) {
        TrackingSetupState(context, { latestStartTracking() }, startAtBattery)
    }

    val foregroundLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { state.onForegroundResult() }
    val backgroundLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { state.onBackgroundResult() }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { state.onNotificationResult() }

    val requestForeground: () -> Unit = {
        if (state.requestForeground(permissions)) {
            foregroundLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }
    val requestBackground: () -> Unit = {
        if (state.requestBackground()) {
            backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
    }

    LaunchedEffect(permissions) {
        state.onForegroundGranted(permissions)
        state.onBackgroundGranted(permissions)
        state.onBatteryState(permissions)
        state.onNotificationsGranted(permissions)
    }

    val actions = TrackingSetupActions(
        onTurnOnClick = requestForeground,
        onRetryForeground = requestForeground,
        onAllowBackground = requestBackground,
        onRetryBackground = requestBackground,
        onAllowBattery = state::allowBattery,
        onSkipBattery = { state.skipBattery(permissions) },
        onContinueBattery = { state.skipBattery(permissions) },
        onAllowNotifications = {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        },
        onSkipNotifications = state::skipNotifications,
        onOpenSettings = context::openAppSettings,
        onClose = onClose,
    )

    ScreenScaffold(
        modifier = modifier.fillMaxSize().padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = stringResource(R.string.tracking_setup_title),
                onNavigationClick = onClose,
            )
        },
    ) { innerPadding ->
        TrackingSetupContent(
            step = state.step,
            permissions = permissions,
            actions = actions,
            denied = TrackingSetupDenied(
                foregroundPermanentlyDenied = state.foregroundPermanentlyDenied,
                backgroundPermanentlyDenied = state.backgroundPermanentlyDenied,
            ),
            modifier = Modifier.padding(innerPadding),
        )
    }
}

data class TrackingSetupActions(
    val onTurnOnClick: () -> Unit,
    val onRetryForeground: () -> Unit,
    val onAllowBackground: () -> Unit,
    val onRetryBackground: () -> Unit,
    val onAllowBattery: () -> Unit,
    val onSkipBattery: () -> Unit,
    val onContinueBattery: () -> Unit,
    val onAllowNotifications: () -> Unit,
    val onSkipNotifications: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onClose: () -> Unit,
)

data class TrackingSetupDenied(
    val foregroundPermanentlyDenied: Boolean = false,
    val backgroundPermanentlyDenied: Boolean = false,
)

@Composable
fun TrackingSetupContent(
    step: TrackingSetupStep,
    permissions: LocationPermissionsState,
    actions: TrackingSetupActions,
    denied: TrackingSetupDenied = TrackingSetupDenied(),
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (step) {
                TrackingSetupStep.Intro -> IntroContent()
                TrackingSetupStep.ForegroundDenied -> DeniedContent(
                    icon = NomadIcons.MapPin,
                    title = stringResource(R.string.tracking_setup_foreground_denied_title),
                    body = stringResource(R.string.tracking_setup_foreground_denied_body),
                )
                TrackingSetupStep.Background -> BackgroundContent()
                TrackingSetupStep.BackgroundDenied -> DeniedContent(
                    icon = NomadIcons.Globe,
                    title = stringResource(R.string.tracking_setup_background_denied_title),
                    body = stringResource(R.string.tracking_setup_background_denied_body),
                )
                TrackingSetupStep.Battery -> BatteryContent(permissions.batteryOptimizationIgnored)
                TrackingSetupStep.Notifications -> NotificationsContent()
                TrackingSetupStep.Done -> DoneContent(permissions)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            when (step) {
                TrackingSetupStep.Intro -> IntroActions(actions.onTurnOnClick, actions.onClose)
                TrackingSetupStep.ForegroundDenied -> DeniedActions(
                    permanentlyDenied = denied.foregroundPermanentlyDenied,
                    tagPrefix = "tracking_foreground",
                    actions = DeniedCallbacks(
                        onRetry = actions.onRetryForeground,
                        onOpenSettings = actions.onOpenSettings,
                        onClose = actions.onClose,
                    ),
                )
                TrackingSetupStep.Background -> BackgroundActions(actions.onAllowBackground, actions.onClose)
                TrackingSetupStep.BackgroundDenied -> DeniedActions(
                    permanentlyDenied = denied.backgroundPermanentlyDenied,
                    tagPrefix = "tracking_background",
                    actions = DeniedCallbacks(
                        onRetry = actions.onRetryBackground,
                        onOpenSettings = actions.onOpenSettings,
                        onClose = actions.onClose,
                    ),
                )
                TrackingSetupStep.Battery -> BatteryActions(
                    ignored = permissions.batteryOptimizationIgnored,
                    onAllow = actions.onAllowBattery,
                    onSkip = actions.onSkipBattery,
                    onContinue = actions.onContinueBattery,
                )
                TrackingSetupStep.Notifications -> NotificationsActions(
                    onAllow = actions.onAllowNotifications,
                    onSkip = actions.onSkipNotifications,
                )
                TrackingSetupStep.Done -> DoneActions(actions.onClose)
            }
        }
    }
}

@Composable
private fun IntroContent() {
    StepIcon(NomadIcons.LocateFixed)
    StepTitle(stringResource(R.string.tracking_setup_intro_title))
    StepBody(stringResource(R.string.tracking_setup_intro_body))
}

@Composable
private fun IntroActions(onTurnOnClick: () -> Unit, onClose: () -> Unit) {
    NomadButton(
        text = stringResource(R.string.tracking_setup_turn_on),
        onClick = onTurnOnClick,
        block = true,
        modifier = Modifier.testTag("tracking_turn_on"),
    )
    Spacer(Modifier.height(8.dp))
    NomadButton(
        text = stringResource(R.string.tracking_setup_not_now),
        onClick = onClose,
        style = NomadButtonStyle.Quiet,
        block = true,
        modifier = Modifier.testTag("tracking_intro_not_now"),
    )
}

@Composable
private fun BackgroundContent() {
    StepIcon(NomadIcons.Globe)
    StepTitle(stringResource(R.string.tracking_setup_background_title))
    StepBody(stringResource(R.string.tracking_setup_background_body))
}

@Composable
private fun BackgroundActions(onAllow: () -> Unit, onClose: () -> Unit) {
    NomadButton(
        text = stringResource(R.string.tracking_setup_background_allow),
        onClick = onAllow,
        block = true,
        modifier = Modifier.testTag("tracking_background_allow"),
    )
    Spacer(Modifier.height(8.dp))
    NomadButton(
        text = stringResource(R.string.tracking_setup_not_now),
        onClick = onClose,
        style = NomadButtonStyle.Quiet,
        block = true,
        modifier = Modifier.testTag("tracking_background_not_now"),
    )
}

private data class DeniedCallbacks(
    val onRetry: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onClose: () -> Unit,
)

@Composable
private fun DeniedContent(icon: ImageVector, title: String, body: String) {
    StepIcon(icon)
    StepTitle(title)
    StepBody(body)
}

@Composable
private fun DeniedActions(
    permanentlyDenied: Boolean,
    tagPrefix: String,
    actions: DeniedCallbacks,
) {
    if (!permanentlyDenied) {
        NomadButton(
            text = stringResource(R.string.tracking_setup_retry),
            onClick = actions.onRetry,
            block = true,
            modifier = Modifier.testTag("${tagPrefix}_retry"),
        )
        Spacer(Modifier.height(8.dp))
    }
    NomadButton(
        text = stringResource(R.string.onboarding_open_app_settings),
        onClick = actions.onOpenSettings,
        style = if (permanentlyDenied) NomadButtonStyle.Primary else NomadButtonStyle.Secondary,
        block = true,
        modifier = Modifier.testTag("${tagPrefix}_settings"),
    )
    Spacer(Modifier.height(8.dp))
    NomadButton(
        text = stringResource(R.string.tracking_setup_not_now),
        onClick = actions.onClose,
        style = NomadButtonStyle.Quiet,
        block = true,
    )
}

@Composable
private fun BatteryContent(ignored: Boolean) {
    StepIcon(NomadIcons.BatteryWarning)
    StepTitle(stringResource(R.string.tracking_setup_battery_title))
    StepBody(stringResource(R.string.tracking_setup_battery_body))
    if (ignored) {
        Spacer(Modifier.height(16.dp))
        StatusLine(stringResource(R.string.tracking_setup_battery_allowed))
    }
}

@Composable
private fun BatteryActions(
    ignored: Boolean,
    onAllow: () -> Unit,
    onSkip: () -> Unit,
    onContinue: () -> Unit,
) {
    if (ignored) {
        NomadButton(
            text = stringResource(R.string.tracking_setup_continue),
            onClick = onContinue,
            block = true,
            modifier = Modifier.testTag("tracking_battery_continue"),
        )
    } else {
        NomadButton(
            text = stringResource(R.string.tracking_setup_battery_allow),
            onClick = onAllow,
            block = true,
            modifier = Modifier.testTag("tracking_battery_allow"),
        )
        Spacer(Modifier.height(8.dp))
        NomadButton(
            text = stringResource(R.string.tracking_setup_not_now),
            onClick = onSkip,
            style = NomadButtonStyle.Quiet,
            block = true,
            modifier = Modifier.testTag("tracking_battery_skip"),
        )
    }
}

@Composable
private fun NotificationsContent() {
    StepIcon(NomadIcons.BellRing)
    StepTitle(stringResource(R.string.tracking_setup_notifications_title))
    StepBody(stringResource(R.string.tracking_setup_notifications_body))
}

@Composable
private fun NotificationsActions(onAllow: () -> Unit, onSkip: () -> Unit) {
    NomadButton(
        text = stringResource(R.string.tracking_setup_notifications_allow),
        onClick = onAllow,
        block = true,
        modifier = Modifier.testTag("tracking_notifications_allow"),
    )
    Spacer(Modifier.height(8.dp))
    NomadButton(
        text = stringResource(R.string.tracking_setup_not_now),
        onClick = onSkip,
        style = NomadButtonStyle.Quiet,
        block = true,
        modifier = Modifier.testTag("tracking_notifications_skip"),
    )
}

@Composable
private fun DoneContent(permissions: LocationPermissionsState) {
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        NomadIcon(
            icon = NomadIcons.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            size = 44.dp,
        )
    }
    Spacer(Modifier.height(24.dp))
    StepTitle(stringResource(R.string.tracking_setup_done_title))
    StepBody(stringResource(R.string.tracking_setup_done_body))
    if (!permissions.batteryOptimizationIgnored) {
        Spacer(Modifier.height(16.dp))
        SetupNote(
            icon = NomadIcons.BatteryWarning,
            text = stringResource(R.string.tracking_setup_done_battery_note),
            modifier = Modifier.testTag("tracking_done_battery_note"),
        )
    }
    if (!permissions.notificationsGranted) {
        Spacer(Modifier.height(8.dp))
        SetupNote(
            icon = NomadIcons.Bell,
            text = stringResource(R.string.tracking_setup_done_notifications_note),
            modifier = Modifier.testTag("tracking_done_notifications_note"),
        )
    }
}

@Composable
private fun DoneActions(onClose: () -> Unit) {
    NomadButton(
        text = stringResource(R.string.tracking_setup_done_cta),
        onClick = onClose,
        block = true,
        modifier = Modifier.testTag("tracking_done"),
    )
}

@Composable
private fun SetupNote(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        NomadIcon(
            icon = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            size = 20.dp,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StepIcon(icon: ImageVector) {
    Spacer(Modifier.height(8.dp))
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        NomadIcon(
            icon = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            size = 44.dp,
        )
    }
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun StepTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun StepBody(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun StatusLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}
