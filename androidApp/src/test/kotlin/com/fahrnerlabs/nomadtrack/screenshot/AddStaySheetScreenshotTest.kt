package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.components.AddStaySheetContent
import com.fahrnerlabs.nomadtrack.ui.components.StayFormActions
import com.fahrnerlabs.nomadtrack.ui.components.StayFormState
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.github.takahirom.roborazzi.captureRoboImage
import java.util.Locale
import java.util.TimeZone
import kotlin.time.Instant
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private fun addStaySheetState() = StayFormState(
    busy = false,
    stateKey = "add-stay-golden",
    initialCountryCode = "PT",
    initialEntryAt = Instant.parse("2026-03-03T12:00:00Z"),
    initialExitAt = Instant.parse("2026-03-10T12:00:00Z"),
)

private val addStaySheetActions = StayFormActions(
    onCancel = {},
    onSubmit = { _, _, _, _ -> },
)

@Composable
private fun AddStaySheetFrame() {
    val colors = MaterialTheme.nomadColors
    Box(modifier = Modifier.fillMaxSize().background(colors.page)) {
        Surface(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = colors.card,
            contentColor = LocalContentColor.current,
        ) {
            AddStaySheetContent(state = addStaySheetState(), actions = addStaySheetActions)
        }
    }
}

private fun captureAddStaySheet(
    composeRule: androidx.compose.ui.test.junit4.ComposeContentTestRule,
    name: String,
    darkTheme: Boolean,
    fontScale: Float,
) {
    composeRule.setContent {
        val baseDensity = LocalDensity.current
        NomadTrackTheme(darkTheme = darkTheme) {
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
            ) {
                AddStaySheetFrame()
            }
        }
    }
    composeRule.waitForIdle()
    composeRule.onRoot().captureRoboImage("$name.png")
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "en-rUS-w411dp-h891dp-420dpi",
    application = Application::class,
)
class AddStaySheetScreenshotTest {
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
    fun addStayEnLight() = captureAddStaySheet(composeRule, "add_stay_en_light", darkTheme = false, fontScale = 1f)

    @Test
    fun addStayEnDark() = captureAddStaySheet(composeRule, "add_stay_en_dark", darkTheme = true, fontScale = 1f)

    @Test
    fun addStayEnLargeLight() =
        captureAddStaySheet(composeRule, "add_stay_en_large_light", darkTheme = false, fontScale = 2f)

    @Test
    fun addStayEnLargeDark() =
        captureAddStaySheet(composeRule, "add_stay_en_large_dark", darkTheme = true, fontScale = 2f)
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "de-rDE-w411dp-h891dp-420dpi",
    application = Application::class,
)
class AddStaySheetGermanScreenshotTest {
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
    fun addStayDeLight() = captureAddStaySheet(composeRule, "add_stay_de_light", darkTheme = false, fontScale = 1f)

    @Test
    fun addStayDeDark() = captureAddStaySheet(composeRule, "add_stay_de_dark", darkTheme = true, fontScale = 1f)

    @Test
    fun addStayDeLargeLight() =
        captureAddStaySheet(composeRule, "add_stay_de_large_light", darkTheme = false, fontScale = 2f)

    @Test
    fun addStayDeLargeDark() =
        captureAddStaySheet(composeRule, "add_stay_de_large_dark", darkTheme = true, fontScale = 2f)
}
