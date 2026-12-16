package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * The destructive-action confirmation dialog (review §4.16) — warning icon,
 * error-colored confirm, Cancel dismiss. Previously four hand-rolled
 * AlertDialogs, only two of which remembered the error-colored confirm.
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
        statusMark = NomadIcons.StatusWarn,
        statusTint = MaterialTheme.colorScheme.error,
    )
}
