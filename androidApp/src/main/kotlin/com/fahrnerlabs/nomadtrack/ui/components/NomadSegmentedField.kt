package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

private const val STACK_OPTIONS_FONT_SCALE = 2f

private val SegmentedLabelStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 17.sp,
    fontWeight = FontWeight.Medium,
)

/**
 * The kit segmented field (docs/design/components.md, styleguide.html): label above a 52 dp
 * outlined 12 dp control; the selected option carries the check mark and badge fill. Options
 * stack at 2x font.
 */
@Composable
fun <T> NomadSegmentedField(
    label: String?,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    optionLabel: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val shape = RoundedCornerShape(12.dp)
    val stacked = LocalDensity.current.fontScale >= STACK_OPTIONS_FONT_SCALE
    Column(modifier = modifier.fillMaxWidth()) {
        if (label != null) {
            Text(
                text = label,
                style = SegmentedLabelStyle,
                color = colors.muted,
            )
            Spacer(Modifier.height(6.dp))
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = colors.card,
            border = BorderStroke(1.dp, colors.muted),
        ) {
            if (stacked) {
                Column(modifier = Modifier.fillMaxWidth().selectableGroup()) {
                    options.forEachIndexed { index, option ->
                        if (index > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(colors.muted),
                            )
                        }
                        SegmentOption(
                            label = optionLabel(option),
                            selected = option == selected,
                            onClick = { onSelect(option) },
                            modifier = Modifier.fillMaxWidth(),
                            minHeight = if (label == null) 48.dp else 52.dp,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .selectableGroup(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    options.forEachIndexed { index, option ->
                        if (index > 0) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(colors.muted),
                            )
                        }
                        SegmentOption(
                            label = optionLabel(option),
                            selected = option == selected,
                            onClick = { onSelect(option) },
                            modifier = Modifier.weight(1f),
                            minHeight = if (label == null) 48.dp else 52.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 52.dp,
) {
    val colors = MaterialTheme.nomadColors
    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .background(if (selected) colors.badge else colors.card)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (selected) {
                NomadIcon(
                    icon = NomadIcons.Check,
                    contentDescription = null,
                    tint = colors.ink,
                    size = 16.dp,
                )
            }
            Text(
                text = label,
                style = SegmentedLabelStyle.copy(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) colors.ink else colors.muted,
            )
        }
    }
}
