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
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.comp_backup_restorable
import com.fahrnerlabs.nomadtrack.ui.resources.comp_backup_not_restorable
import com.fahrnerlabs.nomadtrack.ui.resources.comp_backup_format_exported
import com.fahrnerlabs.nomadtrack.ui.resources.comp_backup_covers
import com.fahrnerlabs.nomadtrack.ui.resources.comp_backup_counts
import com.fahrnerlabs.nomadtrack.ui.resources.comp_backup_visas_docs
import com.fahrnerlabs.nomadtrack.ui.resources.comp_backup_evidence_ok
import com.fahrnerlabs.nomadtrack.ui.resources.comp_backup_evidence_missing
import com.fahrnerlabs.nomadtrack.ui.resources.comp_backup_chain_none
import com.fahrnerlabs.nomadtrack.ui.resources.comp_backup_chain_empty
import com.fahrnerlabs.nomadtrack.ui.resources.comp_backup_chain_verified
import com.fahrnerlabs.nomadtrack.ui.resources.comp_backup_chain_broken
import com.fahrnerlabs.nomadtrack.ui.resources.comp_restore_title
import com.fahrnerlabs.nomadtrack.ui.resources.comp_restore_checking
import com.fahrnerlabs.nomadtrack.ui.resources.comp_restore_warning
import com.fahrnerlabs.nomadtrack.ui.resources.comp_restore_confirm
import com.fahrnerlabs.nomadtrack.ui.resources.comp_cancel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.backup.BackupInspection
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainVerification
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
        Text(
            text = if (inspection.restorable) {
                stringResource(Res.string.comp_backup_restorable)
            } else {
                inspection.error ?: stringResource(Res.string.comp_backup_not_restorable)
            },
            fontWeight = FontWeight.SemiBold,
            color = if (inspection.restorable) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.error
            },
        )
        Text(
            stringResource(
                Res.string.comp_backup_format_exported,
                inspection.formatVersion,
                formatFullDate(inspection.exportedAt.toEpochMilliseconds()),
            ),
        )
        val first = inspection.firstCrossingAt
        val last = inspection.lastCrossingAt
        if (first != null && last != null) {
            Text(
                stringResource(
                    Res.string.comp_backup_covers,
                    formatFullDate(first.toEpochMilliseconds()),
                    formatFullDate(last.toEpochMilliseconds()),
                ),
            )
        }
        Text(
            stringResource(
                Res.string.comp_backup_counts,
                inspection.crossings,
                inspection.staysDerived,
                inspection.pings,
            ),
        )
        Text(
            stringResource(
                Res.string.comp_backup_visas_docs,
                inspection.visas,
                inspection.personalDocuments,
            ),
        )
        Text(
            text = if (inspection.evidenceFilesMissing > 0) {
                stringResource(
                    Res.string.comp_backup_evidence_missing,
                    inspection.evidenceFilesPresent,
                    inspection.evidenceRows,
                    inspection.evidenceFilesMissing,
                )
            } else {
                stringResource(
                    Res.string.comp_backup_evidence_ok,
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
        Text(
            text = when (chain) {
                null -> stringResource(Res.string.comp_backup_chain_none)
                is ChainVerification.Empty -> stringResource(Res.string.comp_backup_chain_empty)
                is ChainVerification.Verified -> stringResource(
                    Res.string.comp_backup_chain_verified,
                    chain.sealedDays,
                    chain.throughDay.toString(),
                    chain.headHash.take(12),
                )
                // Reason enum names (GAP/LINK/DATA/ROW) are diagnostic data — not translated.
                is ChainVerification.Broken -> stringResource(
                    Res.string.comp_backup_chain_broken,
                    chain.atDay.toString(),
                    chain.reason.toString(),
                )
            },
            color = when (chain) {
                is ChainVerification.Verified -> MaterialTheme.colorScheme.secondary
                is ChainVerification.Broken -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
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
    error: String?,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(Res.string.comp_restore_title)) },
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
                        Text(stringResource(Res.string.comp_restore_checking))
                    }
                    error != null -> Text(error)
                    inspection != null -> {
                        Text(
                            text = stringResource(Res.string.comp_restore_warning),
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
                ) { Text(stringResource(Res.string.comp_restore_confirm)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(Res.string.comp_cancel)) }
        },
    )
}
