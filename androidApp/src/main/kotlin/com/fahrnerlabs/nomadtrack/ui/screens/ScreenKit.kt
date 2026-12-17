package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

private val KitSectionStyle = TextStyle(
    fontSize = 12.sp,
    lineHeight = 16.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.4.sp,
)

internal val KitTitleStyle = TextStyle(
    fontSize = 16.sp,
    lineHeight = 21.sp,
    fontWeight = FontWeight.Medium,
)

internal val KitBodyStyle = TextStyle(
    fontSize = 14.sp,
    lineHeight = 19.6.sp,
)

internal val KitSubStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 17.5.sp,
)

internal val KitFigureStyle = TextStyle(
    fontSize = 34.sp,
    lineHeight = 36.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = (-0.4).sp,
    fontFeatureSettings = "tnum",
)

internal val KitFigureUnitStyle = TextStyle(
    fontSize = 16.sp,
    lineHeight = 20.sp,
    fontWeight = FontWeight.Medium,
)

/** The kit card: 16 dp radius, card surface, 1 dp line border. */
@Composable
internal fun KitCard(
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.nomadColors.card,
    borderColor: Color = MaterialTheme.nomadColors.line,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    val shape = RoundedCornerShape(16.dp)
    val surfaceModifier = modifier.fillMaxWidth()
    if (onClick != null) {
        Surface(
            modifier = surfaceModifier.clickable(onClick = onClick),
            shape = shape,
            color = container,
            contentColor = colors.ink,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = surfaceModifier,
            shape = shape,
            color = container,
            contentColor = colors.ink,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/** The kit section header: 12 sp medium, uppercase, letter-spacing .4, muted. */
@Composable
internal fun KitSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        style = KitSectionStyle,
        color = MaterialTheme.nomadColors.muted,
        modifier = modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp),
    )
}

/** The kit empty state: 56 dp icon tile, title, one sentence, actions inside a card. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("LongParameterList")
internal fun KitEmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.nomadColors
    KitCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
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
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = KitTitleStyle,
                color = colors.ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                style = KitBodyStyle,
                color = colors.muted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                NomadButton(
                    text = primaryLabel,
                    onClick = onPrimary,
                    style = NomadButtonStyle.Primary,
                )
                if (secondaryLabel != null && onSecondary != null) {
                    NomadButton(
                        text = secondaryLabel,
                        onClick = onSecondary,
                        style = NomadButtonStyle.Quiet,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SkeletonBlock(
    modifier: Modifier = Modifier,
    width: Int = 0,
    height: Int,
    radius: Int = 4,
) {
    val colors = MaterialTheme.nomadColors
    val base = if (width > 0) modifier.width(width.dp) else modifier
    Box(
        modifier = base
            .height(height.dp)
            .clip(RoundedCornerShape(radius.dp))
            .background(colors.track),
    )
}

/** The FAH-706 loading pattern: a skeleton status card and a grouped card of three rows. */
@Composable
internal fun KitLoadingContent(
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val loadingLabel = stringResource(R.string.comp_loading)
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag(testTag)
            .semantics(mergeDescendants = true) { contentDescription = loadingLabel },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        KitCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
            SkeletonBlock(width = 150, height = 12)
            Spacer(Modifier.height(10.dp))
            SkeletonBlock(width = 190, height = 26)
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.track),
            )
        }
        KitCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
            repeat(3) { index ->
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.line),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SkeletonBlock(width = 36, height = 36, radius = 10)
                    Column(modifier = Modifier.weight(1f)) {
                        SkeletonBlock(width = 165, height = 12)
                        Spacer(Modifier.height(6.dp))
                        SkeletonBlock(width = 105, height = 10)
                    }
                }
            }
        }
    }
}
