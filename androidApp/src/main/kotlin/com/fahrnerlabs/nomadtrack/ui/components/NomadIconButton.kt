package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * A 48 dp icon-only action for headers. Every icon button carries a content description;
 * a decorative glyph is [NomadIcon], not this.
 */
@Composable
fun NomadIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    enabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        enabled = enabled,
    ) {
        NomadIcon(
            icon = icon,
            contentDescription = contentDescription,
            tint = tint,
            size = NomadIconSize.Header,
        )
    }
}
