package com.fahrnerlabs.nomadtrack.permission

enum class TrackingSetupStep {
    Intro,
    ForegroundDenied,
    Background,
    BackgroundDenied,
    Battery,
    Notifications,
    Done,
}

/** Pure step policy for the guided tracking setup; the composable owns the launchers. */
object TrackingSetupFlow {

    fun afterLocationGranted(
        backgroundGranted: Boolean,
        batteryOptimizationIgnored: Boolean,
        notificationsGranted: Boolean,
    ): TrackingSetupStep = when {
        !backgroundGranted -> TrackingSetupStep.Background
        else -> afterTrackingStarted(batteryOptimizationIgnored, notificationsGranted)
    }

    fun afterTrackingStarted(
        batteryOptimizationIgnored: Boolean,
        notificationsGranted: Boolean,
    ): TrackingSetupStep = when {
        !batteryOptimizationIgnored -> TrackingSetupStep.Battery
        !notificationsGranted -> TrackingSetupStep.Notifications
        else -> TrackingSetupStep.Done
    }

    fun afterBattery(notificationsGranted: Boolean): TrackingSetupStep =
        if (notificationsGranted) TrackingSetupStep.Done else TrackingSetupStep.Notifications

    fun afterNotifications(): TrackingSetupStep = TrackingSetupStep.Done
}
