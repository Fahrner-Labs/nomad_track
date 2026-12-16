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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

/**
 * The kit switch row (docs/design/components.md): the row text names the setting, and the
 * switch is the 52 x 32 dp control with an outline when off and the accent fill when on.
 */
@Composable
fun NomadSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val colors = MaterialTheme.nomadColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    lineHeight = 21.sp,
                ),
                color = colors.ink,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = colors.muted,
                )
            }
        }
        KitSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun KitSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 48.dp)
            .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Switch),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (checked) colors.accent else colors.track)
                .border(
                    width = if (checked) 0.dp else 2.dp,
                    color = if (checked) colors.accent else colors.muted,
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
                    .background(if (checked) colors.onAccent else colors.muted),
            )
        }
    }
}
