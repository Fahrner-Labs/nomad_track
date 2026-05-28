package com.fahrnerlabs.nomadtrack.evidence

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Border-crossing rows on StayDetail: the entry crossing (always — every
 * stay has one) and the exit crossing (only when the stay is closed).
 * Each row shows date + from/to country flags, lists any attached
 * evidence files, and exposes "+" affordances for attaching new
 * evidence directly to the crossing. Crossing-attached evidence is
 * scored separately from stay-window evidence (it documents the
 * border event itself, not presence on a particular day inside the
 * stay).
 */
@Composable
fun CrossingsSection(
    entryCrossing: BorderCrossing?,
    exitCrossing: BorderCrossing?,
    entryEvidence: List<Evidence>,
    exitEvidence: List<Evidence>,
    onPickPhotoForEntry: () -> Unit,
    onPickDocForEntry: () -> Unit,
    onPickPhotoForExit: () -> Unit,
    onPickDocForExit: () -> Unit,
    onOpenEvidence: (Evidence) -> Unit,
    onRemoveEvidence: (Evidence) -> Unit,
) {
    if (entryCrossing == null) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Border events",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Attach the file that documents the crossing itself — boarding pass, " +
                "passport stamp photo, immigration record.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CrossingRow(
            label = "Entry",
            crossing = entryCrossing,
            evidence = entryEvidence,
            onPickPhoto = onPickPhotoForEntry,
            onPickDoc = onPickDocForEntry,
            onOpenEvidence = onOpenEvidence,
            onRemoveEvidence = onRemoveEvidence,
        )
        exitCrossing?.let {
            CrossingRow(
                label = "Exit",
                crossing = it,
                evidence = exitEvidence,
                onPickPhoto = onPickPhotoForExit,
                onPickDoc = onPickDocForExit,
                onOpenEvidence = onOpenEvidence,
                onRemoveEvidence = onRemoveEvidence,
            )
        }
    }
}

@Composable
private fun CrossingRow(
    label: String,
    crossing: BorderCrossing,
    evidence: List<Evidence>,
    onPickPhoto: () -> Unit,
    onPickDoc: () -> Unit,
    onOpenEvidence: (Evidence) -> Unit,
    onRemoveEvidence: (Evidence) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onPickPhoto) {
                    Icon(Icons.Filled.Add, contentDescription = "Attach photo")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val fromCountry = crossing.fromCountryCode
                val toCountry = crossing.toCountryCode
                if (fromCountry != null) {
                    Text(text = countryCodeToFlag(fromCountry), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(6.dp))
                }
                Text(text = "→", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(6.dp))
                if (toCountry != null) {
                    Text(text = countryCodeToFlag(toCountry), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = CountryCatalog.nameFor(toCountry),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text(text = "(destination unknown)", style = MaterialTheme.typography.bodyMedium)
                }
            }
            val tz = TimeZone.currentSystemDefault()
            val depDate = crossing.departureAt.toLocalDateTime(tz).date
            val arrDate = crossing.arrivalAt.toLocalDateTime(tz).date
            val dateLabel = if (depDate == arrDate) {
                depDate.toString()
            } else {
                "$depDate → $arrDate (transit)"
            }
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AttachChip(text = "📷 Photo", onClick = onPickPhoto)
                AttachChip(text = "📄 Document", onClick = onPickDoc)
            }
            if (evidence.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    evidence.forEach { e ->
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                        CrossingEvidenceRow(
                            evidence = e,
                            onOpen = { onOpenEvidence(e) },
                            onRemove = { onRemoveEvidence(e) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun CrossingEvidenceRow(
    evidence: Evidence,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "📎", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.width(8.dp))
        Text(
            text = evidence.type.displayLabel(),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
            Text(text = "×", style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Used by StayDetailScreen to open evidence files (PDF / image) via the
 *  existing platform intent. Routed through this file so the call site
 *  stays simple. */
fun openEvidenceFile(context: android.content.Context, file: java.io.File) = openEvidence(context, file)
