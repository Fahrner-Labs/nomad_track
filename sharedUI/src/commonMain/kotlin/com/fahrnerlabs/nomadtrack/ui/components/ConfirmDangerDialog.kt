package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Text(text = "⚠️", style = MaterialTheme.typography.headlineSmall) },
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(
                enabled = confirmEnabled,
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
