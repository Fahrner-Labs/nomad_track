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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel

private data class Step(
    val emoji: String,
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

    val foreground = Step(
        emoji = "📍",
        title = "Location while app is open",
        description = "Detects your country when you are using the app.",
        granted = state.foregroundGranted,
        active = state.nextNeeded == PermissionStep.Foreground,
        cta = "Allow location",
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
        emoji = "🌍",
        title = "Location in the background",
        description = "Detect border crossings even when the app is closed. " +
            "Android opens system settings — choose \"Allow all the time\".",
        granted = state.backgroundGranted,
        active = state.nextNeeded == PermissionStep.Background,
        cta = "Allow in background",
        onCta = { singlePermissionLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION) },
    )
    val notifications = Step(
        emoji = "🔔",
        title = "Notifications",
        description = "Required for the persistent tracking notification.",
        granted = state.notificationsGranted,
        active = state.nextNeeded == PermissionStep.Notifications,
        cta = "Allow notifications",
        onCta = { singlePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
    )
    val battery = Step(
        emoji = "🪫",
        title = "Disable battery optimization",
        description = "Stops Android Doze from pausing the tracker. Without this, " +
            "ping intervals stretch from 30 min to several hours.",
        granted = state.batteryOptimizationIgnored,
        active = state.nextNeeded == PermissionStep.BatteryOptimization,
        cta = "Disable optimization",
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

        SectionLabel("Required")
        Spacer(Modifier.height(8.dp))
        StepRow(foreground)
        StepRow(background)
        StepRow(notifications)

        Spacer(Modifier.height(20.dp))
        SectionLabel("Recommended")
        Spacer(Modifier.height(8.dp))
        StepRow(battery)

        Spacer(Modifier.height(20.dp))
        EscapeHatch()

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onFinished,
            enabled = state.isFullyGranted,
            modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 56.dp),
        ) {
            Text(
                text = if (state.isFullyConfigured) "All set" else "Finish setup",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Hero() {
    Text(
        text = "Set up tracking",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = "NomadTrack records which country you are in so you can prove residence days. " +
            "Data stays on this device.",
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
        Text(
            text = step.emoji,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 2.dp),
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
                    Text(
                        text = "✓",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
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
        text = "Need to change a \"don't ask again\" choice?",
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
