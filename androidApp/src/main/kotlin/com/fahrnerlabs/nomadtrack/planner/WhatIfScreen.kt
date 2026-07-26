package com.fahrnerlabs.nomadtrack.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.localizedShortMonthName
import com.fahrnerlabs.nomadtrack.ui.components.AppDatePickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet
import com.fahrnerlabs.nomadtrack.ui.components.PickerField
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.ui.util.pickerMillisToLocalDate
import com.fahrnerlabs.nomadtrack.ui.util.toPickerUtcMillis
import com.fahrnerlabs.nomadtrack.viewmodel.ConflictChange
import com.fahrnerlabs.nomadtrack.viewmodel.ConflictKind
import com.fahrnerlabs.nomadtrack.viewmodel.ConflictPreview
import com.fahrnerlabs.nomadtrack.viewmodel.TimelineItem
import com.fahrnerlabs.nomadtrack.viewmodel.WhatIfViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.WorkingTrip
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.comp_cancel
import com.fahrnerlabs.nomadtrack.ui.resources.planner_add
import com.fahrnerlabs.nomadtrack.ui.resources.planner_back
import com.fahrnerlabs.nomadtrack.ui.resources.planner_country
import com.fahrnerlabs.nomadtrack.ui.resources.planner_country_sheet_title
import com.fahrnerlabs.nomadtrack.ui.resources.planner_delete_confirm
import com.fahrnerlabs.nomadtrack.ui.resources.planner_editor_title_add
import com.fahrnerlabs.nomadtrack.ui.resources.planner_editor_title_edit
import com.fahrnerlabs.nomadtrack.ui.resources.planner_end
import com.fahrnerlabs.nomadtrack.ui.resources.planner_invalid_country
import com.fahrnerlabs.nomadtrack.ui.resources.planner_invalid_dates
import com.fahrnerlabs.nomadtrack.ui.resources.planner_invalid_range
import com.fahrnerlabs.nomadtrack.ui.resources.planner_pick_country
import com.fahrnerlabs.nomadtrack.ui.resources.planner_pick_date
import com.fahrnerlabs.nomadtrack.ui.resources.planner_save
import com.fahrnerlabs.nomadtrack.ui.resources.planner_start
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_caption
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_clash_removed
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_clash_shrunk
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_clash_split
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_commit
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_conflict_after
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_conflict_body
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_conflict_now
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_empty
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_gap
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_remove
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_remove_ev_body
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_remove_ev_title
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_title
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_taken_header
import org.koin.compose.viewmodel.koinViewModel

private sealed interface EditorTarget {
    data class Add(val start: LocalDate?, val end: LocalDate?) : EditorTarget
    data class Edit(val trip: WorkingTrip) : EditorTarget
}

// Categorical series palette — deliberately distinct from the Quiet Ledger
// semantic colours (this is a transient data-viz surface). Mid-tones legible on
// both light and dark surfaces.
private val SERIES_COLORS = listOf(
    Color(0xFF5C6BC0), // indigo
    Color(0xFF26A69A), // teal
    Color(0xFFEF6C00), // orange
    Color(0xFFAB47BC), // purple
    Color(0xFF66BB6A), // green
    Color(0xFFEC407A), // pink
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatIfScreen(
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: WhatIfViewModel = koinViewModel()
    val state by viewModel.state.collectAsState()
    val committed by viewModel.committed.collectAsState()

    var editorTarget by remember { mutableStateOf<EditorTarget?>(null) }
    var pendingRemoval by remember { mutableStateOf<WorkingTrip?>(null) }

    LaunchedEffect(committed) { if (committed) onBack() }

    Scaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.planner_whatif_title)) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.planner_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(
                text = stringResource(Res.string.planner_whatif_caption),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))

            state.simulation?.let { simulation ->
                ProjectionCard(simulation)
                Spacer(Modifier.height(20.dp))
            }

            if (!state.hasTrips) {
                Text(
                    text = stringResource(Res.string.planner_whatif_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                state.timeline.forEach { item ->
                    when (item) {
                        is TimelineItem.Trip -> {
                            TripRow(
                                trip = item.trip,
                                onEdit = { editorTarget = EditorTarget.Edit(item.trip) },
                                onRemove = {
                                    if (item.trip.hasEvidence) pendingRemoval = item.trip
                                    else viewModel.removeTrip(item.trip.key)
                                },
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        is TimelineItem.Gap -> {
                            GapDivider(
                                days = item.days,
                                onClick = { editorTarget = EditorTarget.Add(item.start, item.end) },
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = { editorTarget = EditorTarget.Add(null, null) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                Text(stringResource(Res.string.planner_add))
            }

            if (state.dirty) {
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = viewModel::commit,
                    modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 56.dp),
                ) {
                    Text(stringResource(Res.string.planner_whatif_commit), style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    editorTarget?.let { target ->
        val editingKey = (target as? EditorTarget.Edit)?.trip?.key
        val otherTrips = state.timeline
            .filterIsInstance<TimelineItem.Trip>()
            .map { it.trip }
            .filter { it.key != editingKey }
        TripEditorSheet(
            target = target,
            otherTrips = otherTrips,
            previewProvider = { country, start, end -> viewModel.previewChange(editingKey, country, start, end) },
            onDismiss = { editorTarget = null },
            onSave = { country, start, end ->
                when (target) {
                    is EditorTarget.Add -> viewModel.addTrip(country, start, end)
                    is EditorTarget.Edit -> viewModel.editTrip(target.trip.key, country, start, end)
                }
                editorTarget = null
            },
        )
    }

    pendingRemoval?.let { trip ->
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text(stringResource(Res.string.planner_whatif_remove_ev_title)) },
            text = { Text(stringResource(Res.string.planner_whatif_remove_ev_body)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.removeTrip(trip.key)
                    pendingRemoval = null
                }) { Text(stringResource(Res.string.planner_delete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoval = null }) {
                    Text(stringResource(Res.string.comp_cancel))
                }
            },
        )
    }
}

@Composable
private fun TripRow(trip: WorkingTrip, onEdit: () -> Unit, onRemove: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onEdit),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(countryCodeToFlag(trip.countryCode), style = MaterialTheme.typography.titleLarge)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = CountryCatalog.nameFor(trip.countryCode),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "${shortDate(trip.startDate)} – ${shortDate(trip.endDate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.planner_whatif_remove))
            }
        }
    }
}

@Composable
private fun GapDivider(days: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = pluralStringResource(Res.plurals.planner_whatif_gap, days, days),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

// ---- Conflict preview (inline in the editor) ----

@Composable
private fun ConflictPanel(preview: ConflictPreview) {
    // Stable colour per trip across both rows and the legend, keyed by trip key.
    // The trip being edited always takes the first series colour so it's easy to
    // follow as it moves between "Now" and "After".
    val colorMap = remember(preview) { buildColorMap(preview) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(Res.string.planner_whatif_conflict_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))

            val all = preview.before + preview.after
            val minDay = all.minOf { it.startDate.toEpochDays() }
            val maxDay = all.maxOf { it.endDate.toEpochDays() }
            val pad = ((maxDay - minDay) / 8).coerceAtLeast(1)
            val windowStart = minDay - pad
            val total = (maxDay + pad) - windowStart + 1

            Text(
                stringResource(Res.string.planner_whatif_conflict_now),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BarRow(preview.before, windowStart, total, colorMap)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.planner_whatif_conflict_after),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BarRow(preview.after, windowStart, total, colorMap)
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    shortDate(LocalDate.fromEpochDays(windowStart)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    shortDate(LocalDate.fromEpochDays(windowStart + total - 1)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(12.dp))
            // Legend: which colour is which trip.
            preview.after.sortedBy { it.startDate }.forEach { trip ->
                LegendRow(color = colorMap[trip.key] ?: MaterialTheme.colorScheme.outline, trip = trip)
                Spacer(Modifier.height(4.dp))
            }

            if (preview.changes.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                preview.changes.forEach { change ->
                    Text(
                        text = changeLine(change),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendRow(color: Color, trip: WorkingTrip) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(countryCodeToFlag(trip.countryCode), style = MaterialTheme.typography.bodyMedium)
        Text(
            text = "${CountryCatalog.nameFor(trip.countryCode)}  ·  ${shortDate(trip.startDate)} – ${shortDate(trip.endDate)}",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun changeLine(change: ConflictChange): String {
    val name = CountryCatalog.nameFor(change.countryCode)
    return when (change.kind) {
        ConflictKind.REMOVED -> stringResource(Res.string.planner_whatif_clash_removed, name)
        ConflictKind.SHRUNK -> stringResource(
            Res.string.planner_whatif_clash_shrunk,
            name,
            change.newStart?.let(::shortDate).orEmpty(),
            change.newEnd?.let(::shortDate).orEmpty(),
        )
        ConflictKind.SPLIT -> stringResource(Res.string.planner_whatif_clash_split, name)
    }
}

private fun buildColorMap(preview: ConflictPreview): Map<Long, Color> {
    val keys = (preview.before + preview.after)
        .distinctBy { it.key }
        .sortedBy { it.startDate }
        .map { it.key }
    val map = HashMap<Long, Color>()
    // Edited trip pinned to the first colour; the rest cycle the remaining palette.
    map[preview.editedKey] = SERIES_COLORS.first()
    var i = 1
    for (key in keys) {
        if (key == preview.editedKey) continue
        map[key] = SERIES_COLORS[i % SERIES_COLORS.size]
        i++
    }
    return map
}

@Composable
private fun BarRow(trips: List<WorkingTrip>, minEpochDay: Long, total: Long, colorMap: Map<Long, Color>) {
    // Absolute proportional positions against the SHARED window, so a given day
    // lands at the same x in the "Now" and "After" rows (weights would normalise
    // per-row and misalign / lose a leading offset).
    val fallback = MaterialTheme.colorScheme.outline
    val track = MaterialTheme.colorScheme.surfaceContainerLowest
    val totalF = total.toFloat().coerceAtLeast(1f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .padding(top = 3.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(track),
    ) {
        val w = size.width
        val h = size.height
        val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        val inset = 1.dp.toPx()
        trips.forEach { trip ->
            val x0 = ((trip.startDate.toEpochDays() - minEpochDay).toFloat() / totalF) * w
            val x1 = ((trip.endDate.toEpochDays() + 1 - minEpochDay).toFloat() / totalF) * w
            val left = (x0 + inset).coerceIn(0f, w)
            val right = (x1 - inset).coerceIn(left, w)
            drawRoundRect(
                color = colorMap[trip.key] ?: fallback,
                topLeft = Offset(left, 0f),
                size = Size((right - left).coerceAtLeast(0f), h),
                cornerRadius = radius,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripEditorSheet(
    target: EditorTarget,
    otherTrips: List<WorkingTrip>,
    previewProvider: (String, LocalDate, LocalDate) -> ConflictPreview?,
    onDismiss: () -> Unit,
    onSave: (String, LocalDate, LocalDate) -> Unit,
) {
    val takenColors = remember(otherTrips) {
        otherTrips.mapIndexed { i, t -> t.key to SERIES_COLORS[i % SERIES_COLORS.size] }.toMap()
    }
    val editing = target as? EditorTarget.Edit
    val add = target as? EditorTarget.Add
    var countryCode by remember { mutableStateOf(editing?.trip?.countryCode ?: "") }
    var startMs by remember {
        mutableStateOf((editing?.trip?.startDate ?: add?.start)?.toPickerUtcMillis())
    }
    var endMs by remember {
        mutableStateOf((editing?.trip?.endDate ?: add?.end)?.toPickerUtcMillis())
    }
    var showCountryPicker by remember { mutableStateOf(false) }
    var dateField by remember { mutableStateOf<Int?>(null) } // 0 = start, 1 = end
    var error by remember { mutableStateOf<String?>(null) }

    val invalidCountry = stringResource(Res.string.planner_invalid_country)
    val invalidDates = stringResource(Res.string.planner_invalid_dates)
    val invalidRange = stringResource(Res.string.planner_invalid_range)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val startLd = startMs?.let(::pickerMillisToLocalDate)
    val endLd = endMs?.let(::pickerMillisToLocalDate)
    val preview = if (countryCode.isNotBlank() && startLd != null && endLd != null && endLd >= startLd) {
        remember(countryCode, startLd, endLd) { previewProvider(countryCode, startLd, endLd) }
    } else {
        null
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = if (editing != null) {
                    stringResource(Res.string.planner_editor_title_edit)
                } else {
                    stringResource(Res.string.planner_editor_title_add)
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(16.dp))
            PickerField(
                label = stringResource(Res.string.planner_country),
                value = countryCode.takeIf { it.isNotBlank() }?.let { CountryCatalog.nameFor(it) },
                placeholder = stringResource(Res.string.planner_pick_country),
                onClick = { showCountryPicker = true },
                leading = if (countryCode.isNotBlank()) {
                    { Text(countryCodeToFlag(countryCode), style = MaterialTheme.typography.titleLarge) }
                } else {
                    null
                },
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PickerField(
                    label = stringResource(Res.string.planner_start),
                    value = startMs?.let { formatFullDate(it) },
                    placeholder = stringResource(Res.string.planner_pick_date),
                    onClick = { dateField = 0 },
                    modifier = Modifier.weight(1f),
                )
                PickerField(
                    label = stringResource(Res.string.planner_end),
                    value = endMs?.let { formatFullDate(it) },
                    placeholder = stringResource(Res.string.planner_pick_date),
                    onClick = { dateField = 1 },
                    modifier = Modifier.weight(1f),
                )
            }

            preview?.let {
                Spacer(Modifier.height(16.dp))
                ConflictPanel(it)
            }

            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(stringResource(Res.string.comp_cancel))
                }
                Button(
                    onClick = {
                        error = when {
                            countryCode.isBlank() -> invalidCountry
                            startLd == null || endLd == null -> invalidDates
                            endLd < startLd -> invalidRange
                            else -> null
                        }
                        if (error == null) onSave(countryCode, startLd!!, endLd!!)
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(Res.string.planner_save)) }
            }
        }
    }

    if (showCountryPicker) {
        CountrySearchSheet(
            currentSelection = countryCode.takeIf { it.isNotBlank() },
            title = stringResource(Res.string.planner_country_sheet_title),
            onDismiss = { showCountryPicker = false },
            onSelect = { picked -> picked?.let { countryCode = it } },
        )
    }
    dateField?.let { field ->
        val current = if (field == 0) startMs else (endMs ?: startMs)
        AppDatePickerDialog(
            initialDate = current?.let(::pickerMillisToLocalDate),
            onDismiss = { dateField = null },
            onPicked = { picked ->
                val ms = picked.toPickerUtcMillis()
                if (field == 0) {
                    startMs = ms
                    if (endMs == null || endMs!! < ms) endMs = ms
                } else {
                    endMs = ms
                }
                dateField = null
            },
            header = if (otherTrips.isNotEmpty()) {
                { TakenDaysHeader(otherTrips, takenColors) }
            } else {
                null
            },
        )
    }
}

private fun shortDate(d: LocalDate): String {
    val month = localizedShortMonthName(d.monthNumber) ?: d.monthNumber.toString()
    return "${d.dayOfMonth} $month"
}

/** Non-blocking "already planned" strip shown above the date-picker calendar so
 *  the user sees which days other trips occupy without days being disabled. */
@Composable
private fun TakenDaysHeader(otherTrips: List<WorkingTrip>, colorMap: Map<Long, Color>) {
    if (otherTrips.isEmpty()) return
    val minDay = otherTrips.minOf { it.startDate.toEpochDays() }
    val maxDay = otherTrips.maxOf { it.endDate.toEpochDays() }
    val pad = ((maxDay - minDay) / 8).coerceAtLeast(1)
    val windowStart = minDay - pad
    val total = (maxDay + pad) - windowStart + 1
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
        Text(
            text = stringResource(Res.string.planner_whatif_taken_header),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        BarRow(otherTrips, windowStart, total, colorMap)
        Spacer(Modifier.height(2.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                shortDate(LocalDate.fromEpochDays(windowStart)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                shortDate(LocalDate.fromEpochDays(windowStart + total - 1)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
