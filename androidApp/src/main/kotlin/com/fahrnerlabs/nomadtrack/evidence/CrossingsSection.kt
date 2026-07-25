package com.fahrnerlabs.nomadtrack.evidence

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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.ui.graphics.vector.ImageVector
import com.fahrnerlabs.nomadtrack.ui.components.ConfirmDangerDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Close
import com.fahrnerlabs.nomadtrack.ui.components.AppDatePickerDialog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.dateLabel
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.comp_cancel
import com.fahrnerlabs.nomadtrack.ui.resources.comp_save
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_arrival_before_departure
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_arrived
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_arrived_in
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_arrived_in_next
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_attach_photo
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_border_events
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_border_events_caption
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_chip_document
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_chip_photo
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_crossing_dates_caption
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_crossing_dates_title
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_crossing_entry
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_crossing_exit
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_delete
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_delete_evidence_body
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_delete_evidence_title
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_departed
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_departed_from
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_departed_from_previous
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_destination_unknown
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_remove_evidence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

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
    onUpdateCrossingDates: (crossingId: Long, departureAt: Instant, arrivalAt: Instant) -> Unit,
) {
    if (entryCrossing == null) return
    var editing by remember { mutableStateOf<BorderCrossing?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(Res.string.staydetail_border_events),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(Res.string.staydetail_border_events_caption),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CrossingRow(
            label = stringResource(Res.string.staydetail_crossing_entry),
            crossing = entryCrossing,
            evidence = entryEvidence,
            onPickPhoto = onPickPhotoForEntry,
            onPickDoc = onPickDocForEntry,
            onOpenEvidence = onOpenEvidence,
            onRemoveEvidence = onRemoveEvidence,
            onEditDates = { editing = entryCrossing },
        )
        exitCrossing?.let {
            CrossingRow(
                label = stringResource(Res.string.staydetail_crossing_exit),
                crossing = it,
                evidence = exitEvidence,
                onPickPhoto = onPickPhotoForExit,
                onPickDoc = onPickDocForExit,
                onOpenEvidence = onOpenEvidence,
                onRemoveEvidence = onRemoveEvidence,
                onEditDates = { editing = it },
            )
        }
    }
    editing?.let { crossing ->
        EditCrossingDatesDialog(
            crossing = crossing,
            onDismiss = { editing = null },
            onConfirm = { depAt, arrAt ->
                onUpdateCrossingDates(crossing.id, depAt, arrAt)
                editing = null
            },
        )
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
    onEditDates: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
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
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = stringResource(Res.string.staydetail_attach_photo),
                    )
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
                    Text(
                        text = stringResource(Res.string.staydetail_destination_unknown),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            val dateLabel =
                crossing.dateLabel(TimeZone.currentSystemDefault(), transitSuffix = true)
            // AssistChip, not bare clickable text (review §6.4): 2 dp padding made
            // the edit affordance a sub-target, and nothing signalled tappability.
            AssistChip(
                onClick = onEditDates,
                label = { Text(dateLabel) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize),
                    )
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AttachChip(
                    text = stringResource(Res.string.staydetail_chip_photo),
                    icon = Icons.Outlined.PhotoCamera,
                    onClick = onPickPhoto,
                )
                AttachChip(
                    text = stringResource(Res.string.staydetail_chip_document),
                    icon = Icons.Outlined.Description,
                    onClick = onPickDoc,
                )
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
private fun AttachChip(text: String, icon: ImageVector, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(text) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
    )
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
        Icon(
            imageVector = Icons.Outlined.AttachFile,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = evidence.type.displayLabel(),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        // Full-size target + real icon (review §6.4: was an unlabeled "×" in a
        // 28 dp button), and deletion confirms first (§6.1.1).
        var confirmDelete by remember { mutableStateOf(false) }
        IconButton(onClick = { confirmDelete = true }) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(Res.string.staydetail_remove_evidence),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (confirmDelete) {
            ConfirmDangerDialog(
                title = stringResource(Res.string.staydetail_delete_evidence_title),
                body = stringResource(Res.string.staydetail_delete_evidence_body),
                confirmLabel = stringResource(Res.string.staydetail_delete),
                onConfirm = { confirmDelete = false; onRemove() },
                onDismiss = { confirmDelete = false },
            )
        }
    }
}

/**
 * Two-date editor for a [BorderCrossing]. The user picks the day they left
 * the previous country (departure) and the day they arrived in the new
 * country (arrival). Single-day crossings have both equal; long-haul or
 * date-line crossings get an arrival strictly later than the departure.
 * Validates `arrival >= departure` before letting the user confirm.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditCrossingDatesDialog(
    crossing: BorderCrossing,
    onDismiss: () -> Unit,
    onConfirm: (departureAt: Instant, arrivalAt: Instant) -> Unit,
) {
    val tz = TimeZone.currentSystemDefault()
    val initialDeparture = crossing.departureAt.toLocalDateTime(tz).date
    val initialArrival = crossing.arrivalAt.toLocalDateTime(tz).date
    var depDate by remember { mutableStateOf(initialDeparture) }
    var arrDate by remember { mutableStateOf(initialArrival) }
    var showDeparturePicker by remember { mutableStateOf(false) }
    var showArrivalPicker by remember { mutableStateOf(false) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.staydetail_crossing_dates_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(Res.string.staydetail_crossing_dates_caption),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DateFieldRow(
                    label = stringResource(Res.string.staydetail_departed),
                    sublabel = crossing.fromCountryCode?.let {
                        stringResource(
                            Res.string.staydetail_departed_from,
                            "${countryCodeToFlag(it)} ${CountryCatalog.nameFor(it)}",
                        )
                    } ?: stringResource(Res.string.staydetail_departed_from_previous),
                    date = depDate,
                    onClick = { showDeparturePicker = true },
                )
                DateFieldRow(
                    label = stringResource(Res.string.staydetail_arrived),
                    sublabel = crossing.toCountryCode?.let {
                        stringResource(
                            Res.string.staydetail_arrived_in,
                            "${countryCodeToFlag(it)} ${CountryCatalog.nameFor(it)}",
                        )
                    } ?: stringResource(Res.string.staydetail_arrived_in_next),
                    date = arrDate,
                    onClick = { showArrivalPicker = true },
                )
                if (arrDate < depDate) {
                    Text(
                        text = stringResource(Res.string.staydetail_arrival_before_departure),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = arrDate >= depDate,
                onClick = {
                    val depInstant = LocalDateTime(depDate, LocalTime(12, 0)).toInstant(tz)
                    val arrInstant = LocalDateTime(arrDate, LocalTime(12, 0)).toInstant(tz)
                    onConfirm(depInstant, arrInstant)
                },
            ) { Text(stringResource(Res.string.comp_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.comp_cancel)) }
        },
    )

    if (showDeparturePicker) {
        AppDatePickerDialog(
            initialDate = depDate,
            onDismiss = { showDeparturePicker = false },
            onPicked = { picked ->
                depDate = picked
                showDeparturePicker = false
            },
        )
    }
    if (showArrivalPicker) {
        AppDatePickerDialog(
            initialDate = arrDate,
            onDismiss = { showArrivalPicker = false },
            onPicked = { picked ->
                arrDate = picked
                showArrivalPicker = false
            },
        )
    }
}

@Composable
private fun DateFieldRow(
    label: String,
    sublabel: String,
    date: LocalDate,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.labelMedium)
            Text(
                text = sublabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = date.toString(),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

