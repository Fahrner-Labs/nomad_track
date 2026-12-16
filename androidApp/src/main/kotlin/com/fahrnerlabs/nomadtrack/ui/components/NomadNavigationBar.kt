package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.ui.model.NavigationBadgeLevel
import com.fahrnerlabs.nomadtrack.ui.model.NavigationBadgeUi
import com.fahrnerlabs.nomadtrack.ui.model.NomadNavigationDestination
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

/**
 * The app's three-destination bottom bar (docs/design/components.md): solid, no indicator pill,
 * outline icons. The selected destination uses ink colour and a heavier label, never the accent;
 * an optional status badge uses the warning or danger level colour.
 */
@Composable
fun NomadNavigationBar(
    destinations: List<NomadNavigationDestination>,
    selectedIndex: Int?,
    onDestinationClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    require(destinations.size == 3) { "NomadNavigationBar shows three destinations" }
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.bottomBar),
    ) {
        HorizontalDivider(color = colors.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .selectableGroup(),
        ) {
            destinations.forEachIndexed { index, destination ->
                NavigationDestinationItem(
                    destination = destination,
                    selected = selectedIndex == index,
                    onClick = { onDestinationClick(index) },
                    modifier = Modifier.weight(1f),
                    index = index,
                )
            }
        }
    }
}

@Composable
private fun NavigationDestinationItem(
    destination: NomadNavigationDestination,
    selected: Boolean,
    onClick: () -> Unit,
    index: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val contentColor = if (selected) colors.ink else colors.muted
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .heightIn(min = 64.dp)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            )
            .testTag("nav_item_$index")
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(modifier = Modifier.size(24.dp)) {
            NomadIcon(
                icon = destination.icon,
                contentDescription = null,
                tint = contentColor,
                size = 24.dp,
            )
            destination.badge?.takeIf { it.count > 0 }?.let { badge ->
                NavigationBadge(
                    badge = badge,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 14.dp, y = (-6).dp)
                        .testTag("nav_badge_$index"),
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = destination.label,
            color = contentColor,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun NavigationBadge(
    badge: NavigationBadgeUi,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val container = when (badge.level) {
        NavigationBadgeLevel.Warning -> colors.warning
        NavigationBadgeLevel.Danger -> colors.danger
    }
    Box(
        modifier = modifier
            .widthIn(min = 18.dp)
            .heightIn(min = 18.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(container)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = badge.count.toString(),
            color = colors.onAccent,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
    }
}
