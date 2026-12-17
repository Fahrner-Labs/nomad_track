package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

private val FieldLabelStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 17.sp,
    fontWeight = FontWeight.Medium,
)

private val FieldValueStyle = TextStyle(
    fontSize = 15.sp,
    lineHeight = 20.sp,
)

/**
 * A label-over-value tappable field (docs/design/components.md): 52 dp outlined control with a
 * 12 dp radius, the label above, and an inline error with the danger mark below.
 *
 * [leading] renders before the value (flag badge, icon). [trailingIcon] defaults to the kit
 * picker chevron; date fields pass [NomadIcons.CalendarDays].
 */
@Composable
@Suppress("LongParameterList")
fun PickerField(
    label: String,
    value: String?,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    trailingIcon: ImageVector? = null,
    error: String? = null,
) {
    val colors = MaterialTheme.nomadColors
    val shape = RoundedCornerShape(12.dp)
    val borderColor = when {
        error != null -> colors.danger
        enabled -> colors.muted
        else -> colors.track
    }
    val borderWidth = if (error != null) 2.dp else 1.dp
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = FieldLabelStyle,
            color = colors.muted,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .background(if (enabled) colors.card else colors.track, shape)
                .border(borderWidth, borderColor, shape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            leading?.invoke()
            Text(
                text = value ?: placeholder,
                style = FieldValueStyle,
                color = if (value == null || !enabled) colors.muted else colors.ink,
                modifier = Modifier.weight(1f),
            )
            if (trailingIcon != null) {
                NomadIcon(
                    icon = trailingIcon,
                    contentDescription = null,
                    tint = colors.muted,
                    size = 20.dp,
                )
            } else {
                NomadIcon(
                    icon = NomadIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.muted,
                    size = 20.dp,
                    modifier = Modifier.rotate(90f),
                )
            }
        }
        if (error != null) {
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                NomadIcon(
                    icon = NomadIcons.StatusDanger,
                    contentDescription = null,
                    tint = colors.danger,
                    size = 16.dp,
                )
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = colors.danger,
                )
            }
        }
    }
}
