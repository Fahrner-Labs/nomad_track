package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag

/**
 * Wiring for shared-element transitions across NavHost destinations.
 *
 * SharedTransitionLayout (declared in NomadTrackNavHost) provides
 * [LocalSharedTransitionScope]; each `composable<…>` destination provides
 * [LocalAnimatedContentScope] from its lambda receiver. Components that want to
 * participate as a shared element (e.g. StayRow's flag and StayDetail's header
 * flag) read both and, when non-null, wrap their bounds in `Modifier.sharedElement(...)`.
 *
 * Composables that render outside the NavHost (or that don't participate in a
 * transition) will see null on both locals and should fall back to a plain render.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalAnimatedContentScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Renders a country flag emoji that participates in a shared-element transition
 * when both the SharedTransitionScope and AnimatedContentScope locals are present.
 * Falls back to a plain Text otherwise (e.g. preview, no transition).
 *
 * Source and destination must use the same [transitionKey].
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedCountryFlag(
    countryCode: String,
    transitionKey: String,
    style: TextStyle = MaterialTheme.typography.headlineSmall,
    modifier: Modifier = Modifier,
) {
    val sharedScope = LocalSharedTransitionScope.current
    val animScope = LocalAnimatedContentScope.current
    val flag = countryCodeToFlag(countryCode)
    if (sharedScope != null && animScope != null) {
        with(sharedScope) {
            Text(
                text = flag,
                style = style,
                modifier = modifier.sharedElement(
                    sharedContentState = rememberSharedContentState(key = transitionKey),
                    animatedVisibilityScope = animScope,
                ),
            )
        }
    } else {
        Text(text = flag, style = style, modifier = modifier)
    }
}
