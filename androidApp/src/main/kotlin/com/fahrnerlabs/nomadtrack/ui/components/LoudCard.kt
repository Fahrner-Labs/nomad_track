package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

private val LoudLabelStyle = TextStyle(
    fontSize = 14.sp,
    lineHeight = 18.2.sp,
    fontWeight = FontWeight.SemiBold,
)

/**
 * The one loud element of a screen (docs/design/components.md): radius 20, 18 / 18 / 16
 * padding, 22 dp level mark with a 14 sp semibold label, and the loud fill for the level.
 * The caller supplies the figure, supporting line, bar or chart below the label.
 */
@Composable
fun LoudCard(
    label: String,
    level: StatusLevel,
    icon: ImageVector?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    val container = when (level) {
        StatusLevel.DANGER -> colors.dangerLoudFill
        else -> colors.warningLoudFill
    }
    val statusColor = if (level == StatusLevel.DANGER) colors.danger else colors.warning
    val shape = RoundedCornerShape(20.dp)
    val colorsForCard = CardDefaults.cardColors(containerColor = container, contentColor = colors.ink)
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (icon != null) {
                    NomadIcon(
                        icon = icon,
                        contentDescription = null,
                        tint = statusColor,
                        size = 22.dp,
                    )
                }
                Text(
                    text = label,
                    style = LoudLabelStyle,
                    color = statusColor,
                )
            }
            content()
        }
    }
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            colors = colorsForCard,
            border = BorderStroke(0.dp, Color.Transparent),
        ) { body() }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            colors = colorsForCard,
            border = BorderStroke(0.dp, Color.Transparent),
        ) { body() }
    }
}
