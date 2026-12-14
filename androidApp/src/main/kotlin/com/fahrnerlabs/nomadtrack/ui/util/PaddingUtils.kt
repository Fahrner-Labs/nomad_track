package com.fahrnerlabs.nomadtrack.ui.util

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp

/**
 * Adds extra list content padding on top of the insets a screen already
 * applies, keeping the last row clear of a floating action button.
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
