package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.model.CountryDetailUiState
import com.fahrnerlabs.nomadtrack.ui.screens.CountryDetailScreen
import com.fahrnerlabs.nomadtrack.ui.screens.CountryDetailScreenActions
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

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "en-rUS-w411dp-h891dp-420dpi",
    application = Application::class,
)
class CountryDetailScreenScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previousTimeZone: TimeZone
    private lateinit var previousLocale: Locale

    @Before
    fun pinTimeZoneAndLocale() {
        previousTimeZone = TimeZone.getDefault()
        previousLocale = Locale.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        Locale.setDefault(Locale.US)
    }

    @After
    fun restoreTimeZoneAndLocale() {
        TimeZone.setDefault(previousTimeZone)
        Locale.setDefault(previousLocale)
    }

    @Test
    fun countryDetailLight() = capture("country_detail_light", darkTheme = false) {
        countryDetailScreen(ScreenshotSampleData.countryDetailState)
    }

    @Test
    fun countryDetailDark() = capture("country_detail_dark", darkTheme = true) {
        countryDetailScreen(ScreenshotSampleData.countryDetailState)
    }

    @Test
    fun countryDetailEditedLight() = capture("country_detail_edited_light", darkTheme = false) {
        countryDetailScreen(ScreenshotSampleData.countryDetailEditedState)
    }

    @Test
    fun countryDetailEditedDark() = capture("country_detail_edited_dark", darkTheme = true) {
        countryDetailScreen(ScreenshotSampleData.countryDetailEditedState)
    }

    @Test
    fun countryDetailWarningLight() = capture("country_detail_warning_light", darkTheme = false) {
        countryDetailScreen(ScreenshotSampleData.countryDetailWarningState)
    }

    @Test
    fun countryDetailWarningDark() = capture("country_detail_warning_dark", darkTheme = true) {
        countryDetailScreen(ScreenshotSampleData.countryDetailWarningState)
    }

    @Test
    fun countryDetailLimitReachedLight() = capture("country_detail_limit_reached_light", darkTheme = false) {
        countryDetailScreen(ScreenshotSampleData.countryDetailLimitReachedState)
    }

    @Test
    fun countryDetailLimitReachedDark() = capture("country_detail_limit_reached_dark", darkTheme = true) {
        countryDetailScreen(ScreenshotSampleData.countryDetailLimitReachedState)
    }

    @Test
    fun countryDetailLittleDataLight() = capture("country_detail_little_data_light", darkTheme = false) {
        countryDetailScreen(ScreenshotSampleData.countryDetailLittleDataState)
    }

    @Test
    fun countryDetailLittleDataDark() = capture("country_detail_little_data_dark", darkTheme = true) {
        countryDetailScreen(ScreenshotSampleData.countryDetailLittleDataState)
    }

    @Test
    fun countryDetailEmptyLight() = capture("country_detail_empty_light", darkTheme = false) {
        countryDetailScreen(ScreenshotSampleData.countryDetailEmptyState)
    }

    @Test
    fun countryDetailEmptyDark() = capture("country_detail_empty_dark", darkTheme = true) {
        countryDetailScreen(ScreenshotSampleData.countryDetailEmptyState)
    }

    @Test
    fun countryDetailLoadingLight() = capture("country_detail_loading_light", darkTheme = false) {
        countryDetailScreen(ScreenshotSampleData.countryDetailLoadingState)
    }

    @Test
    fun countryDetailLoadingDark() = capture("country_detail_loading_dark", darkTheme = true) {
        countryDetailScreen(ScreenshotSampleData.countryDetailLoadingState)
    }

    @Test
    fun countryDetailLargeLight() = capture("country_detail_large_light", darkTheme = false, fontScale = 2f) {
        countryDetailScreen(ScreenshotSampleData.countryDetailState)
    }

    @Test
    fun countryDetailLargeDark() = capture("country_detail_large_dark", darkTheme = true, fontScale = 2f) {
        countryDetailScreen(ScreenshotSampleData.countryDetailState)
    }

    @Composable
    private fun countryDetailScreen(state: CountryDetailUiState) {
        CountryDetailScreen(
            state = state,
            busy = false,
            actions = CountryDetailScreenActions(
                onBack = {},
                onStayClick = {},
                onVisaClick = {},
                onAddVisaClick = {},
                onAddStay = { _, _, _, _, _ -> },
            ),
        )
    }

    private fun capture(
        name: String,
        darkTheme: Boolean,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            if (fontScale == 1f) {
                NomadTrackTheme(darkTheme = darkTheme) { content() }
            } else {
                val baseDensity = LocalDensity.current
                NomadTrackTheme(darkTheme = darkTheme) {
                    CompositionLocalProvider(
                        LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
                    ) {
                        content()
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("$name.png")
    }
}
