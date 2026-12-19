package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

/**
 * The kit switch row (docs/design/components.md): the row text names the setting, and the
 * switch is the 52 x 32 dp control with an outline when off and the accent fill when on.
 */
@Composable
@Suppress("LongParameterList")
fun NomadSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    switchContentDescription: String? = null,
    testTag: String? = null,
) {
    val colors = MaterialTheme.nomadColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (leadingIcon != null) {
            IconTile(icon = leadingIcon)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    lineHeight = 21.sp,
                ),
                color = if (enabled) colors.ink else colors.muted,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = colors.muted,
                )
            }
        }
        KitSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            description = switchContentDescription,
        )
    }
}

@Composable
private fun KitSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean,
    description: String?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 48.dp)
            .then(
                if (description != null) {
                    Modifier.semantics { contentDescription = description }
                } else {
                    Modifier
                },
            )
            .toggleable(
                value = checked,
                enabled = enabled,
                onValueChange = onCheckedChange,
                role = Role.Switch,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val trackColor = when {
            !enabled -> colors.track
            checked -> colors.accent
            else -> colors.track
        }
        val borderColor = when {
            !enabled -> colors.muted
            checked -> colors.accent
            else -> colors.muted
        }
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(trackColor)
                .border(
                    width = if (checked && enabled) 0.dp else 2.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(16.dp),
                ),
        ) {
            Box(
                modifier = Modifier
                    .offset(
                        x = if (checked) 26.dp else 6.dp,
                        y = if (checked) 4.dp else 6.dp,
                    )
                    .size(if (checked) 20.dp else 16.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            !enabled -> colors.muted
                            checked -> colors.onAccent
                            else -> colors.muted
                        },
                    ),
            )
        }
    }
}
