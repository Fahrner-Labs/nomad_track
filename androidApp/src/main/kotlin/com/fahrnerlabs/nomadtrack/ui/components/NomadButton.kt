package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackColors
import com.fahrnerlabs.nomadtrack.ui.theme.button
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

enum class NomadButtonStyle { Primary, Secondary, Quiet, Destructive }

enum class NomadButtonSize { Regular, Compact }

@Immutable
private data class NomadButtonPalette(
    val container: Color,
    val content: Color,
    val border: Color?,
)

@Immutable
private data class NomadButtonMetrics(
    val height: Dp,
    val horizontalPadding: Dp,
    val verticalPadding: Dp,
    val textStyle: TextStyle,
    val iconSize: Dp,
    val gap: Dp,
)

/**
 * The only button in the app (docs/design/components.md). A 12 dp rectangle in every style
 * and size; Regular is a 48 dp control, Compact is a 36 dp face inside a 48 dp touch target.
 * Loading keeps the label and swaps the leading icon for a spinner.
 */
@Composable
@Suppress("LongParameterList")
fun NomadButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: NomadButtonStyle = NomadButtonStyle.Primary,
    size: NomadButtonSize = NomadButtonSize.Regular,
    enabled: Boolean = true,
    loading: Boolean = false,
    block: Boolean = false,
    danger: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.nomadColors
    val shape = MaterialTheme.shapes.button
    val palette = buttonPalette(style, danger, enabled, loading, colors)
    val metrics = buttonMetrics(size)
    val loadingDescription = stringResource(R.string.comp_loading)
    val interactionSource = remember { MutableInteractionSource() }
    val outerModifier = modifier
        .then(if (block) Modifier.fillMaxWidth() else Modifier)
        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .semantics(mergeDescendants = true) {
            if (loading) stateDescription = loadingDescription
        }
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled && !loading,
            role = Role.Button,
            onClick = onClick,
        )
    Box(modifier = outerModifier, contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier
                .then(if (block) Modifier.fillMaxWidth() else Modifier)
                .testTag("nomad_button_face"),
            shape = shape,
            color = palette.container,
            contentColor = palette.content,
            border = palette.border?.let { BorderStroke(1.dp, it) },
        ) {
            Row(
                modifier = Modifier
                    .then(if (block) Modifier.fillMaxWidth() else Modifier)
                    .heightIn(min = metrics.height)
                    .padding(horizontal = metrics.horizontalPadding, vertical = metrics.verticalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(metrics.gap, Alignment.CenterHorizontally),
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(metrics.iconSize),
                        color = palette.content,
                        strokeWidth = 2.dp,
                    )
                } else if (leadingIcon != null) {
                    Box(modifier = Modifier.size(metrics.iconSize), contentAlignment = Alignment.Center) {
                        leadingIcon()
                    }
                }
                Text(
                    text = text,
                    color = palette.content,
                    style = metrics.textStyle,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun buttonPalette(
    style: NomadButtonStyle,
    danger: Boolean,
    enabled: Boolean,
    loading: Boolean,
    colors: NomadTrackColors,
): NomadButtonPalette {
    val disabled = !enabled && !loading
    if (disabled) {
        return if (style == NomadButtonStyle.Quiet) {
            NomadButtonPalette(Color.Transparent, colors.muted, null)
        } else {
            NomadButtonPalette(colors.track, colors.muted, null)
        }
    }
    return when (style) {
        NomadButtonStyle.Primary -> NomadButtonPalette(colors.accent, colors.onAccent, null)
        NomadButtonStyle.Secondary -> NomadButtonPalette(
            container = colors.card,
            content = if (danger) colors.danger else colors.ink,
            border = if (danger) colors.danger else colors.muted,
        )
        NomadButtonStyle.Quiet -> NomadButtonPalette(
            container = Color.Transparent,
            content = if (danger) colors.danger else colors.accent,
            border = null,
        )
        NomadButtonStyle.Destructive -> NomadButtonPalette(colors.danger, colors.onAccent, null)
    }
}

@Composable
private fun buttonMetrics(size: NomadButtonSize): NomadButtonMetrics = when (size) {
    NomadButtonSize.Regular -> NomadButtonMetrics(
        height = 48.dp,
        horizontalPadding = 16.dp,
        verticalPadding = 10.dp,
        textStyle = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 17.sp,
        ),
        iconSize = 18.dp,
        gap = 8.dp,
    )
    NomadButtonSize.Compact -> NomadButtonMetrics(
        height = 36.dp,
        horizontalPadding = 14.dp,
        verticalPadding = 6.dp,
        textStyle = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 16.sp,
        ),
        iconSize = 16.dp,
        gap = 6.dp,
    )
}
