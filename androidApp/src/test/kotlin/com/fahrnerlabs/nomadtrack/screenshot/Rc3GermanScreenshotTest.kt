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
import com.fahrnerlabs.nomadtrack.ui.screens.CountryDetailScreen
import com.fahrnerlabs.nomadtrack.ui.screens.CountryDetailScreenActions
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

private val rc3CountryActions = CountryDetailScreenActions(
    onBack = {},
    onStayClick = {},
    onVisaClick = {},
    onAddVisaClick = {},
    onAddStay = { _, _, _, _, _ -> },
)

/**
 * German goldens for Today, Country detail and Statistics at 1.0x and 2.0x font in light
 * and dark, so the German wording and wrapping are reviewable beside the English pair.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "de-rDE-w411dp-h891dp-420dpi",
    application = Application::class,
)
class Rc3GermanScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previousTimeZone: TimeZone
    private lateinit var previousLocale: Locale

    @Before
    fun pinTimeZoneAndLocale() {
        previousTimeZone = TimeZone.getDefault()
        previousLocale = Locale.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        Locale.setDefault(Locale.GERMANY)
    }

    @After
    fun restoreTimeZoneAndLocale() {
        TimeZone.setDefault(previousTimeZone)
        Locale.setDefault(previousLocale)
    }

    @Test
    fun overviewDeLight() = capture("overview_de_light", darkTheme = false, fontScale = 1f) {
        OverviewScreen(
            state = OverviewSampleData.insideState,
            busy = false,
            actions = rc3OverviewActions,
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewDeDark() = capture("overview_de_dark", darkTheme = true, fontScale = 1f) {
        OverviewScreen(
            state = OverviewSampleData.insideState,
            busy = false,
            actions = rc3OverviewActions,
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewDeLargeLight() = capture("overview_de_large_light", darkTheme = false, fontScale = 2f) {
        OverviewScreen(
            state = OverviewSampleData.insideState,
            busy = false,
            actions = rc3OverviewActions,
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun overviewDeLargeDark() = capture("overview_de_large_dark", darkTheme = true, fontScale = 2f) {
        OverviewScreen(
            state = OverviewSampleData.insideState,
            busy = false,
            actions = rc3OverviewActions,
            clock = OverviewSampleData.clock,
        )
    }

    @Test
    fun countryDetailDeLight() = capture("country_detail_de_light", darkTheme = false, fontScale = 1f) {
        CountryDetailScreen(
            state = ScreenshotSampleData.countryDetailState,
            busy = false,
            actions = rc3CountryActions,
        )
    }

    @Test
    fun countryDetailDeDark() = capture("country_detail_de_dark", darkTheme = true, fontScale = 1f) {
        CountryDetailScreen(
            state = ScreenshotSampleData.countryDetailState,
            busy = false,
            actions = rc3CountryActions,
        )
    }

    @Test
    fun countryDetailDeLargeLight() = capture("country_detail_de_large_light", darkTheme = false, fontScale = 2f) {
        CountryDetailScreen(
            state = ScreenshotSampleData.countryDetailState,
            busy = false,
            actions = rc3CountryActions,
        )
    }

    @Test
    fun countryDetailDeLargeDark() = capture("country_detail_de_large_dark", darkTheme = true, fontScale = 2f) {
        CountryDetailScreen(
            state = ScreenshotSampleData.countryDetailState,
            busy = false,
            actions = rc3CountryActions,
        )
    }

    @Test
    fun statsDeLight() = capture("stats_de_light", darkTheme = false, fontScale = 1f) {
        StatsScreen(state = ScreenshotSampleData.statsState, busy = false, actions = rc3StatsActions)
    }

    @Test
    fun statsDeDark() = capture("stats_de_dark", darkTheme = true, fontScale = 1f) {
        StatsScreen(state = ScreenshotSampleData.statsState, busy = false, actions = rc3StatsActions)
    }

    @Test
    fun statsDeLargeLight() = capture("stats_de_large_light", darkTheme = false, fontScale = 2f) {
        StatsScreen(state = ScreenshotSampleData.statsState, busy = false, actions = rc3StatsActions)
    }

    @Test
    fun statsDeLargeDark() = capture("stats_de_large_dark", darkTheme = true, fontScale = 2f) {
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
