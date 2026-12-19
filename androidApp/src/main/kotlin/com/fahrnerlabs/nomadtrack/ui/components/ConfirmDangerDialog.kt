package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * The destructive-action confirmation dialog (docs/design/components.md): the kit
 * [NomadDialog] with the danger mark, Quiet Cancel and filled Destructive confirm.
 */
@Composable
fun ConfirmDangerDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmEnabled: Boolean = true,
) {
    NomadDialog(
        title = title,
        body = body,
        onDismissRequest = onDismiss,
        confirmLabel = confirmLabel,
        confirmEnabled = confirmEnabled,
        onConfirm = onConfirm,
        statusMark = NomadIcons.StatusDanger,
        statusTint = MaterialTheme.colorScheme.error,
    )
}
