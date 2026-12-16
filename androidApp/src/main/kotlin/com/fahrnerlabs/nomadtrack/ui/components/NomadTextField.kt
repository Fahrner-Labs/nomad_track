package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

private val TextFieldLabelStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 17.sp,
    fontWeight = FontWeight.Medium,
)

private val TextFieldValueStyle = TextStyle(
    fontSize = 15.sp,
    lineHeight = 21.sp,
)

/**
 * The kit text field (docs/design/components.md): label above, 52 dp outlined control with a
 * 12 dp radius, one border style, placeholder in muted text.
 */
@Composable
fun NomadTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.nomadColors
    val shape = RoundedCornerShape(12.dp)
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = TextFieldLabelStyle,
            color = colors.muted,
        )
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            textStyle = TextFieldValueStyle.copy(color = if (enabled) colors.ink else colors.muted),
            cursorBrush = SolidColor(colors.accent),
            minLines = minLines,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .background(if (enabled) colors.card else colors.track, shape)
                .border(1.dp, if (enabled) colors.muted else colors.track, shape),
            decorationBox = { innerTextField ->
                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = TextFieldValueStyle,
                            color = colors.muted,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}
