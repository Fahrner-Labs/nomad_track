package com.fahrnerlabs.nomadtrack.ui.util

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp

/**
 * Frosted-chrome underlap support (design brief batch 7): tab screens pad
 * only the TOP of the app-level content padding so their lists draw beneath
 * the translucent bottom bar, then add the bar's height back as list content
 * padding via [plusBottom] so the last row scrolls clear of it.
 */
@Composable
fun PaddingValues.plusBottom(extra: Dp): PaddingValues {
    val ld = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(ld),
        top = calculateTopPadding(),
        end = calculateEndPadding(ld),
        bottom = calculateBottomPadding() + extra,
    )
}
