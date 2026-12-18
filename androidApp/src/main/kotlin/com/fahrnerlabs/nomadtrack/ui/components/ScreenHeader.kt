package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackColors
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

enum class ScreenHeaderNavigation { Back, Close }

@Immutable
data class ScreenHeaderAction(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
)

@Immutable
data class ScreenHeaderLabelledAction(
    val label: String,
    val onClick: () -> Unit,
    val icon: ImageVector? = null,
)

private const val LARGE_FONT_SCALE = 1.5f

private val TopLevelTitleStyle = TextStyle(
    fontSize = 26.sp,
    lineHeight = 31.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = (-0.2).sp,
    hyphens = Hyphens.Auto,
)

private val TopLevelSubtitleStyle = TextStyle(
    fontSize = 14.sp,
    lineHeight = 19.sp,
)

private val PushedTitleStyle = TextStyle(
    fontSize = 20.sp,
    lineHeight = 24.sp,
    fontWeight = FontWeight.Medium,
    hyphens = Hyphens.Auto,
)

private val PushedSubtitleStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 17.sp,
)

@Composable
private fun HeaderSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    val scrolledUnder = LocalScreenHeaderScrollState.current?.scrolledUnder == true
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.page)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("screen_header"),
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
        if (scrolledUnder) {
            HorizontalDivider(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .testTag("screen_header_divider"),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

/**
 * The one header of the app (docs/design/components.md): [TopLevel] (title, optional
 * subtitle and the account avatar on one row) or [Pushed] (back or close, title, optional
 * subtitle, up to two actions, with the second action moving into the overflow menu at
 * font scale 1.5 and above). Pinned with an opaque page background that includes the
 * status-bar inset; [ScreenScaffold] supplies the scroll state that shows the outline
 * divider once content scrolls under it.
 */
object ScreenHeader {
    @Composable
    fun TopLevel(
        title: String,
        onProfileClick: () -> Unit,
        onSettingsClick: () -> Unit,
        modifier: Modifier = Modifier,
        subtitle: String? = null,
        subtitleContent: (@Composable () -> Unit)? = null,
    ) {
        val colors = MaterialTheme.nomadColors
        HeaderSurface(modifier = modifier) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f).padding(top = 5.dp)) {
                    Text(
                        text = title,
                        style = TopLevelTitleStyle,
                        color = colors.ink,
                        softWrap = true,
                    )
                    HeaderSubtitle(
                        subtitle = subtitle,
                        subtitleContent = subtitleContent,
                        style = TopLevelSubtitleStyle,
                    )
                }
                AccountAvatarAction(
                    onProfileClick = onProfileClick,
                    onSettingsClick = onSettingsClick,
                )
            }
        }
    }

    @Composable
    @Suppress("LongParameterList")
    fun Pushed(
        title: String,
        onNavigationClick: () -> Unit,
        modifier: Modifier = Modifier,
        navigation: ScreenHeaderNavigation = ScreenHeaderNavigation.Back,
        navigationContentDescription: String? = null,
        subtitle: String? = null,
        subtitleContent: (@Composable () -> Unit)? = null,
        titleLeading: (@Composable () -> Unit)? = null,
        actions: List<ScreenHeaderAction> = emptyList(),
        overflowActions: List<ScreenHeaderAction> = emptyList(),
        labelledAction: ScreenHeaderLabelledAction? = null,
        navigationEnabled: Boolean = true,
    ) {
        val colors = MaterialTheme.nomadColors
        val largeFont = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
        val visibleActions = if (largeFont) actions.take(1) else actions.take(2)
        val menuActions = overflowActions +
            if (largeFont) actions.drop(1) else actions.drop(2)
        val navDescription = navigationContentDescription ?: stringResource(
            when (navigation) {
                ScreenHeaderNavigation.Back -> R.string.comp_back
                ScreenHeaderNavigation.Close -> R.string.comp_close
            },
        )
        val navIcon = when (navigation) {
            ScreenHeaderNavigation.Back -> NomadIcons.ChevronLeft
            ScreenHeaderNavigation.Close -> NomadIcons.X
        }
        val labelledBelow = labelledAction?.takeIf { largeFont }
        val labelledInline = labelledAction?.takeIf { !largeFont }
        HeaderSurface(modifier = modifier) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 4.dp,
                            end = 4.dp,
                            bottom = if (labelledBelow != null) 0.dp else 4.dp,
                        ),
                    verticalAlignment = Alignment.Top,
                ) {
                    NomadIconButton(
                        icon = navIcon,
                        contentDescription = navDescription,
                        onClick = onNavigationClick,
                        tint = colors.ink,
                        enabled = navigationEnabled,
                    )
                    HeaderTitleArea(
                        modifier = Modifier.weight(1f),
                        title = title,
                        subtitle = subtitle,
                        subtitleContent = subtitleContent,
                        titleLeading = titleLeading,
                        colors = colors,
                    )
                    visibleActions.forEach { action ->
                        NomadIconButton(
                            icon = action.icon,
                            contentDescription = action.contentDescription,
                            onClick = action.onClick,
                            tint = colors.ink,
                        )
                    }
                    if (menuActions.isNotEmpty()) {
                        HeaderOverflowMenu(actions = menuActions, tint = colors.ink)
                    }
                    if (labelledInline != null) {
                        LabelledAction(action = labelledInline)
                    }
                }
                if (labelledBelow != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        LabelledAction(action = labelledBelow)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderTitleArea(
    modifier: Modifier,
    title: String,
    subtitle: String?,
    subtitleContent: (@Composable () -> Unit)?,
    titleLeading: (@Composable () -> Unit)?,
    colors: NomadTrackColors,
) {
    if (titleLeading != null) {
        Row(
            modifier = modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            titleLeading()
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                PushedTitle(title = title, color = colors.ink)
                HeaderSubtitle(
                    subtitle = subtitle,
                    subtitleContent = subtitleContent,
                    style = PushedSubtitleStyle,
                )
            }
        }
    } else {
        Column(
            modifier = modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 6.dp),
        ) {
            PushedTitle(title = title, color = colors.ink)
            HeaderSubtitle(
                subtitle = subtitle,
                subtitleContent = subtitleContent,
                style = PushedSubtitleStyle,
            )
        }
    }
}

@Composable
private fun PushedTitle(title: String, color: Color) {
    Text(
        text = title,
        style = PushedTitleStyle,
        color = color,
        softWrap = true,
    )
}

@Composable
private fun HeaderSubtitle(
    subtitle: String?,
    subtitleContent: (@Composable () -> Unit)?,
    style: TextStyle,
) {
    if (subtitle != null) {
        Text(
            text = subtitle,
            style = style,
            color = MaterialTheme.nomadColors.muted,
            modifier = Modifier.padding(top = 2.dp),
            softWrap = true,
        )
    } else if (subtitleContent != null) {
        Box(modifier = Modifier.padding(top = 2.dp)) {
            subtitleContent()
        }
    }
}

@Composable
private fun HeaderOverflowMenu(actions: List<ScreenHeaderAction>, tint: Color) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        NomadIconButton(
            icon = NomadIcons.EllipsisVertical,
            contentDescription = stringResource(R.string.comp_more_actions),
            onClick = { expanded = true },
            tint = tint,
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            actions.forEach { action ->
                DropdownMenuItem(
                    text = { Text(action.contentDescription) },
                    leadingIcon = {
                        NomadIcon(
                            icon = action.icon,
                            contentDescription = null,
                            tint = MaterialTheme.nomadColors.ink,
                            size = NomadIconSize.Tile,
                        )
                    },
                    onClick = {
                        expanded = false
                        action.onClick()
                    },
                )
            }
        }
    }
}

@Composable
private fun LabelledAction(action: ScreenHeaderLabelledAction) {
    NomadButton(
        text = action.label,
        onClick = action.onClick,
        style = NomadButtonStyle.Quiet,
        leadingIcon = action.icon?.let { icon ->
            {
                NomadIcon(
                    icon = icon,
                    contentDescription = null,
                    size = 18.dp,
                )
            }
        },
    )
}
