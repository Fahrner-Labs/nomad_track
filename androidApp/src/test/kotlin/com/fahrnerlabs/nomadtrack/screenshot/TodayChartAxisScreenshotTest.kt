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
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayLimitKind
import com.fahrnerlabs.nomadtrack.ui.model.TodayChartPointUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayChartUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayItemUi
import com.fahrnerlabs.nomadtrack.ui.screens.TodayHeroCard
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.github.takahirom.roborazzi.captureRoboImage
import java.util.Locale
import java.util.TimeZone
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Chart axis near the end of the year: the Today label must not collide with the end date. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "en-rUS-w411dp-h891dp-420dpi",
    application = Application::class,
)
class TodayChartAxisScreenshotTest {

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
    fun yearEndLight() = capture("today_chart_year_end_light", darkTheme = false)

    @Test
    fun yearEndDark() = capture("today_chart_year_end_dark", darkTheme = true)

    private fun capture(name: String, darkTheme: Boolean) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = darkTheme) {
                ChartPreview()
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("$name.png")
    }

    @Composable
    private fun ChartPreview() {
        val today = LocalDate(2026, 12, 26)
        val start = LocalDate(2026, 1, 1)
        val end = LocalDate(2026, 12, 31)
        val points = (0..(today.toEpochDays() - start.toEpochDays())).map { offset ->
            val date = LocalDate.fromEpochDays(start.toEpochDays() + offset)
            val progress = offset.toFloat() / (end.toEpochDays() - start.toEpochDays()).toFloat()
            TodayChartPointUi(date, (150 * progress).toInt())
        }
        val hero = TodayItemUi.Limit(
            kind = TodayLimitKind.RULE_183,
            level = StatusLevel.NORMAL,
            limitDays = 183,
            daysUsed = 150,
            daysLeft = 33,
            countryCode = "DE",
            countryName = "Germany",
            chart = TodayChartUi(
                points = points,
                limit = 183,
                windowStart = start,
                windowEnd = end,
                today = today,
            ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.nomadColors.page)
                .padding(16.dp),
        ) {
            TodayHeroCard(
                item = hero,
                recordedDays = 300,
                onClick = null,
            )
        }
    }
}
