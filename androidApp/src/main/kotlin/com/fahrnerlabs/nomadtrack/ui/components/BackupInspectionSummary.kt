package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fahrnerlabs.nomadtrack.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.backup.BackupFailure
import com.fahrnerlabs.nomadtrack.domain.backup.BackupInspection
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainSegment
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainVerification
import com.fahrnerlabs.nomadtrack.ui.util.chainSegmentText
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate

/**
 * The dry-run inspection report, shared by the standalone backup checker and
 * the informed restore confirmation.
 */
@Composable
fun BackupInspectionSummary(inspection: BackupInspection, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val failure = inspection.failure
        if (inspection.restorable) {
            Text(
                text = stringResource(R.string.comp_backup_restorable),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.secondary,
            )
        } else if (failure != null) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = backupFailureMessage(failure),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                )
                BackupFailureDetails(failure)
            }
        } else {
            Text(
                text = stringResource(R.string.comp_backup_not_restorable),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Text(
            stringResource(
                R.string.comp_backup_format_exported,
                inspection.formatVersion,
                formatFullDate(inspection.exportedAt.toEpochMilliseconds()),
            ),
        )
        val first = inspection.firstCrossingAt
        val last = inspection.lastCrossingAt
        if (first != null && last != null) {
            Text(
                stringResource(
                    R.string.comp_backup_covers,
                    formatFullDate(first.toEpochMilliseconds()),
                    formatFullDate(last.toEpochMilliseconds()),
                ),
            )
        }
        Text(
            stringResource(
                R.string.comp_backup_counts,
                inspection.crossings,
                inspection.staysDerived,
                inspection.pings,
            ),
        )
        Text(
            stringResource(
                R.string.comp_backup_visas_docs,
                inspection.visas,
                inspection.personalDocuments,
            ),
        )
        Text(
            text = if (inspection.evidenceFilesMissing > 0) {
                stringResource(
                    R.string.comp_backup_evidence_missing,
                    inspection.evidenceFilesPresent,
                    inspection.evidenceRows,
                    inspection.evidenceFilesMissing,
                )
            } else {
                stringResource(
                    R.string.comp_backup_evidence_ok,
                    inspection.evidenceFilesPresent,
                    inspection.evidenceRows,
                )
            },
            color = if (inspection.evidenceFilesMissing > 0) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        val chain = inspection.chain
        when (chain) {
            null -> Text(
                text = stringResource(R.string.comp_backup_chain_none),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            is ChainVerification.Empty -> Text(
                text = stringResource(R.string.comp_backup_chain_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            is ChainVerification.Segments -> Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.comp_backup_chain_heading),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                for (segment in chain.segments) {
                    Text(
                        text = chainSegmentText(segment),
                        color = when (segment) {
                            is ChainSegment.Verified -> MaterialTheme.colorScheme.secondary
                            // Reason enum names (GAP/LINK/DATA/ROW) are diagnostic data — not translated.
                            is ChainSegment.Broken -> MaterialTheme.colorScheme.error
                        },
                    )
                }
            }
        }
    }
}

/**
 * Informed restore confirmation: the destructive warning plus the dry-run
 * report of the file that was just picked. The Restore action only exists
 * when the dry run proved the archive restorable; a degraded backup (missing
 * files, broken chain) is shown as-is and left to the user's judgement — it
 * may still be the best copy they have.
 */
@Composable
fun RestoreConfirmDialog(
    inspecting: Boolean,
    inspection: BackupInspection?,
    error: BackupFailure?,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.comp_restore_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    inspecting -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text(stringResource(R.string.comp_restore_checking))
                    }
                    error != null -> BackupFailureMessage(error)
                    inspection != null -> {
                        Text(
                            text = stringResource(R.string.comp_restore_warning),
                            fontWeight = FontWeight.SemiBold,
                        )
                        BackupInspectionSummary(inspection)
                    }
                }
            }
        },
        confirmButton = {
            if (inspection?.restorable == true) {
                TextButton(
                    onClick = onConfirm,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) { Text(stringResource(R.string.comp_restore_confirm)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.comp_cancel)) }
        },
    )
}
