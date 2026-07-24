package com.fahrnerlabs.nomadtrack.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * "Quiet Ledger" palette (docs/design/2026-07-24-ui-modernization-brief.md §1).
 *
 * Semantic contract — every color use in the app follows this, no exceptions:
 *   primary   = interactive / identity (indigo)
 *   secondary = verified / healthy (teal)
 *   tertiary  = warning / attention (amber) — approaching limits, weak days,
 *               expiring documents. NEVER red.
 *   error     = critical / destructive ONLY — deletes, hard failures,
 *               exceeded limits.
 * Hierarchy comes from the surfaceContainer tonal ladder, not shadows and not
 * `.copy(alpha = …)` blends (those produce off-token colors with unverified
 * contrast — audit §6.6).
 */
val LightColors = lightColorScheme(
    primary = Color(0xFF4653C7),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0E2FF),
    onPrimaryContainer = Color(0xFF000F5C),
    inversePrimary = Color(0xFFA9B4FF),
    secondary = Color(0xFF00695B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF9FF2E2),
    onSecondaryContainer = Color(0xFF00201B),
    tertiary = Color(0xFF7C5800),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDF9F),
    onTertiaryContainer = Color(0xFF271900),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF9F9FC),
    onBackground = Color(0xFF1A1C22),
    surface = Color(0xFFF9F9FC),
    onSurface = Color(0xFF1A1C22),
    surfaceDim = Color(0xFFD9DAE2),
    surfaceBright = Color(0xFFF9F9FC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3F8),
    surfaceContainer = Color(0xFFEDEEF4),
    surfaceContainerHigh = Color(0xFFE7E8EF),
    surfaceContainerHighest = Color(0xFFE1E3EA),
    surfaceVariant = Color(0xFFE2E1EC),
    onSurfaceVariant = Color(0xFF454753),
    outline = Color(0xFF767986),
    outlineVariant = Color(0xFFC6C6D2),
    inverseSurface = Color(0xFF2C303A),
    inverseOnSurface = Color(0xFFF0F0F7),
    scrim = Color(0xFF000000),
)

val DarkColors = darkColorScheme(
    primary = Color(0xFFA9B4FF),
    onPrimary = Color(0xFF16227A),
    primaryContainer = Color(0xFF333FA6),
    onPrimaryContainer = Color(0xFFDFE1FF),
    inversePrimary = Color(0xFF4653C7),
    secondary = Color(0xFF5BD6C5),
    onSecondary = Color(0xFF00382F),
    secondaryContainer = Color(0xFF0E5A4E),
    onSecondaryContainer = Color(0xFFB8F2E6),
    tertiary = Color(0xFFF0C05A),
    onTertiary = Color(0xFF402D00),
    tertiaryContainer = Color(0xFF5D4200),
    onTertiaryContainer = Color(0xFFFFDF9F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0F1218),
    onBackground = Color(0xFFE3E5EC),
    surface = Color(0xFF0F1218),
    onSurface = Color(0xFFE3E5EC),
    surfaceDim = Color(0xFF0F1218),
    surfaceBright = Color(0xFF353A46),
    surfaceContainerLowest = Color(0xFF0A0D12),
    surfaceContainerLow = Color(0xFF171B23),
    surfaceContainer = Color(0xFF1B202A),
    surfaceContainerHigh = Color(0xFF252B37),
    surfaceContainerHighest = Color(0xFF303644),
    surfaceVariant = Color(0xFF3E4350),
    onSurfaceVariant = Color(0xFFA8AEBE),
    outline = Color(0xFF8E93A3),
    outlineVariant = Color(0xFF333947),
    inverseSurface = Color(0xFFE3E5EC),
    inverseOnSurface = Color(0xFF2C303A),
    scrim = Color(0xFF000000),
)
