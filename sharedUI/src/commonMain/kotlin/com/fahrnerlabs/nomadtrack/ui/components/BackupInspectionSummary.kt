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
            text = if (inspection.restorable) "Restorable" else inspection.error ?: "Not restorable",
            fontWeight = FontWeight.SemiBold,
            color = if (inspection.restorable) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.error
            },
        )
        Text(
            "Format v${inspection.formatVersion} · exported " +
                formatFullDate(inspection.exportedAt.toEpochMilliseconds()),
        )
        val first = inspection.firstCrossingAt
        val last = inspection.lastCrossingAt
        if (first != null && last != null) {
            Text(
                "Covers ${formatFullDate(first.toEpochMilliseconds())} – " +
                    formatFullDate(last.toEpochMilliseconds()),
            )
        }
        Text(
            "${inspection.crossings} crossings · ${inspection.staysDerived} stays · " +
                "${inspection.pings} pings",
        )
        Text("${inspection.visas} visas · ${inspection.personalDocuments} documents")
        Text(
            text = "Evidence files: ${inspection.evidenceFilesPresent} of " +
                "${inspection.evidenceRows} present" +
                if (inspection.evidenceFilesMissing > 0) {
                    " — ${inspection.evidenceFilesMissing} missing"
                } else {
                    ""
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
                null -> "Integrity chain: none (pre-v6 backup)"
                is ChainVerification.Empty -> "Integrity chain: empty"
                is ChainVerification.Verified ->
                    "Integrity chain: VERIFIED · ${chain.sealedDays} days through " +
                        "${chain.throughDay} · head ${chain.headHash.take(12)}…"
                is ChainVerification.Broken ->
                    "Integrity chain: BROKEN at ${chain.atDay} (${chain.reason})"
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
        title = { Text("Restore from backup?") },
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
                        Text("Checking the backup…")
                    }
                    error != null -> Text(error)
                    inspection != null -> {
                        Text(
                            text = "This permanently replaces ALL data on this device with:",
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
                ) { Text("Restore") }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text("Cancel") }
        },
    )
}
