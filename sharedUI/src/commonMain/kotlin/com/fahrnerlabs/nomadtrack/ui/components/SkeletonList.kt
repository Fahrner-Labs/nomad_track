package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The three states a list screen crossfades between: a loading skeleton, an
 * empty state, or real content. Lets screens animate the skeleton→content swap
 * (content fades in on load) instead of snapping.
 */
enum class ListPhase { LOADING, EMPTY, CONTENT }

/**
 * Resolves the [ListPhase] from whether content exists yet and whether the
 * skeleton grace window has elapsed — the shared rule behind every list screen.
 */
fun listPhase(hasContent: Boolean, graceExpired: Boolean): ListPhase = when {
    hasContent -> ListPhase.CONTENT
    !graceExpired -> ListPhase.LOADING
    else -> ListPhase.EMPTY
}

/**
 * Renders a few placeholder rows mimicking a stay/visa list. Used during the brief
 * window between screen mount and the first StateFlow emission so the user sees
 * structure-loading instead of an empty-state flash.
 */
@Composable
fun SkeletonList(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    rowCount: Int = 5,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(rowCount) { SkeletonRow() }
    }
}

/**
 * A short run of placeholder rows for use *inside* an existing scroll container
 * (e.g. as a single LazyColumn item, below a summary card), where the
 * full-screen [SkeletonList] wouldn't fit.
 */
@Composable
fun SkeletonRows(
    count: Int = 3,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(count) { SkeletonRow() }
    }
}

@Composable
private fun SkeletonRow() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ShimmerBlock(modifier = Modifier.size(36.dp).clip(CircleShape))
        Column(modifier = Modifier.weight(1f)) {
            ShimmerBlock(modifier = Modifier.fillMaxWidth(0.6f).height(14.dp))
            Spacer(Modifier.height(8.dp))
            ShimmerBlock(modifier = Modifier.fillMaxWidth(0.4f).height(10.dp))
        }
        ShimmerBlock(modifier = Modifier.width(40.dp).height(14.dp))
    }
}

@Composable
private fun ShimmerBlock(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = SHIMMER_PERIOD_MS),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeleton-alpha",
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha)),
    )
}

@Suppress("UnusedReceiverParameter") // for fluent API symmetry
fun Dp.skeletonRow(): Dp = this

private const val SHIMMER_PERIOD_MS = 900
