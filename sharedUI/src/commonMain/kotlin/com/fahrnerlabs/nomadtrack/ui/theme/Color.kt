package com.fahrnerlabs.nomadtrack.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val Indigo50 = Color(0xFFEEF0FF)
private val Indigo200 = Color(0xFFAEB6FF)
private val Indigo500 = Color(0xFF5664E0)
private val Indigo700 = Color(0xFF3B47B5)
private val Teal400 = Color(0xFF26B6A8)
private val Teal700 = Color(0xFF12806F)
private val Neutral98 = Color(0xFFF7F7F9)
private val Slate900 = Color(0xFF1A1C24)
private val Slate800 = Color(0xFF252834)

val LightColors = lightColorScheme(
    primary = Indigo500,
    onPrimary = Color.White,
    primaryContainer = Indigo50,
    onPrimaryContainer = Indigo700,
    secondary = Teal400,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFF4EE),
    onSecondaryContainer = Teal700,
    background = Neutral98,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Color(0xFFE9E7E0),
    onSurfaceVariant = Color(0xFF45474C),
)

val DarkColors = darkColorScheme(
    primary = Indigo200,
    onPrimary = Color(0xFF14216E),
    primaryContainer = Indigo700,
    onPrimaryContainer = Indigo50,
    secondary = Teal400,
    onSecondary = Color(0xFF003733),
    secondaryContainer = Teal700,
    onSecondaryContainer = Color(0xFFCFF4EE),
    background = Slate900,
    onBackground = Color(0xFFE3E2EC),
    surface = Slate800,
    onSurface = Color(0xFFE3E2EC),
    surfaceVariant = Color(0xFF3D404B),
    onSurfaceVariant = Color(0xFFC4C6D0),
)
