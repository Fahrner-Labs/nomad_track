package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.usecase.NoSchengenForecastReason
import com.fahrnerlabs.nomadtrack.ui.model.OverviewSampleData
import com.fahrnerlabs.nomadtrack.ui.model.TodayForecastUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayItemUi
import com.fahrnerlabs.nomadtrack.ui.screens.TodayHeroCard
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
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

/**
 * Goldens for the no-forecast reasons that the Today hero-by-rule layout does not reach on its own
 * (outside the area, no current stay). The other reasons are covered on the full Today goldens.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "en-rUS-w411dp-h891dp-420dpi",
    application = Application::class,
)
class TodayForecastScreenshotTest {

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
    fun forecastNoneOutsideLight() = capture(
        "forecast_none_outside_light",
        darkTheme = false,
        reason = NoSchengenForecastReason.OUTSIDE_AREA,
    )

    @Test
    fun forecastNoneOutsideDark() = capture(
        "forecast_none_outside_dark",
        darkTheme = true,
        reason = NoSchengenForecastReason.OUTSIDE_AREA,
    )

    @Test
    fun forecastNoneNoCurrentStayLight() = capture(
        "forecast_none_no_current_stay_light",
        darkTheme = false,
        reason = NoSchengenForecastReason.NO_CURRENT_STAY,
    )

    @Test
    fun forecastNoneNoCurrentStayDark() = capture(
        "forecast_none_no_current_stay_dark",
        darkTheme = true,
        reason = NoSchengenForecastReason.NO_CURRENT_STAY,
    )

    private fun capture(
        name: String,
        darkTheme: Boolean,
        reason: NoSchengenForecastReason,
    ) {
        val limits = OverviewSampleData.clearState.todayLimits!!
        val baseHero = limits.hero as TodayItemUi.Limit
        val hero = baseHero.copy(
            forecast = TodayForecastUi.Unavailable(reason = reason, recordedDays = 106),
        )
        composeRule.setContent {
            NomadTrackTheme(darkTheme = darkTheme) {
                HeroOnPage(hero)
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("$name.png")
    }

    @Composable
    private fun HeroOnPage(hero: TodayItemUi.Limit) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.nomadColors.page)
                .padding(16.dp),
        ) {
            TodayHeroCard(
                item = hero,
                recordedDays = 106,
                onClick = null,
            )
        }
    }
}
