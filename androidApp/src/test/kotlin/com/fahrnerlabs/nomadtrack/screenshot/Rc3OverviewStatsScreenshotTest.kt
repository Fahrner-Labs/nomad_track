package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.model.OverviewSampleData
import com.fahrnerlabs.nomadtrack.ui.screens.OverviewScreen
import com.fahrnerlabs.nomadtrack.ui.screens.OverviewScreenActions
import com.fahrnerlabs.nomadtrack.ui.screens.StatsScreen
import com.fahrnerlabs.nomadtrack.ui.screens.StatsScreenActions
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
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

private val rc3OverviewActions = OverviewScreenActions(
    onSeeAllStaysClick = {},
    on183DayCardClick = {},
    onSchengenCardClick = {},
    onStayClick = {},
    onCountryClick = {},
    onAddVisaClick = {},
    onBackupStatusClick = {},
    onWeakDaysClick = {},
    onVisaExpiryClick = {},
    onPersonalDocumentClick = {},
    onProfileClick = {},
    onSettingsClick = {},
    onCheckTrackingClick = {},
    onAddStay = { _, _, _, _, _ -> },
)

private val rc3StatsActions = StatsScreenActions(
    onBack = {},
    onCheckTrackingClick = {},
    onAddStay = { _, _, _, _, _ -> },
)

/** Today's extra rows and the 2.0x font goldens for Today and Statistics. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "en-rUS-w411dp-h891dp-420dpi",
    application = Application::class,
)
class Rc3OverviewStatsScreenshotTest {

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
    fun overviewRowsLight() = capture("overview_rows_light", darkTheme = false, fontScale = 1f) {
        OverviewScreen(
            state = ScreenshotSampleData.overviewRowsState,
            busy = false,
            actions = rc3OverviewActions,
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewRowsDark() = capture("overview_rows_dark", darkTheme = true, fontScale = 1f) {
        OverviewScreen(
            state = ScreenshotSampleData.overviewRowsState,
            busy = false,
            actions = rc3OverviewActions,
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewLargeLight() = capture("overview_large_light", darkTheme = false, fontScale = 2f) {
        OverviewScreen(
            state = OverviewSampleData.insideState,
            busy = false,
            actions = rc3OverviewActions,
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewLargeDark() = capture("overview_large_dark", darkTheme = true, fontScale = 2f) {
        OverviewScreen(
            state = OverviewSampleData.insideState,
            busy = false,
            actions = rc3OverviewActions,
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun statsLargeLight() = capture("stats_large_light", darkTheme = false, fontScale = 2f) {
        StatsScreen(state = ScreenshotSampleData.statsState, busy = false, actions = rc3StatsActions)
    }

    @Test
    fun statsLargeDark() = capture("stats_large_dark", darkTheme = true, fontScale = 2f) {
        StatsScreen(state = ScreenshotSampleData.statsState, busy = false, actions = rc3StatsActions)
    }

    private fun capture(
        name: String,
        darkTheme: Boolean,
        fontScale: Float,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            NomadTrackTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
                ) {
                    content()
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("$name.png")
    }
}
