package com.fahrnerlabs.nomadtrack.permission

import android.Manifest
import android.content.Context
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fahrnerlabs.nomadtrack.tracking.hasForegroundLocationPermission

data class LocationPermissionsState(
    val foregroundGranted: Boolean,
    val backgroundGranted: Boolean,
    val notificationsGranted: Boolean,
    val batteryOptimizationIgnored: Boolean,
) {
    /** Tracking needs foreground and background location; everything else is optional. */
    val isTrackingReady: Boolean
        get() = foregroundGranted && backgroundGranted

    companion object {
        fun read(context: Context): LocationPermissionsState {
            val powerManager = context.getSystemService<PowerManager>()
            return LocationPermissionsState(
                foregroundGranted = context.hasForegroundLocationPermission(),
                backgroundGranted = context.isGranted(Manifest.permission.ACCESS_BACKGROUND_LOCATION),
                notificationsGranted = context.isGranted(Manifest.permission.POST_NOTIFICATIONS),
                batteryOptimizationIgnored = powerManager
                    ?.isIgnoringBatteryOptimizations(context.packageName) == true,
            )
        }
    }
}

private fun Context.isGranted(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == android.content.pm.PackageManager.PERMISSION_GRANTED

@Composable
fun rememberLocationPermissionsState(): LocationPermissionsState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var state by remember { mutableStateOf(LocationPermissionsState.read(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                state = LocationPermissionsState.read(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return state
}
