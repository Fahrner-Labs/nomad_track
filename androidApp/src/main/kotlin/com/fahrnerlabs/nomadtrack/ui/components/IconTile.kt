package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

/** The 36 dp leading tile: radius 10, track colour, a 20 dp muted icon, optional status tint. */
@Composable
fun IconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: IconTileTint = IconTileTint.Neutral,
) {
    val colors = MaterialTheme.nomadColors
    val (container: Color, content: Color) = when (tint) {
        IconTileTint.Neutral -> colors.track to colors.muted
        IconTileTint.Good -> colors.goodTint to colors.good
        IconTileTint.Warning -> colors.warningCalmTint to colors.warning
        IconTileTint.Danger -> colors.dangerCalmTint to colors.danger
    }
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        NomadIcon(
            icon = icon,
            size = NomadIconSize.Tile,
            tint = content,
        )
    }
}
