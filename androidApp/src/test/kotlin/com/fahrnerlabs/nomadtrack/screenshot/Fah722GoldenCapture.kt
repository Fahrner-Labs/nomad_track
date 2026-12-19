package com.fahrnerlabs.nomadtrack.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.util.Locale
import java.util.TimeZone

internal fun ComposeContentTestRule.captureFah722Golden(
    fileName: String,
    darkTheme: Boolean,
    fontScale: Float,
    beforeCapture: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    setContent {
        val baseDensity = LocalDensity.current
        NomadTrackTheme(darkTheme = darkTheme) {
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
            ) {
                content()
            }
        }
    }
    waitForIdle()
    beforeCapture()
    waitForIdle()
    onRoot().captureRoboImage("$fileName.png")
}

internal fun pinGoldenLocale(locale: Locale): Pair<TimeZone, Locale> {
    val previousZone = TimeZone.getDefault()
    val previousLocale = Locale.getDefault()
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    Locale.setDefault(locale)
    return previousZone to previousLocale
}

internal fun restoreGoldenLocale(previous: Pair<TimeZone, Locale>) {
    TimeZone.setDefault(previous.first)
    Locale.setDefault(previous.second)
}
