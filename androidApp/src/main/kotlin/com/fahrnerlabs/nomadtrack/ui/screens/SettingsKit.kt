package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.NomadIconSize
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

private const val LARGE_FONT_SCALE = 1.5f

internal val SettingsRowValueStyle = TextStyle(
    fontSize = 15.sp,
    lineHeight = 20.sp,
    fontWeight = FontWeight.Medium,
)

@Composable
internal fun SettingsCardGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        KitSectionLabel(
            text = title,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        KitCard(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            content = content,
        )
    }
}

@Composable
internal fun SettingsRowDivider() {
    HorizontalDivider(color = MaterialTheme.nomadColors.line)
}

@Composable
internal fun SettingsChevron() {
    NomadIcon(
        icon = NomadIcons.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.nomadColors.muted,
        size = NomadIconSize.Tile,
    )
}

@Composable
@Suppress("LongParameterList")
internal fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    subtitle: String? = null,
    subtitleContent: (@Composable () -> Unit)? = null,
    value: String? = null,
    titleColor: Color? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    testTag: String? = null,
) {
    val colors = MaterialTheme.nomadColors
    val effectiveTitleColor = titleColor ?: if (enabled) colors.ink else colors.muted
    val largeFont = LocalDensity.current.fontScale >= LARGE_FONT_SCALE

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .then(
                if (onClick != null) {
                    Modifier.clickable(enabled = enabled, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .heightIn(min = 56.dp)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading?.invoke()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = KitTitleStyle,
                color = effectiveTitleColor,
            )
            if (subtitleContent != null) {
                Spacer(Modifier.height(2.dp))
                subtitleContent()
            } else if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = KitSubStyle,
                    color = colors.muted,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (value != null && largeFont) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = value,
                    style = SettingsRowValueStyle,
                    color = colors.muted,
                )
            }
        }
        if (value != null && !largeFont) {
            Text(
                text = value,
                style = SettingsRowValueStyle,
                color = colors.muted,
            )
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null) {
            SettingsChevron()
        }
    }
}

@Composable
internal fun SettingsNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = KitSubStyle,
        color = MaterialTheme.nomadColors.muted,
        modifier = modifier.padding(horizontal = 4.dp),
    )
}

@Composable
internal fun SettingsInfoNotice(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colors.muted, RoundedCornerShape(10.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        NomadIcon(
            icon = NomadIcons.Info,
            contentDescription = null,
            tint = colors.muted,
            size = NomadIconSize.Tile,
            modifier = Modifier.padding(top = 1.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = KitBodyStyle.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
            )
            Text(
                text = body,
                style = KitBodyStyle,
                color = colors.ink,
            )
        }
    }
}

@Composable
internal fun SettingsStatusLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    color: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        NomadIcon(
            icon = icon,
            contentDescription = null,
            tint = color,
            size = 18.dp,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = color,
        )
    }
}

@Composable
internal fun settingsMonthNames(): List<String> = listOf(
    stringResource(R.string.month_january),
    stringResource(R.string.month_february),
    stringResource(R.string.month_march),
    stringResource(R.string.month_april),
    stringResource(R.string.month_may),
    stringResource(R.string.month_june),
    stringResource(R.string.month_july),
    stringResource(R.string.month_august),
    stringResource(R.string.month_september),
    stringResource(R.string.month_october),
    stringResource(R.string.month_november),
    stringResource(R.string.month_december),
)

internal fun settingsMonthName(monthNames: List<String>, month: Int): String =
    monthNames.getOrNull(month - 1) ?: month.toString()
