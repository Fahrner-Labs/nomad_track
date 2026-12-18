package com.fahrnerlabs.nomadtrack.evidence

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.dateLabel
import com.fahrnerlabs.nomadtrack.ui.components.AppDatePickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.ConfirmDangerDialog
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadgeDefaults
import com.fahrnerlabs.nomadtrack.ui.components.IconTile
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonSize
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.NomadDialog
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIconButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.screens.KitSectionLabel
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

private val CrossingLabelStyle = TextStyle(
    fontSize = 16.sp,
    lineHeight = 21.sp,
    fontWeight = FontWeight.Medium,
)

private val CrossingSubStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 17.5.sp,
)

/**
 * Border crossings on Stay detail: the entry crossing and, when the stay is closed, the
 * exit crossing. Each card shows the date (tap to edit), from/to country and the evidence
 * attached to the crossing itself.
 */
@Composable
@Suppress("LongParameterList")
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
        KitSectionLabel(text = stringResource(R.string.staydetail_border_events))
        Text(
            text = stringResource(R.string.staydetail_border_events_caption),
            style = CrossingSubStyle,
            color = MaterialTheme.nomadColors.muted,
        )
        CrossingRow(
            label = stringResource(R.string.staydetail_crossing_entry),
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
                label = stringResource(R.string.staydetail_crossing_exit),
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
@Suppress("LongParameterList")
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
    val colors = MaterialTheme.nomadColors
    val tz = TimeZone.currentSystemDefault()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        contentColor = colors.ink,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.line),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CrossingCountry(
                    crossing = crossing,
                    label = label,
                    modifier = Modifier.weight(1f),
                )
                NomadIconButton(
                    icon = NomadIcons.Plus,
                    contentDescription = stringResource(R.string.staydetail_attach_photo),
                    onClick = onPickPhoto,
                    tint = colors.muted,
                )
            }
            val dateLabel = crossing.dateLabel(tz, transitSuffix = true)
            NomadButton(
                text = dateLabel,
                onClick = onEditDates,
                style = NomadButtonStyle.Secondary,
                size = NomadButtonSize.Compact,
                leadingIcon = {
                    NomadIcon(icon = NomadIcons.Pencil, contentDescription = null, size = 16.dp)
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NomadButton(
                    text = stringResource(R.string.staydetail_chip_photo),
                    onClick = onPickPhoto,
                    style = NomadButtonStyle.Secondary,
                    size = NomadButtonSize.Compact,
                    leadingIcon = {
                        NomadIcon(icon = NomadIcons.Camera, contentDescription = null, size = 16.dp)
                    },
                )
                NomadButton(
                    text = stringResource(R.string.staydetail_chip_document),
                    onClick = onPickDoc,
                    style = NomadButtonStyle.Secondary,
                    size = NomadButtonSize.Compact,
                    leadingIcon = {
                        NomadIcon(
                            icon = NomadIcons.FileText,
                            contentDescription = null,
                            size = 16.dp,
                        )
                    },
                )
            }
            if (evidence.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    evidence.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(color = colors.line)
                        }
                        CrossingEvidenceRow(
                            evidence = item,
                            onOpen = { onOpenEvidence(item) },
                            onRemove = { onRemoveEvidence(item) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CrossingCountry(
    crossing: BorderCrossing,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val from = crossing.fromCountryCode
    val to = crossing.toCountryCode
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (from != null) {
            CountryBadge(countryCode = from, size = CountryBadgeDefaults.rowSize)
        } else {
            IconTile(icon = NomadIcons.Globe)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = CrossingLabelStyle, color = colors.ink)
            Text(
                text = when {
                    from != null && to != null ->
                        "${CountryCatalog.nameFor(from)} → ${CountryCatalog.nameFor(to)}"
                    to != null -> stringResource(
                        R.string.staydetail_arrived_in,
                        CountryCatalog.nameFor(to),
                    )
                    else -> stringResource(R.string.staydetail_destination_unknown)
                },
                style = CrossingSubStyle,
                color = colors.muted,
            )
        }
    }
}

@Composable
private fun CrossingEvidenceRow(
    evidence: Evidence,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    var confirmDelete by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NomadIcon(
            icon = NomadIcons.Paperclip,
            contentDescription = null,
            tint = colors.muted,
            size = 16.dp,
        )
        Spacer(Modifier.padding(horizontal = 4.dp))
        Text(
            text = evidence.type.displayLabel(),
            style = CrossingSubStyle,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        NomadIconButton(
            icon = NomadIcons.X,
            contentDescription = stringResource(R.string.staydetail_remove_evidence),
            onClick = { confirmDelete = true },
            tint = colors.muted,
        )
    }
    if (confirmDelete) {
        ConfirmDangerDialog(
            title = stringResource(R.string.staydetail_delete_evidence_title),
            body = stringResource(R.string.staydetail_delete_evidence_body),
            confirmLabel = stringResource(R.string.staydetail_delete),
            onConfirm = {
                confirmDelete = false
                onRemove()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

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

    NomadDialog(
        title = stringResource(R.string.staydetail_crossing_dates_title),
        body = stringResource(R.string.staydetail_crossing_dates_caption),
        onDismissRequest = onDismiss,
        confirmLabel = stringResource(R.string.comp_save),
        confirmStyle = NomadButtonStyle.Primary,
        confirmEnabled = arrDate >= depDate,
        onConfirm = {
            val depInstant = LocalDateTime(depDate, LocalTime(12, 0)).toInstant(tz)
            val arrInstant = LocalDateTime(arrDate, LocalTime(12, 0)).toInstant(tz)
            onConfirm(depInstant, arrInstant)
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CrossingDateField(
                    label = stringResource(R.string.staydetail_departed),
                    sublabel = crossing.fromCountryCode?.let {
                        stringResource(
                            R.string.staydetail_departed_from,
                            CountryCatalog.nameFor(it),
                        )
                    } ?: stringResource(R.string.staydetail_departed_from_previous),
                    countryCode = crossing.fromCountryCode,
                    date = depDate,
                    onClick = { showDeparturePicker = true },
                )
                CrossingDateField(
                    label = stringResource(R.string.staydetail_arrived),
                    sublabel = crossing.toCountryCode?.let {
                        stringResource(
                            R.string.staydetail_arrived_in,
                            CountryCatalog.nameFor(it),
                        )
                    } ?: stringResource(R.string.staydetail_arrived_in_next),
                    countryCode = crossing.toCountryCode,
                    date = arrDate,
                    error = if (arrDate < depDate) {
                        stringResource(R.string.staydetail_arrival_before_departure)
                    } else {
                        null
                    },
                    onClick = { showArrivalPicker = true },
                )
            }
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
private fun CrossingDateField(
    label: String,
    sublabel: String,
    countryCode: String?,
    date: LocalDate,
    onClick: () -> Unit,
    error: String? = null,
) {
    val colors = MaterialTheme.nomadColors
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (countryCode != null) {
                CountryBadge(
                    countryCode = countryCode,
                    size = CountryBadgeDefaults.rowSize,
                )
            } else {
                IconTile(icon = NomadIcons.Globe)
            }
            Column {
                Text(
                    text = label,
                    style = CrossingLabelStyle,
                    color = colors.ink,
                )
                Text(
                    text = sublabel,
                    style = CrossingSubStyle,
                    color = colors.muted,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .background(
                    color = colors.card,
                    shape = shape,
                )
                .border(
                    width = if (error != null) 2.dp else 1.dp,
                    color = if (error != null) colors.danger else colors.muted,
                    shape = shape,
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = formatFullDate(date),
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                ),
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            NomadIcon(
                icon = NomadIcons.CalendarDays,
                contentDescription = null,
                tint = colors.muted,
                size = 20.dp,
            )
        }
        if (error != null) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                NomadIcon(
                    icon = NomadIcons.StatusDanger,
                    contentDescription = null,
                    tint = colors.danger,
                    size = 16.dp,
                )
                Text(
                    text = error,
                    style = CrossingSubStyle,
                    color = colors.danger,
                )
            }
        }
    }
}
