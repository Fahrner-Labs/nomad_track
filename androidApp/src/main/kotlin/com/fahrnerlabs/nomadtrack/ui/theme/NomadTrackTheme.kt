package com.fahrnerlabs.nomadtrack.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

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
        content = content,
    )
}
