package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fahrnerlabs.nomadtrack.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon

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
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            NomadButton(
                text = confirmLabel,
                enabled = confirmEnabled,
                onClick = onConfirm,
                style = NomadButtonStyle.Destructive,
            )
        },
        dismissButton = {
            NomadButton(
                text = stringResource(R.string.comp_cancel),
                onClick = onDismiss,
                style = NomadButtonStyle.Quiet,
            )
        },
    )
}
