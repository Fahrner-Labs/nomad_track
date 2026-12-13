package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Visual options for [IconLeadRow]. [iconTint] defaults to the theme's
 * on-surface-variant colour when null.
 */
data class IconLeadRowStyle(
    val iconTint: Color? = null,
    val iconSize: Dp = 24.dp,
    val subtitleFontFamily: FontFamily? = null,
    val enabled: Boolean = true,
)
