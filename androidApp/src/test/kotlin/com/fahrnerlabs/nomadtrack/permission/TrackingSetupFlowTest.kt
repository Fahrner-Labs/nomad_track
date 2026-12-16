package com.fahrnerlabs.nomadtrack.permission

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackingSetupFlowTest {

    @Test
    fun `after foreground grant asks for background when missing`() {
        assertEquals(
            TrackingSetupStep.Background,
            TrackingSetupFlow.afterLocationGranted(
                backgroundGranted = false,
                batteryOptimizationIgnored = false,
                notificationsGranted = false,
            ),
        )
    }

    @Test
    fun `tracking ready moves to optional battery then notifications then done`() {
        assertEquals(
            TrackingSetupStep.Battery,
            TrackingSetupFlow.afterLocationGranted(
                backgroundGranted = true,
                batteryOptimizationIgnored = false,
                notificationsGranted = false,
            ),
        )
        assertEquals(
            TrackingSetupStep.Notifications,
            TrackingSetupFlow.afterTrackingStarted(
                batteryOptimizationIgnored = true,
                notificationsGranted = false,
            ),
        )
        assertEquals(
            TrackingSetupStep.Done,
            TrackingSetupFlow.afterTrackingStarted(
                batteryOptimizationIgnored = true,
                notificationsGranted = true,
            ),
        )
    }

    @Test
    fun `skipping battery or notifications never blocks tracking`() {
        assertEquals(TrackingSetupStep.Notifications, TrackingSetupFlow.afterBattery(notificationsGranted = false))
        assertEquals(TrackingSetupStep.Done, TrackingSetupFlow.afterBattery(notificationsGranted = true))
        assertEquals(TrackingSetupStep.Done, TrackingSetupFlow.afterNotifications())
    }
}
