package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll

internal val LocalScreenHeaderScrollState = staticCompositionLocalOf<ScreenHeaderScrollState?> { null }

@Stable
internal class ScreenHeaderScrollState {
    var scrolledUnder by mutableStateOf(false)
        private set

    private var offset = 0f

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            offset = (offset + consumed.y).coerceAtMost(0f)
            val under = offset < -1f
            if (under != scrolledUnder) scrolledUnder = under
            return Offset.Zero
        }
    }
}

/**
 * Screen scaffold that pairs a [ScreenHeader] with its scrolling content: the header stays
 * pinned and opaque, and receives the scrolled-under state needed for its divider.
 */
@Composable
fun ScreenScaffold(
    modifier: Modifier = Modifier,
    contentWindowInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost: @Composable () -> Unit = {},
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val scrollState = remember { ScreenHeaderScrollState() }
    CompositionLocalProvider(LocalScreenHeaderScrollState provides scrollState) {
        Scaffold(
            modifier = modifier.nestedScroll(scrollState.nestedScrollConnection),
            contentWindowInsets = contentWindowInsets,
            snackbarHost = snackbarHost,
            topBar = topBar,
            bottomBar = bottomBar,
            content = content,
        )
    }
}
