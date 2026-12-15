package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

/** Stroke icons copied from the FAH-690 mockup, not from the old app. */
object RestoreIcons {
    val Globe: ImageVector by lazy {
        strokeIcon(
            "RestoreGlobe",
            "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z M3 12h18 M12 3c3 3 3 15 0 18 M12 3c-3 3 -3 15 0 18",
        )
    }
    val Play: ImageVector by lazy {
        strokeIcon(
            "RestorePlay",
            "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z M10 8.5l5 3.5 -5 3.5z",
        )
    }
    val Restore: ImageVector by lazy {
        strokeIcon(
            "RestoreArrow",
            "M4 12a8 8 0 1 0 3 -6.2 M4 4v4h4 M12 8v4l3 2",
        )
    }
    val Chevron: ImageVector by lazy {
        strokeIcon("RestoreChevron", "M9 6l6 6 -6 6")
    }
    val Back: ImageVector by lazy {
        strokeIcon("RestoreBack", "M19 12H5 M11 6l-6 6 6 6")
    }
    val Check: ImageVector by lazy {
        strokeIcon(
            "RestoreCheck",
            "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z M8 12.5l3 3 5 -6",
        )
    }
    val File: ImageVector by lazy {
        strokeIcon("RestoreFile", "M6 3h8l4 4v14H6z M14 3v4h4 M10 12h4 M10 16h4")
    }
    val Info: ImageVector by lazy {
        strokeIcon(
            "RestoreInfo",
            "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z M12 11v5 M12 8h.01",
        )
    }
    val Warning: ImageVector by lazy {
        strokeIcon("RestoreWarning", "M12 4l9 16H3z M12 10v4 M12 17h.01")
    }
    val Danger: ImageVector by lazy {
        strokeIcon(
            "RestoreDanger",
            "M8.5 3h7L21 8.5v7L15.5 21h-7L3 15.5v-7z M12 8v5 M12 16h.01",
        )
    }

    private fun strokeIcon(name: String, pathData: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = addPathNodes(pathData),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
}

val RestoreHeadStyle = TextStyle(
    fontSize = 26.sp,
    lineHeight = 30.68.sp,
    fontWeight = FontWeight.SemiBold,
)

val RestoreTitleStyle = TextStyle(
    fontSize = 16.sp,
    lineHeight = 20.8.sp,
    fontWeight = FontWeight.Medium,
)

val RestoreBodyStyle = TextStyle(
    fontSize = 14.sp,
    lineHeight = 19.6.sp,
)

val RestoreLabelStyle = TextStyle(
    fontSize = 12.sp,
    lineHeight = 15.6.sp,
    color = Color.Unspecified,
)

val RestoreSectionStyle = TextStyle(
    fontSize = 12.sp,
    lineHeight = 15.6.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.4.sp,
)

@Composable
fun RestorePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fillWidth: Boolean = true,
) {
    val colors = MaterialTheme.nomadColors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accent,
            contentColor = colors.onAccent,
            disabledContainerColor = colors.track,
            disabledContentColor = colors.muted,
        ),
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            lineHeight = 19.2.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun RestoreOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fillWidth: Boolean = true,
    fontSize: Int = 16,
) {
    val colors = MaterialTheme.nomadColors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = if (fontSize <= 14) 48.dp else 52.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.muted),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = colors.accent,
            disabledContentColor = colors.muted,
        ),
    ) {
        Text(
            text = text,
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.2f).sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun RestoreHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backEnabled: Boolean = true,
) {
    val colors = MaterialTheme.nomadColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBack,
            enabled = backEnabled,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = RestoreIcons.Back,
                contentDescription = stringResource(R.string.restore_back),
                tint = if (backEnabled) colors.ink else colors.muted,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = title,
            style = TextStyle(fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
            color = colors.ink,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
fun RestoreCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card)
            .border(1.dp, colors.line, shape)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun RestoreDataRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueIsZero: Boolean = false,
) {
    val colors = MaterialTheme.nomadColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = RestoreBodyStyle.copy(lineHeight = 18.2.sp),
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = RestoreBodyStyle.copy(
                lineHeight = 18.2.sp,
                fontWeight = if (valueIsZero) FontWeight.Normal else FontWeight.SemiBold,
            ),
            color = if (valueIsZero) colors.muted else colors.ink,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
fun RestoreChainRow(
    icon: ImageVector,
    iconColor: Color,
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = text,
            style = RestoreBodyStyle.copy(
                lineHeight = 18.2.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = colors.ink,
        )
    }
}

@Composable
fun RestoreDivider() {
    HorizontalDivider(color = MaterialTheme.nomadColors.line)
}

enum class RestoreNoticeTone { INFO, WARNING, DANGER }

@Composable
fun RestoreNotice(
    icon: ImageVector,
    tone: RestoreNoticeTone,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val background: Color
    val border: Color
    val iconTint: Color
    when (tone) {
        RestoreNoticeTone.INFO -> {
            background = colors.card
            border = colors.line
            iconTint = colors.muted
        }
        RestoreNoticeTone.WARNING -> {
            background = colors.warningCalmTint
            border = colors.warning
            iconTint = colors.warning
        }
        RestoreNoticeTone.DANGER -> {
            background = colors.dangerCalmTint
            border = colors.danger
            iconTint = colors.danger
        }
    }
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = RestoreBodyStyle.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
            )
            Text(
                text = body,
                style = RestoreBodyStyle,
                color = colors.ink,
            )
        }
    }
}

enum class RestoreBadgeTone { NEUTRAL, GOOD, WARNING, DANGER, INFO }

@Composable
fun RestoreBadge(
    icon: ImageVector,
    tone: RestoreBadgeTone,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val background = when (tone) {
        RestoreBadgeTone.NEUTRAL -> colors.badge
        RestoreBadgeTone.GOOD -> colors.goodTint
        RestoreBadgeTone.WARNING -> colors.warningCalmTint
        RestoreBadgeTone.DANGER -> colors.dangerCalmTint
        RestoreBadgeTone.INFO -> colors.badge
    }
    val tint = when (tone) {
        RestoreBadgeTone.NEUTRAL -> colors.accent
        RestoreBadgeTone.GOOD -> colors.good
        RestoreBadgeTone.WARNING -> colors.warning
        RestoreBadgeTone.DANGER -> colors.danger
        RestoreBadgeTone.INFO -> colors.muted
    }
    Box(
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(34.dp),
        )
    }
}

@Composable
fun RestoreSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        style = RestoreSectionStyle,
        color = MaterialTheme.nomadColors.muted,
        modifier = modifier,
    )
}

@Composable
fun RestoreFileLine(
    fileName: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = RestoreIcons.File,
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = fileName,
            style = TextStyle(fontSize = 13.sp, lineHeight = 16.9.sp),
            color = colors.muted,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun RestoreProgressBar(
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val transition = rememberInfiniteTransition(label = "restore-progress")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400),
            repeatMode = RepeatMode.Restart,
        ),
        label = "restore-progress-phase",
    )
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(colors.track)
            .semantics {
                contentDescription = label
            },
    ) {
        val segmentWidth = maxWidth * 0.38f
        val travel = (maxWidth - segmentWidth).coerceAtLeast(0.dp)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(segmentWidth)
                .offset(x = travel * phase)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.accent),
        )
    }
}

@Composable
fun RestoreChoiceCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        contentColor = colors.ink,
        border = BorderStroke(1.dp, colors.muted),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.badge),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = TextStyle(fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
                    color = colors.ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = TextStyle(fontSize = 14.sp, lineHeight = 18.9.sp),
                    color = colors.muted,
                )
            }
            Icon(
                imageVector = RestoreIcons.Chevron,
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun RestoreTechnicalDetails(
    details: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val clipboard = LocalClipboardManager.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card)
            .border(1.dp, colors.line, shape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { expanded = !expanded }
                .padding(horizontal = 16.dp)
                .semantics {
                    role = Role.Button
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.restore_technical_details),
                style = RestoreBodyStyle.copy(fontWeight = FontWeight.Medium),
                color = colors.ink,
            )
            Icon(
                imageVector = RestoreIcons.Chevron,
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(if (expanded) 90f else 0f),
            )
        }
        if (expanded) {
            SelectionContainer {
                Text(
                    text = details,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 16.8.sp,
                    ),
                    color = colors.ink,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.page)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
            RestoreOutlinedButton(
                text = stringResource(R.string.restore_copy),
                onClick = { clipboard.setText(AnnotatedString(details)) },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                fillWidth = false,
                fontSize = 14,
            )
        }
    }
}

@Composable
fun RestoreHiddenLoading(
    text: String,
    modifier: Modifier = Modifier,
) {
    // Semantics-only loading label matching the mockup's visually hidden span.
    Box(
        modifier = modifier
            .size(1.dp)
            .semantics { contentDescription = text },
    )
}
