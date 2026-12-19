@file:Suppress("MaxLineLength")

package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.ui.model.RecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.StayWeakDaysUi
import com.fahrnerlabs.nomadtrack.ui.model.StaysUiState
import com.fahrnerlabs.nomadtrack.ui.screens.StaysScreen
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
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
import kotlin.time.Instant

private fun staysAt(date: String): Long = Instant.parse("${date}T12:00:00Z").toEpochMilliseconds()

private val staysFrameRows = listOf(
    RecentStayUi(24, "PT", "Portugal", staysAt("2026-12-03"), null, 13, StayConfidence.HIGH),
    RecentStayUi(23, "ES", "Spain", staysAt("2026-11-12"), staysAt("2026-12-02"), 21, StayConfidence.MEDIUM),
    RecentStayUi(22, "PT", "Portugal", staysAt("2026-10-19"), staysAt("2026-11-11"), 24, StayConfidence.HIGH),
    RecentStayUi(21, "TH", "Thailand", staysAt("2026-09-20"), staysAt("2026-10-18"), 29, StayConfidence.LOW),
    RecentStayUi(20, "ID", "Indonesia", staysAt("2026-08-04"), staysAt("2026-08-12"), 9, StayConfidence.LOW),
)

private val staysOlderRows: List<RecentStayUi> = run {
    val codes = listOf("FR", "IT", "ES", "PT", "MA", "DE", "JP", "MX", "TR", "VN")
    val names = mapOf(
        "FR" to "France", "IT" to "Italy", "ES" to "Spain", "PT" to "Portugal", "MA" to "Morocco",
        "DE" to "Germany", "JP" to "Japan", "MX" to "Mexico", "TR" to "Turkey", "VN" to "Vietnam",
    )
    (19 downTo 1).map { id ->
        val index = 19 - id
        val code = codes[index % codes.size]
        val startDay = 15 + index * 14
        val start = java.time.LocalDate.of(2026, 7, 1).minusDays(startDay.toLong())
        val end = start.plusDays(6)
        RecentStayUi(
            id = id.toLong(),
            countryCode = code,
            countryName = names.getValue(code),
            entryEpochMs = java.time.Instant.parse("${start}T12:00:00Z").toEpochMilli(),
            exitEpochMs = java.time.Instant.parse("${end}T12:00:00Z").toEpochMilli(),
            durationDays = 7,
            confidence = if (id % 3 == 0) StayConfidence.MEDIUM else StayConfidence.HIGH,
        )
    }
}

private val staysWeakDays = mapOf(
    23L to StayWeakDaysUi(3, LocalDate(2026, 11, 12), LocalDate(2026, 11, 14)),
    21L to StayWeakDaysUi(5, LocalDate(2026, 10, 2), LocalDate(2026, 10, 6)),
    20L to StayWeakDaysUi(2, LocalDate(2026, 8, 4), LocalDate(2026, 8, 5)),
)

private val staysDefaultState = StaysUiState(
    stays = staysFrameRows + staysOlderRows,
    weakDaysByStay = staysWeakDays,
)

private val staysLongState = StaysUiState(
    stays = staysFrameRows.mapIndexed { index, stay ->
        when (index) {
            0 -> stay.copy(countryCode = "AE", countryName = "United Arab Emirates")
            1 -> stay.copy(countryCode = "BA", countryName = "Bosnia and Herzegovina")
            else -> stay
        }
    } + staysOlderRows,
    weakDaysByStay = staysWeakDays,
)

private fun staysTestState(stateName: String): Pair<StaysUiState, Boolean> = when (stateName) {
    "default" -> staysDefaultState to false
    "attention" -> staysDefaultState to true
    "attention_empty" -> StaysUiState(stays = staysDefaultState.stays) to true
    "empty" -> StaysUiState(stays = emptyList()) to false
    "loading" -> StaysUiState(stays = emptyList(), isLoading = true) to false
    "long" -> staysLongState to false
    else -> error("unknown stays state $stateName")
}

@Composable
private fun staysScreenContent(state: StaysUiState, attention: Boolean) {
    StaysScreen(
        state = state,
        busy = false,
        onBack = {},
        onStayClick = {},
        onAddStay = { _, _, _, _, _ -> },
        initialAttention = attention,
    )
}

private fun ComposeContentTestRule.captureStaysGolden(
    fileName: String,
    darkTheme: Boolean,
    fontScale: Float,
    stateName: String,
) {
    val (state, attention) = staysTestState(stateName)
    setContent {
        val baseDensity = LocalDensity.current
        NomadTrackTheme(darkTheme = darkTheme) {
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
            ) {
                staysScreenContent(state, attention)
            }
        }
    }
    waitForIdle()
    onRoot().captureRoboImage("$fileName.png")
}

private fun pinStaysLocale(locale: Locale): Pair<TimeZone, Locale> {
    val previousZone = TimeZone.getDefault()
    val previousLocale = Locale.getDefault()
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    Locale.setDefault(locale)
    return previousZone to previousLocale
}

private fun restoreStaysLocale(previous: Pair<TimeZone, Locale>) {
    TimeZone.setDefault(previous.first)
    Locale.setDefault(previous.second)
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class StaysScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previous: Pair<TimeZone, Locale>

    @Before
    fun pin() {
        previous = pinStaysLocale(Locale.US)
    }

    @After
    fun restore() {
        restoreStaysLocale(previous)
    }

    @Test
    fun StaysDefaultEnDefaultLight() = composeRule.captureStaysGolden("stays_default_en_default_light", false, 1.0f, "default")

    @Test
    fun StaysDefaultEnDefaultDark() = composeRule.captureStaysGolden("stays_default_en_default_dark", true, 1.0f, "default")

    @Test
    fun StaysDefaultEnLargeLight() = composeRule.captureStaysGolden("stays_default_en_large_light", false, 2.0f, "default")

    @Test
    fun StaysDefaultEnLargeDark() = composeRule.captureStaysGolden("stays_default_en_large_dark", true, 2.0f, "default")

    @Test
    fun StaysAttentionEnDefaultLight() = composeRule.captureStaysGolden("stays_attention_en_default_light", false, 1.0f, "attention")

    @Test
    fun StaysAttentionEnDefaultDark() = composeRule.captureStaysGolden("stays_attention_en_default_dark", true, 1.0f, "attention")

    @Test
    fun StaysAttentionEnLargeLight() = composeRule.captureStaysGolden("stays_attention_en_large_light", false, 2.0f, "attention")

    @Test
    fun StaysAttentionEnLargeDark() = composeRule.captureStaysGolden("stays_attention_en_large_dark", true, 2.0f, "attention")

    @Test
    fun StaysAttentionEmptyEnDefaultLight() = composeRule.captureStaysGolden("stays_attention_empty_en_default_light", false, 1.0f, "attention_empty")

    @Test
    fun StaysAttentionEmptyEnDefaultDark() = composeRule.captureStaysGolden("stays_attention_empty_en_default_dark", true, 1.0f, "attention_empty")

    @Test
    fun StaysAttentionEmptyEnLargeLight() = composeRule.captureStaysGolden("stays_attention_empty_en_large_light", false, 2.0f, "attention_empty")

    @Test
    fun StaysAttentionEmptyEnLargeDark() = composeRule.captureStaysGolden("stays_attention_empty_en_large_dark", true, 2.0f, "attention_empty")

    @Test
    fun StaysEmptyEnDefaultLight() = composeRule.captureStaysGolden("stays_empty_en_default_light", false, 1.0f, "empty")

    @Test
    fun StaysEmptyEnDefaultDark() = composeRule.captureStaysGolden("stays_empty_en_default_dark", true, 1.0f, "empty")

    @Test
    fun StaysEmptyEnLargeLight() = composeRule.captureStaysGolden("stays_empty_en_large_light", false, 2.0f, "empty")

    @Test
    fun StaysEmptyEnLargeDark() = composeRule.captureStaysGolden("stays_empty_en_large_dark", true, 2.0f, "empty")

    @Test
    fun StaysLoadingEnDefaultLight() = composeRule.captureStaysGolden("stays_loading_en_default_light", false, 1.0f, "loading")

    @Test
    fun StaysLoadingEnDefaultDark() = composeRule.captureStaysGolden("stays_loading_en_default_dark", true, 1.0f, "loading")

    @Test
    fun StaysLoadingEnLargeLight() = composeRule.captureStaysGolden("stays_loading_en_large_light", false, 2.0f, "loading")

    @Test
    fun StaysLoadingEnLargeDark() = composeRule.captureStaysGolden("stays_loading_en_large_dark", true, 2.0f, "loading")

    @Test
    fun StaysLongEnDefaultLight() = composeRule.captureStaysGolden("stays_long_en_default_light", false, 1.0f, "long")

    @Test
    fun StaysLongEnDefaultDark() = composeRule.captureStaysGolden("stays_long_en_default_dark", true, 1.0f, "long")

    @Test
    fun StaysLongEnLargeLight() = composeRule.captureStaysGolden("stays_long_en_large_light", false, 2.0f, "long")

    @Test
    fun StaysLongEnLargeDark() = composeRule.captureStaysGolden("stays_long_en_large_dark", true, 2.0f, "long")
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-rDE-w411dp-h891dp-420dpi", application = Application::class)
class StaysScreenshotDeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previous: Pair<TimeZone, Locale>

    @Before
    fun pin() {
        previous = pinStaysLocale(Locale.GERMANY)
    }

    @After
    fun restore() {
        restoreStaysLocale(previous)
    }

    @Test
    fun StaysDefaultDeDefaultLight() = composeRule.captureStaysGolden("stays_default_de_default_light", false, 1.0f, "default")

    @Test
    fun StaysDefaultDeDefaultDark() = composeRule.captureStaysGolden("stays_default_de_default_dark", true, 1.0f, "default")

    @Test
    fun StaysDefaultDeLargeLight() = composeRule.captureStaysGolden("stays_default_de_large_light", false, 2.0f, "default")

    @Test
    fun StaysDefaultDeLargeDark() = composeRule.captureStaysGolden("stays_default_de_large_dark", true, 2.0f, "default")

    @Test
    fun StaysAttentionDeDefaultLight() = composeRule.captureStaysGolden("stays_attention_de_default_light", false, 1.0f, "attention")

    @Test
    fun StaysAttentionDeDefaultDark() = composeRule.captureStaysGolden("stays_attention_de_default_dark", true, 1.0f, "attention")

    @Test
    fun StaysAttentionDeLargeLight() = composeRule.captureStaysGolden("stays_attention_de_large_light", false, 2.0f, "attention")

    @Test
    fun StaysAttentionDeLargeDark() = composeRule.captureStaysGolden("stays_attention_de_large_dark", true, 2.0f, "attention")

    @Test
    fun StaysAttentionEmptyDeDefaultLight() = composeRule.captureStaysGolden("stays_attention_empty_de_default_light", false, 1.0f, "attention_empty")

    @Test
    fun StaysAttentionEmptyDeDefaultDark() = composeRule.captureStaysGolden("stays_attention_empty_de_default_dark", true, 1.0f, "attention_empty")

    @Test
    fun StaysAttentionEmptyDeLargeLight() = composeRule.captureStaysGolden("stays_attention_empty_de_large_light", false, 2.0f, "attention_empty")

    @Test
    fun StaysAttentionEmptyDeLargeDark() = composeRule.captureStaysGolden("stays_attention_empty_de_large_dark", true, 2.0f, "attention_empty")

    @Test
    fun StaysEmptyDeDefaultLight() = composeRule.captureStaysGolden("stays_empty_de_default_light", false, 1.0f, "empty")

    @Test
    fun StaysEmptyDeDefaultDark() = composeRule.captureStaysGolden("stays_empty_de_default_dark", true, 1.0f, "empty")

    @Test
    fun StaysEmptyDeLargeLight() = composeRule.captureStaysGolden("stays_empty_de_large_light", false, 2.0f, "empty")

    @Test
    fun StaysEmptyDeLargeDark() = composeRule.captureStaysGolden("stays_empty_de_large_dark", true, 2.0f, "empty")

    @Test
    fun StaysLoadingDeDefaultLight() = composeRule.captureStaysGolden("stays_loading_de_default_light", false, 1.0f, "loading")

    @Test
    fun StaysLoadingDeDefaultDark() = composeRule.captureStaysGolden("stays_loading_de_default_dark", true, 1.0f, "loading")

    @Test
    fun StaysLoadingDeLargeLight() = composeRule.captureStaysGolden("stays_loading_de_large_light", false, 2.0f, "loading")

    @Test
    fun StaysLoadingDeLargeDark() = composeRule.captureStaysGolden("stays_loading_de_large_dark", true, 2.0f, "loading")

    @Test
    fun StaysLongDeDefaultLight() = composeRule.captureStaysGolden("stays_long_de_default_light", false, 1.0f, "long")

    @Test
    fun StaysLongDeDefaultDark() = composeRule.captureStaysGolden("stays_long_de_default_dark", true, 1.0f, "long")

    @Test
    fun StaysLongDeLargeLight() = composeRule.captureStaysGolden("stays_long_de_large_light", false, 2.0f, "long")

    @Test
    fun StaysLongDeLargeDark() = composeRule.captureStaysGolden("stays_long_de_large_dark", true, 2.0f, "long")
}
