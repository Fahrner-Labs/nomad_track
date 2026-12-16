package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

private const val LARGE_FONT_SCALE = 1.3f
private const val LONG_LABEL_LENGTH = 18

private val DialogTitleStyle = TextStyle(
    fontSize = 20.sp,
    lineHeight = 25.sp,
    fontWeight = FontWeight.Medium,
)

private val DialogBodyStyle = TextStyle(
    fontSize = 14.sp,
    lineHeight = 19.6.sp,
)

/**
 * Confirm and destructive dialogs (docs/design/components.md): 28 dp radius, title,
 * body, optional status mark; buttons right-aligned, stacked with the confirm on top
 * at 1.3x font or for long labels. Content dialogs can pass a [content] slot and
 * omit [body]; the file is the only allowed place for a raw dialog in app sources.
 */
@Composable
@Suppress("LongParameterList")
fun NomadDialog(
    title: String,
    body: String? = null,
    onDismissRequest: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    statusMark: ImageVector? = null,
    statusTint: Color = MaterialTheme.nomadColors.danger,
    confirmStyle: NomadButtonStyle = NomadButtonStyle.Destructive,
    confirmEnabled: Boolean = true,
    dismissLabel: String? = stringResource(R.string.comp_cancel),
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = MaterialTheme.nomadColors
    val largeFont = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
    val stacked = largeFont ||
        confirmLabel.length > LONG_LABEL_LENGTH ||
        (dismissLabel != null && dismissLabel.length > LONG_LABEL_LENGTH)
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = true),
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("nomad_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = colors.card,
            contentColor = colors.ink,
            border = BorderStroke(1.dp, colors.line),
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                if (statusMark != null) {
                    NomadIcon(
                        icon = statusMark,
                        contentDescription = null,
                        tint = statusTint,
                        size = 26.dp,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    text = title,
                    style = DialogTitleStyle,
                    color = colors.ink,
                )
                if (body != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = body,
                        style = DialogBodyStyle,
                        color = colors.muted,
                    )
                }
                if (content != null) {
                    Spacer(Modifier.height(10.dp))
                    content()
                }
                Spacer(Modifier.height(20.dp))
                if (stacked) {
                    DialogButtonsStacked(
                        confirmLabel = confirmLabel,
                        confirmStyle = confirmStyle,
                        confirmEnabled = confirmEnabled,
                        onConfirm = onConfirm,
                        dismissLabel = dismissLabel,
                        onDismiss = onDismissRequest,
                    )
                } else {
                    DialogButtonsRow(
                        confirmLabel = confirmLabel,
                        confirmStyle = confirmStyle,
                        confirmEnabled = confirmEnabled,
                        onConfirm = onConfirm,
                        dismissLabel = dismissLabel,
                        onDismiss = onDismissRequest,
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogButtonsRow(
    confirmLabel: String,
    confirmStyle: NomadButtonStyle,
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    dismissLabel: String?,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dismissLabel != null) {
            NomadButton(
                text = dismissLabel,
                onClick = onDismiss,
                style = NomadButtonStyle.Quiet,
            )
        }
        NomadButton(
            text = confirmLabel,
            enabled = confirmEnabled,
            onClick = onConfirm,
            style = confirmStyle,
        )
    }
}

@Composable
private fun DialogButtonsStacked(
    confirmLabel: String,
    confirmStyle: NomadButtonStyle,
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    dismissLabel: String?,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        NomadButton(
            text = confirmLabel,
            enabled = confirmEnabled,
            onClick = onConfirm,
            style = confirmStyle,
            block = true,
        )
        if (dismissLabel != null) {
            NomadButton(
                text = dismissLabel,
                onClick = onDismiss,
                style = NomadButtonStyle.Quiet,
                block = true,
            )
        }
    }
}
