package com.fahrnerlabs.nomadtrack.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds

/**
 * Shape scale (design brief §1): nothing rounder than 8 dp exists in the app.
 * extraSmall = chips · small = inner cards · medium = stat cards, banners ·
 * large = hero cards · extraLarge = sheets (M3 default).
 */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * The button shape (owner decision 2026-12-15): a 12 dp rectangle, one shape family with
 * fields, the segmented control and cards. Material 3 buttons hardcode a full pill, so the
 * shape lives on the theme and [NomadButton] reads it here; a source guard in NomadButtonTest
 * keeps raw M3 button calls from returning.
 */
val Shapes.button: Shape
    get() = RoundedCornerShape(12.dp)

/**
 * Approved NomadTrack palette (DESIGN.md, "Status levels, colours and
 * thresholds" and "Palette proposal"), fixed with no dynamic colour.
 *
 * Semantic contract — every colour use in the app follows this:
 *   accent   = actions only
 *   warning  = approaching limits, weak days, expiring documents
 *   danger   = critical, destructive, overstay, expired documents
 *   good     = verified and healthy states
 *   neutrals = page, card, ink, muted text, lines and tracks
 *
 * Loud fills pair with the status text and `supportingOnLoudFill` for the
 * sentence beneath the figure; calm tints pair with the status text.
 */
@Immutable
data class NomadTrackColors(
    val page: Color,
    val card: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val line: Color,
    val track: Color,
    val badge: Color,
    val bottomBar: Color,
    val warning: Color,
    val warningCalmTint: Color,
    val warningLoudFill: Color,
    val danger: Color,
    val dangerCalmTint: Color,
    val dangerLoudFill: Color,
    val good: Color,
    val goodTint: Color,
    val supportingOnLoudFill: Color,
)

val LocalNomadColors = staticCompositionLocalOf { LightNomadColors }

/** User warning leads, provided at the app root; defaults match StatusLevels. */
val LocalStatusThresholds = staticCompositionLocalOf { StatusThresholds.Default }

val MaterialTheme.nomadColors: NomadTrackColors
    @Composable
    @ReadOnlyComposable
    get() = LocalNomadColors.current

/**
 * Dynamic color (Material You) is deliberately NOT offered (audit §6.6.1
 * closed as rejected): wallpaper-derived recoloring would undermine the
 * document-like consistency this app's evidence register depends on.
 */
@Composable
fun NomadTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
    ) {
        CompositionLocalProvider(
            LocalNomadColors provides if (darkTheme) DarkNomadColors else LightNomadColors,
            content = content,
        )
    }
}
