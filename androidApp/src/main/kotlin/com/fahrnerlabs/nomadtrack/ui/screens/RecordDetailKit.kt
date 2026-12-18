package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.isLoud
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadgeDefaults
import com.fahrnerlabs.nomadtrack.ui.components.IconTile
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.NomadDialog
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

private val DetailLevelStyle = TextStyle(
    fontSize = 14.sp,
    lineHeight = 18.2.sp,
    fontWeight = FontWeight.SemiBold,
)

private val DetailValueStyle = TextStyle(
    fontSize = 15.sp,
    lineHeight = 20.3.sp,
    fontWeight = FontWeight.Medium,
)

@Composable
internal fun DetailStatusBlock(
    level: StatusLevel,
    line: String,
    supporting: String,
    modifier: Modifier = Modifier,
    ratio: Float? = null,
    testTag: String = "detail_status_block",
) {
    val colors = MaterialTheme.nomadColors
    val loud = level.isLoud
    val container = when (level) {
        StatusLevel.DANGER -> colors.dangerLoudFill
        StatusLevel.WARNING -> colors.warningLoudFill
        StatusLevel.GOOD, StatusLevel.NORMAL -> colors.card
    }
    val statusColor = when (level) {
        StatusLevel.DANGER -> colors.danger
        StatusLevel.WARNING -> colors.warning
        StatusLevel.GOOD -> colors.good
        StatusLevel.NORMAL -> colors.ink
    }
    KitCard(
        modifier = modifier.fillMaxWidth().testTag(testTag),
        container = container,
        borderColor = if (loud) Color.Transparent else colors.line,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            detailStatusIcon(level)?.let { icon ->
                NomadIcon(
                    icon = icon,
                    contentDescription = null,
                    tint = statusColor,
                    size = 20.dp,
                )
            }
            Text(
                text = line,
                style = DetailLevelStyle,
                color = statusColor,
            )
        }
        Spacer(Modifier.height(10.dp))
        TodayLimitBar(
            ratio = ratio ?: 0f,
            level = level,
            onLoud = loud,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = supporting,
            style = KitBodyStyle,
            color = if (loud) colors.supportingOnLoudFill else colors.muted,
        )
    }
}

@Composable
internal fun DetailFactCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    KitCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        content = content,
    )
}

internal sealed interface DetailFactLeading {
    data class Icon(val icon: ImageVector) : DetailFactLeading
    data class Country(val countryCode: String) : DetailFactLeading
}

@Composable
internal fun DetailFactRow(
    leading: DetailFactLeading,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.nomadColors
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (leading) {
            is DetailFactLeading.Icon -> IconTile(icon = leading.icon)
            is DetailFactLeading.Country -> CountryBadge(
                countryCode = leading.countryCode,
                size = CountryBadgeDefaults.rowSize,
                modifier = Modifier.testTag("detail_fact_flag"),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = KitSubStyle.copy(fontSize = 12.sp, lineHeight = 15.6.sp),
                color = colors.muted,
            )
            Text(
                text = value,
                style = DetailValueStyle,
                color = colors.ink,
            )
        }
        trailing?.invoke()
    }
}

@Composable
internal fun DetailFactDivider() {
    HorizontalDivider(color = MaterialTheme.nomadColors.line)
}

@Suppress("LongParameterList")
@Composable
internal fun DetailAttachmentSection(
    title: String,
    isEmpty: Boolean,
    emptyIcon: ImageVector,
    emptyTitle: String,
    emptyBody: String,
    addLabel: String,
    adding: Boolean,
    onAddAttachment: () -> Unit,
    modifier: Modifier = Modifier,
    rows: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KitSectionLabel(text = title, modifier = Modifier.padding(horizontal = 4.dp))
        if (isEmpty) {
            KitCard(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.track),
                        contentAlignment = Alignment.Center,
                    ) {
                        NomadIcon(
                            icon = emptyIcon,
                            contentDescription = null,
                            tint = colors.muted,
                            size = 26.dp,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = emptyTitle,
                            style = KitTitleStyle,
                            color = colors.ink,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = emptyBody,
                            style = KitBodyStyle,
                            color = colors.muted,
                        )
                    }
                }
            }
        } else {
            KitCard(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                content = rows,
            )
        }
        NomadButton(
            text = addLabel,
            onClick = onAddAttachment,
            style = NomadButtonStyle.Secondary,
            enabled = !adding,
            loading = adding,
            block = true,
            leadingIcon = {
                NomadIcon(
                    icon = NomadIcons.Paperclip,
                    contentDescription = null,
                    size = 18.dp,
                )
            },
            modifier = Modifier.testTag("detail_add_attachment"),
        )
    }
}

@Composable
internal fun DetailDeleteButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NomadButton(
        text = text,
        onClick = onClick,
        style = NomadButtonStyle.Quiet,
        danger = true,
        block = true,
        leadingIcon = {
            NomadIcon(
                icon = NomadIcons.Trash2,
                contentDescription = null,
                size = 18.dp,
            )
        },
        modifier = modifier.testTag("detail_delete_button"),
    )
}

@Composable
internal fun DetailNotFound(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.track),
            contentAlignment = Alignment.Center,
        ) {
            NomadIcon(
                icon = icon,
                contentDescription = null,
                tint = colors.muted,
                size = 26.dp,
            )
        }
        Text(
            text = title,
            style = KitTitleStyle,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Text(
            text = body,
            style = KitBodyStyle,
            color = colors.muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(2.dp))
        NomadButton(
            text = actionLabel,
            onClick = onAction,
            style = NomadButtonStyle.Secondary,
        )
    }
}

@Composable
internal fun DetailDeleteConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    NomadDialog(
        title = title,
        body = body,
        onDismissRequest = onDismiss,
        confirmLabel = confirmLabel,
        onConfirm = onConfirm,
        statusMark = NomadIcons.StatusDanger,
        statusTint = MaterialTheme.nomadColors.danger,
    )
}

private fun detailStatusIcon(level: StatusLevel): ImageVector? = when (level) {
    StatusLevel.WARNING -> NomadIcons.StatusWarn
    StatusLevel.DANGER -> NomadIcons.StatusDanger
    StatusLevel.GOOD -> NomadIcons.StatusGood
    StatusLevel.NORMAL -> null
}

@Composable
internal fun DetailLoadingContent(
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        KitLoadingContent(testTag = testTag, modifier = Modifier.fillMaxWidth())
    }
}
