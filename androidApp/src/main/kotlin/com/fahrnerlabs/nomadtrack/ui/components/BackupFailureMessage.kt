package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.backup.BackupFailure

@Composable
fun backupFailureMessage(failure: BackupFailure): String = when (failure) {
    is BackupFailure.UnreadableFile -> stringResource(R.string.comp_backup_error_unreadable)
    is BackupFailure.EmptyFile -> stringResource(R.string.comp_backup_error_empty)
    is BackupFailure.NotAnArchive -> stringResource(R.string.comp_backup_error_not_archive)
    is BackupFailure.MissingManifest -> stringResource(R.string.comp_backup_error_missing_manifest)
    is BackupFailure.InvalidManifest -> stringResource(R.string.comp_backup_error_invalid_manifest)
    is BackupFailure.UnsupportedFormat -> stringResource(
        R.string.comp_backup_error_unsupported_format,
        failure.version,
        failure.supportedVersion,
    )
    is BackupFailure.RestoreFailed -> stringResource(R.string.comp_backup_error_restore_failed)
    is BackupFailure.Unknown -> stringResource(R.string.comp_backup_error_unknown)
}

@Composable
fun BackupFailureMessage(failure: BackupFailure, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(backupFailureMessage(failure))
        BackupFailureDetails(failure)
    }
}

@Composable
fun BackupFailureDetails(failure: BackupFailure, modifier: Modifier = Modifier) {
    val detail = failure.technicalDetail
    if (detail.isNullOrBlank()) return
    var expanded by rememberSaveable(failure) { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        TextButton(
            onClick = { expanded = !expanded },
            contentPadding = PaddingValues(0.dp),
        ) {
            Text(stringResource(R.string.comp_backup_technical_details))
        }
        if (expanded) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
