package com.fahrnerlabs.nomadtrack.permission

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class StepCardData(
    val index: Int,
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
    val foregroundLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { }
    val singlePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Intro()
        Spacer(Modifier.height(24.dp))
        ForegroundStep(state) {
            foregroundLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
        BackgroundStep(state) {
            singlePermissionLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
        NotificationsStep(state) {
            singlePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        BatteryStep(state) { launchBatteryOptimizationRequest(context) }
        Spacer(Modifier.height(16.dp))
        AppSettingsEscapeHatch()
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onFinished,
            enabled = state.isFullyGranted,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (state.isFullyConfigured) "All set" else "Finish setup")
        }
    }
}

@Composable
private fun Intro() {
    Text(
        text = "Set up tracking",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = "NomadTrack records which country you are in so you can prove residence days. " +
            "Data lives on this device unless you opt into sync.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ForegroundStep(state: LocationPermissionsState, onCta: () -> Unit) {
    StepCard(
        StepCardData(
            index = 1,
            title = "Location while app is open",
            description = "Detects your country when you are using the app.",
            granted = state.foregroundGranted,
            active = state.nextNeeded == PermissionStep.Foreground,
            cta = "Allow location",
            onCta = onCta,
        ),
    )
}

@Composable
private fun BackgroundStep(state: LocationPermissionsState, onCta: () -> Unit) {
    StepCard(
        StepCardData(
            index = 2,
            title = "Location in the background",
            description = "Lets us detect border crossings even when the app is closed. " +
                "Android opens system settings — choose \"Allow all the time\".",
            granted = state.backgroundGranted,
            active = state.nextNeeded == PermissionStep.Background,
            cta = "Allow in background",
            onCta = onCta,
        ),
    )
}

@Composable
private fun NotificationsStep(state: LocationPermissionsState, onCta: () -> Unit) {
    StepCard(
        StepCardData(
            index = 3,
            title = "Notifications",
            description = "Required for the persistent tracking notification.",
            granted = state.notificationsGranted,
            active = state.nextNeeded == PermissionStep.Notifications,
            cta = "Allow notifications",
            onCta = onCta,
        ),
    )
}

@Composable
private fun BatteryStep(state: LocationPermissionsState, onCta: () -> Unit) {
    StepCard(
        StepCardData(
            index = 4,
            title = "Battery optimization (recommended)",
            description = "Stops Android Doze Mode from pausing the tracker after a few " +
                "hours. Without this, ping intervals can stretch from 30 min to several hours.",
            granted = state.batteryOptimizationIgnored,
            active = state.nextNeeded == PermissionStep.BatteryOptimization,
            cta = "Disable battery optimization",
            onCta = onCta,
        ),
    )
}

@Composable
private fun AppSettingsEscapeHatch() {
    val context = LocalContext.current
    Text(
        text = "Need to change a \"don't ask again\" choice? Open app settings.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            context.startActivity(intent)
        },
    ) {
        Text("Open app settings")
    }
}

@Suppress("DEPRECATION")
private fun launchBatteryOptimizationRequest(context: Context) {
    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.fromParts("package", context.packageName, null)
    }
    context.startActivity(intent)
}

@Composable
private fun StepCard(data: StepCardData) {
    val containerColor = when {
        data.granted -> MaterialTheme.colorScheme.secondaryContainer
        data.active -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            StepCardHeader(title = "${data.index}. ${data.title}", granted = data.granted)
            Spacer(Modifier.height(6.dp))
            Text(
                text = data.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!data.granted) {
                Spacer(Modifier.height(12.dp))
                Button(onClick = data.onCta, enabled = data.active) {
                    Text(data.cta)
                }
            }
        }
    }
}

@Composable
private fun StepCardHeader(title: String, granted: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        if (granted) {
            Box(
                modifier = Modifier.padding(start = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Granted",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}
