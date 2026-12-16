package com.fahrnerlabs.nomadtrack.permission

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * State for the guided tracking setup. Each step is entered only after the
 * previous explanation and permission outcome; tracking starts once foreground
 * and background location are both granted.
 */
class TrackingSetupState(
    private val context: Context,
    private val onStartTracking: () -> Unit,
    startAtBattery: Boolean = false,
) {
    private val batteryOnly = startAtBattery
    var step by mutableStateOf(
        if (startAtBattery) TrackingSetupStep.Battery else TrackingSetupStep.Intro,
    )
    var foregroundPermanentlyDenied by mutableStateOf(false)
    var backgroundPermanentlyDenied by mutableStateOf(false)

    private var trackingStarted = false
    private var batteryRequested = false

    private fun startTrackingOnce() {
        if (!trackingStarted) {
            trackingStarted = true
            onStartTracking()
        }
    }

    private fun advanceAfterForeground(fresh: LocationPermissionsState) {
        if (!fresh.backgroundGranted) {
            step = TrackingSetupStep.Background
            return
        }
        startTrackingOnce()
        step = TrackingSetupFlow.afterTrackingStarted(
            batteryOptimizationIgnored = fresh.batteryOptimizationIgnored,
            notificationsGranted = fresh.notificationsGranted,
        )
    }

    private fun advanceAfterBackground(fresh: LocationPermissionsState) {
        startTrackingOnce()
        step = TrackingSetupFlow.afterTrackingStarted(
            batteryOptimizationIgnored = fresh.batteryOptimizationIgnored,
            notificationsGranted = fresh.notificationsGranted,
        )
    }

    /** Returns true when the caller should launch the foreground permission request. */
    fun requestForeground(permissions: LocationPermissionsState): Boolean = when {
        permissions.foregroundGranted -> {
            advanceAfterForeground(LocationPermissionsState.read(context))
            false
        }
        foregroundPermanentlyDenied -> {
            step = TrackingSetupStep.ForegroundDenied
            false
        }
        else -> true
    }

    fun onForegroundResult() {
        val fresh = LocationPermissionsState.read(context)
        if (fresh.foregroundGranted) {
            foregroundPermanentlyDenied = false
            advanceAfterForeground(fresh)
        } else {
            foregroundPermanentlyDenied = !context.canAskForForegroundAgain()
            step = TrackingSetupStep.ForegroundDenied
        }
    }

    fun onForegroundGranted(permissions: LocationPermissionsState) {
        if (permissions.foregroundGranted && step == TrackingSetupStep.ForegroundDenied) {
            foregroundPermanentlyDenied = false
            advanceAfterForeground(LocationPermissionsState.read(context))
        } else if (permissions.foregroundGranted && step == TrackingSetupStep.Intro) {
            foregroundPermanentlyDenied = false
        }
    }

    /** Returns true when the caller should launch the background permission request. */
    fun requestBackground(): Boolean {
        if (backgroundPermanentlyDenied) {
            step = TrackingSetupStep.BackgroundDenied
            return false
        }
        return true
    }

    fun onBackgroundResult() {
        val fresh = LocationPermissionsState.read(context)
        if (fresh.backgroundGranted) {
            backgroundPermanentlyDenied = false
            advanceAfterBackground(fresh)
        } else {
            backgroundPermanentlyDenied = !context.canAskForBackgroundAgain()
            step = TrackingSetupStep.BackgroundDenied
        }
    }

    fun onBackgroundGranted(permissions: LocationPermissionsState) {
        if (permissions.backgroundGranted &&
            (step == TrackingSetupStep.BackgroundDenied || step == TrackingSetupStep.Background)
        ) {
            backgroundPermanentlyDenied = false
            advanceAfterBackground(LocationPermissionsState.read(context))
        }
    }

    fun allowBattery() {
        batteryRequested = true
        context.launchBatteryOptimizationRequest()
    }

    fun onBatteryState(permissions: LocationPermissionsState) {
        if (step == TrackingSetupStep.Battery &&
            batteryRequested &&
            permissions.batteryOptimizationIgnored
        ) {
            batteryRequested = false
            step = if (batteryOnly) {
                TrackingSetupStep.Done
            } else {
                TrackingSetupFlow.afterBattery(permissions.notificationsGranted)
            }
        }
    }

    fun skipBattery(permissions: LocationPermissionsState) {
        step = if (batteryOnly) {
            TrackingSetupStep.Done
        } else {
            TrackingSetupFlow.afterBattery(permissions.notificationsGranted)
        }
    }

    fun onNotificationResult() {
        step = TrackingSetupFlow.afterNotifications()
    }

    fun skipNotifications() {
        step = TrackingSetupFlow.afterNotifications()
    }

    fun onNotificationsGranted(permissions: LocationPermissionsState) {
        if (step == TrackingSetupStep.Notifications && permissions.notificationsGranted) {
            step = TrackingSetupFlow.afterNotifications()
        }
    }
}

/** Whether a denied permission can still be requested again from the app. */
internal fun Context.canAskForForegroundAgain(): Boolean {
    val activity = findActivity() ?: return true
    return androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(
        activity,
        android.Manifest.permission.ACCESS_FINE_LOCATION,
    ) || androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(
        activity,
        android.Manifest.permission.ACCESS_COARSE_LOCATION,
    )
}

internal fun Context.canAskForBackgroundAgain(): Boolean {
    val activity = findActivity() ?: return true
    return androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(
        activity,
        android.Manifest.permission.ACCESS_BACKGROUND_LOCATION,
    )
}
