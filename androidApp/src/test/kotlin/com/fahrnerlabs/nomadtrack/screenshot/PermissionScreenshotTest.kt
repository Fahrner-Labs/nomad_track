package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.permission.LocationPermissionsState
import com.fahrnerlabs.nomadtrack.permission.OnboardingBaselineActions
import com.fahrnerlabs.nomadtrack.permission.OnboardingBaselineScreen
import com.fahrnerlabs.nomadtrack.permission.TrackingSetupActions
import com.fahrnerlabs.nomadtrack.permission.TrackingSetupContent
import com.fahrnerlabs.nomadtrack.permission.TrackingSetupStep
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.viewmodel.BaselineResolveState
import com.github.takahirom.roborazzi.captureRoboImage
import java.util.Locale
import java.util.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val deniedPermissions = LocationPermissionsState(
    foregroundGranted = false,
    backgroundGranted = false,
    notificationsGranted = false,
    batteryOptimizationIgnored = false,
)

private val readyPermissions = LocationPermissionsState(
    foregroundGranted = true,
    backgroundGranted = true,
    notificationsGranted = false,
    batteryOptimizationIgnored = false,
)

private fun permissionStateContent(stateName: String): @Composable () -> Unit = {
    when (stateName) {
        "baseline_idle" -> BaselineFrame(BaselineResolveState.Idle)
        "baseline_denied" -> BaselineFrame(
            BaselineResolveState.Idle,
            permissionDenied = true,
            permissionPermanentlyDenied = true,
        )
        "baseline_resolved" -> BaselineFrame(BaselineResolveState.Resolved("DE", "Germany"))
        "baseline_confirmed" -> BaselineFrame(BaselineResolveState.Confirmed("DE", "Germany"))
        "setup_intro" -> SetupFrame(TrackingSetupStep.Intro, deniedPermissions)
        "setup_background" -> SetupFrame(TrackingSetupStep.Background, deniedPermissions)
        "setup_battery" -> SetupFrame(TrackingSetupStep.Battery, readyPermissions)
        "setup_notifications" -> SetupFrame(TrackingSetupStep.Notifications, readyPermissions)
        "setup_done" -> SetupFrame(TrackingSetupStep.Done, readyPermissions)
        else -> error("unknown permission state: $stateName")
    }
}

@Composable
private fun BaselineFrame(
    state: BaselineResolveState,
    permissionDenied: Boolean = false,
    permissionPermanentlyDenied: Boolean = false,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box {
            OnboardingBaselineScreen(
                state = state,
                permissionDenied = permissionDenied,
                permissionPermanentlyDenied = permissionPermanentlyDenied,
                actions = OnboardingBaselineActions(
                    onUseCurrentLocation = {},
                    onPickCountry = {},
                    onConfirm = {},
                    onRetryResolve = {},
                    onSkip = {},
                    onOpenSettings = {},
                ),
            )
        }
    }
}

@Composable
private fun SetupFrame(step: TrackingSetupStep, permissions: LocationPermissionsState) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                ScreenHeader.Pushed(
                    title = stringResource(R.string.tracking_setup_title),
                    onNavigationClick = {},
                )
            },
        ) { inner ->
            TrackingSetupContent(
                step = step,
                permissions = permissions,
                actions = TrackingSetupActions(
                    onTurnOnClick = {},
                    onRetryForeground = {},
                    onAllowBackground = {},
                    onRetryBackground = {},
                    onAllowBattery = {},
                    onSkipBattery = {},
                    onContinueBattery = {},
                    onAllowNotifications = {},
                    onSkipNotifications = {},
                    onOpenSettings = {},
                    onClose = {},
                ),
                modifier = Modifier.padding(inner),
            )
        }
    }
}

private fun ComposeContentTestRule.capturePermissionGolden(
    fileName: String,
    stateName: String,
    darkTheme: Boolean,
    fontScale: Float = 1f,
) {
    setContent {
        val baseDensity = LocalDensity.current
        NomadTrackTheme(darkTheme = darkTheme) {
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
            ) {
                permissionStateContent(stateName)()
            }
        }
    }
    waitForIdle()
    onRoot().captureRoboImage("$fileName.png")
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class PermissionScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previousTimeZone: TimeZone
    private lateinit var previousLocale: Locale

    @Before
    fun pin() {
        previousTimeZone = TimeZone.getDefault()
        previousLocale = Locale.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        Locale.setDefault(Locale.US)
    }

    @After
    fun restore() {
        TimeZone.setDefault(previousTimeZone)
        Locale.setDefault(previousLocale)
    }

    @Test
    fun baselineIdleLight() = composeRule.capturePermissionGolden(
        "permission_baseline_idle_en_light",
        "baseline_idle",
        darkTheme = false,
    )
    @Test
    fun baselineIdleDark() = composeRule.capturePermissionGolden(
        "permission_baseline_idle_en_dark",
        "baseline_idle",
        darkTheme = true,
    )
    @Test
    fun baselineDeniedLight() = composeRule.capturePermissionGolden(
        "permission_baseline_denied_en_light",
        "baseline_denied",
        darkTheme = false,
    )
    @Test
    fun baselineDeniedDark() = composeRule.capturePermissionGolden(
        "permission_baseline_denied_en_dark",
        "baseline_denied",
        darkTheme = true,
    )
    @Test
    fun baselineResolvedLight() = composeRule.capturePermissionGolden(
        "permission_baseline_resolved_en_light",
        "baseline_resolved",
        darkTheme = false,
    )
    @Test
    fun baselineResolvedDark() = composeRule.capturePermissionGolden(
        "permission_baseline_resolved_en_dark",
        "baseline_resolved",
        darkTheme = true,
    )
    @Test
    fun baselineConfirmedLight() = composeRule.capturePermissionGolden(
        "permission_baseline_confirmed_en_light",
        "baseline_confirmed",
        darkTheme = false,
    )
    @Test
    fun baselineConfirmedDark() = composeRule.capturePermissionGolden(
        "permission_baseline_confirmed_en_dark",
        "baseline_confirmed",
        darkTheme = true,
    )
    @Test
    fun setupIntroLight() = composeRule.capturePermissionGolden(
        "permission_setup_intro_en_light",
        "setup_intro",
        darkTheme = false,
    )
    @Test
    fun setupIntroDark() = composeRule.capturePermissionGolden(
        "permission_setup_intro_en_dark",
        "setup_intro",
        darkTheme = true,
    )
    @Test
    fun setupBackgroundLight() = composeRule.capturePermissionGolden(
        "permission_setup_background_en_light",
        "setup_background",
        darkTheme = false,
    )
    @Test
    fun setupBackgroundDark() = composeRule.capturePermissionGolden(
        "permission_setup_background_en_dark",
        "setup_background",
        darkTheme = true,
    )
    @Test
    fun setupBatteryLight() = composeRule.capturePermissionGolden(
        "permission_setup_battery_en_light",
        "setup_battery",
        darkTheme = false,
    )
    @Test
    fun setupBatteryDark() = composeRule.capturePermissionGolden(
        "permission_setup_battery_en_dark",
        "setup_battery",
        darkTheme = true,
    )
    @Test
    fun setupNotificationsLight() = composeRule.capturePermissionGolden(
        "permission_setup_notifications_en_light",
        "setup_notifications",
        darkTheme = false,
    )
    @Test
    fun setupNotificationsDark() = composeRule.capturePermissionGolden(
        "permission_setup_notifications_en_dark",
        "setup_notifications",
        darkTheme = true,
    )
    @Test
    fun setupDoneLight() = composeRule.capturePermissionGolden(
        "permission_setup_done_en_light",
        "setup_done",
        darkTheme = false,
    )
    @Test
    fun setupDoneDark() = composeRule.capturePermissionGolden(
        "permission_setup_done_en_dark",
        "setup_done",
        darkTheme = true,
    )
    @Test
    fun baselineIdleLargeLight() = composeRule.capturePermissionGolden(
        "permission_baseline_idle_en_large_light",
        "baseline_idle",
        darkTheme = false,
        fontScale = 2f,
    )
    @Test
    fun setupDoneLargeLight() = composeRule.capturePermissionGolden(
        "permission_setup_done_en_large_light",
        "setup_done",
        darkTheme = false,
        fontScale = 2f,
    )
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-rDE-w411dp-h891dp-420dpi", application = Application::class)
class PermissionScreenshotDeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previousTimeZone: TimeZone
    private lateinit var previousLocale: Locale

    @Before
    fun pin() {
        previousTimeZone = TimeZone.getDefault()
        previousLocale = Locale.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        Locale.setDefault(Locale.GERMANY)
    }

    @After
    fun restore() {
        TimeZone.setDefault(previousTimeZone)
        Locale.setDefault(previousLocale)
    }

    @Test
    fun baselineIdleLight() = composeRule.capturePermissionGolden(
        "permission_baseline_idle_de_light",
        "baseline_idle",
        darkTheme = false,
    )
    @Test
    fun baselineIdleDark() = composeRule.capturePermissionGolden(
        "permission_baseline_idle_de_dark",
        "baseline_idle",
        darkTheme = true,
    )
    @Test
    fun baselineDeniedLight() = composeRule.capturePermissionGolden(
        "permission_baseline_denied_de_light",
        "baseline_denied",
        darkTheme = false,
    )
    @Test
    fun baselineDeniedDark() = composeRule.capturePermissionGolden(
        "permission_baseline_denied_de_dark",
        "baseline_denied",
        darkTheme = true,
    )
    @Test
    fun baselineResolvedLight() = composeRule.capturePermissionGolden(
        "permission_baseline_resolved_de_light",
        "baseline_resolved",
        darkTheme = false,
    )
    @Test
    fun baselineResolvedDark() = composeRule.capturePermissionGolden(
        "permission_baseline_resolved_de_dark",
        "baseline_resolved",
        darkTheme = true,
    )
    @Test
    fun baselineConfirmedLight() = composeRule.capturePermissionGolden(
        "permission_baseline_confirmed_de_light",
        "baseline_confirmed",
        darkTheme = false,
    )
    @Test
    fun baselineConfirmedDark() = composeRule.capturePermissionGolden(
        "permission_baseline_confirmed_de_dark",
        "baseline_confirmed",
        darkTheme = true,
    )
    @Test
    fun setupIntroLight() = composeRule.capturePermissionGolden(
        "permission_setup_intro_de_light",
        "setup_intro",
        darkTheme = false,
    )
    @Test
    fun setupIntroDark() = composeRule.capturePermissionGolden(
        "permission_setup_intro_de_dark",
        "setup_intro",
        darkTheme = true,
    )
    @Test
    fun setupBackgroundLight() = composeRule.capturePermissionGolden(
        "permission_setup_background_de_light",
        "setup_background",
        darkTheme = false,
    )
    @Test
    fun setupBackgroundDark() = composeRule.capturePermissionGolden(
        "permission_setup_background_de_dark",
        "setup_background",
        darkTheme = true,
    )
    @Test
    fun setupBatteryLight() = composeRule.capturePermissionGolden(
        "permission_setup_battery_de_light",
        "setup_battery",
        darkTheme = false,
    )
    @Test
    fun setupBatteryDark() = composeRule.capturePermissionGolden(
        "permission_setup_battery_de_dark",
        "setup_battery",
        darkTheme = true,
    )
    @Test
    fun setupNotificationsLight() = composeRule.capturePermissionGolden(
        "permission_setup_notifications_de_light",
        "setup_notifications",
        darkTheme = false,
    )
    @Test
    fun setupNotificationsDark() = composeRule.capturePermissionGolden(
        "permission_setup_notifications_de_dark",
        "setup_notifications",
        darkTheme = true,
    )
    @Test
    fun setupDoneLight() = composeRule.capturePermissionGolden(
        "permission_setup_done_de_light",
        "setup_done",
        darkTheme = false,
    )
    @Test
    fun setupDoneDark() = composeRule.capturePermissionGolden(
        "permission_setup_done_de_dark",
        "setup_done",
        darkTheme = true,
    )
    @Test
    fun baselineIdleLargeLight() = composeRule.capturePermissionGolden(
        "permission_baseline_idle_de_large_light",
        "baseline_idle",
        darkTheme = false,
        fontScale = 2f,
    )
    @Test
    fun setupDoneLargeLight() = composeRule.capturePermissionGolden(
        "permission_setup_done_de_large_light",
        "setup_done",
        darkTheme = false,
        fontScale = 2f,
    )
}
