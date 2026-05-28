package com.fahrnerlabs.nomadtrack.evidence

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet
import com.fahrnerlabs.nomadtrack.ui.components.InlineEmptyState
import com.fahrnerlabs.nomadtrack.ui.components.RadioOptionPickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.SharedCountryFlag
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatDateRange
import com.fahrnerlabs.nomadtrack.ui.util.isDateRangeType
import com.fahrnerlabs.nomadtrack.viewmodel.MergeCandidates
import com.fahrnerlabs.nomadtrack.viewmodel.StayDetailViewModel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StayDetailScreen(
    stayId: Long,
    onBack: () -> Unit,
    onVisaClick: (Long) -> Unit,
    onAddVisaClick: (countryCode: String) -> Unit,
    onCountryClick: (countryCode: String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: StayDetailViewModel = koinViewModel(parameters = { parametersOf(stayId) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()

    val context = LocalContext.current

    // Picker state. `attachTarget` decides where the picked file lands:
    // STAY (regular evidence attached to the country+date) or one of the
    // two crossings (boundary evidence). The crossing pickers skip the
    // date-picker step since a crossing already carries its own dates.
    var attachTarget by remember { mutableStateOf<AttachTarget>(AttachTarget.Stay) }
    var pendingEvidence by remember { mutableStateOf<Pair<Uri, EvidenceType>?>(null) }
    var pendingDateForAttach by remember { mutableStateOf<Pair<Uri, EvidenceType>?>(null) }
    var pendingCrossingAttach by remember { mutableStateOf<Triple<Long, Uri, EvidenceType>?>(null) }
    var isEditing by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showSplitPicker by remember { mutableStateOf(false) }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        when (val target = attachTarget) {
            AttachTarget.Stay -> pendingEvidence = uri to EvidenceType.VISUAL
            is AttachTarget.Crossing -> pendingCrossingAttach = Triple(target.crossingId, uri, EvidenceType.VISUAL)
        }
    }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        when (val target = attachTarget) {
            AttachTarget.Stay -> pendingEvidence = uri to EvidenceType.OTHER
            is AttachTarget.Crossing -> pendingCrossingAttach = Triple(target.crossingId, uri, EvidenceType.OTHER)
        }
    }

    Scaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit stay" else "Stay detail") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    if (!isEditing && state != null) {
                        IconButton(onClick = { isEditing = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit stay")
                        }
                        IconButton(onClick = { showSplitPicker = true }) {
                            Icon(Icons.AutoMirrored.Filled.CallSplit, contentDescription = "Split stay")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete stay")
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        val current = state
        if (current == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isEditing) {
                item {
                    StayEditCard(
                        stay = current.stay,
                        busy = busy,
                        onCancel = { isEditing = false },
                        onSave = { country, entry, exit, notes ->
                            viewModel.saveEdit(
                                countryCode = country,
                                entryAt = entry,
                                exitAt = exit,
                                notes = notes,
                            ) { result -> if (result.isSuccess) isEditing = false }
                        },
                    )
                }
            } else {
                item {
                    StayHeader(
                        stay = current.stay,
                        derivedConfidence = current.derivedConfidence,
                        onCountryClick = onCountryClick,
                    )
                }
            }
            if (!isEditing && current.entryCrossing != null) {
                item {
                    Spacer(Modifier.height(8.dp))
                    CrossingsSection(
                        entryCrossing = current.entryCrossing,
                        exitCrossing = current.exitCrossing,
                        entryEvidence = current.entryCrossingEvidence,
                        exitEvidence = current.exitCrossingEvidence,
                        onPickPhotoForEntry = {
                            attachTarget = AttachTarget.Crossing(current.entryCrossing.id)
                            photoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        onPickDocForEntry = {
                            attachTarget = AttachTarget.Crossing(current.entryCrossing.id)
                            documentLauncher.launch(arrayOf("application/pdf"))
                        },
                        onPickPhotoForExit = {
                            current.exitCrossing?.id?.let { id ->
                                attachTarget = AttachTarget.Crossing(id)
                                photoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            }
                        },
                        onPickDocForExit = {
                            current.exitCrossing?.id?.let { id ->
                                attachTarget = AttachTarget.Crossing(id)
                                documentLauncher.launch(arrayOf("application/pdf"))
                            }
                        },
                        onOpenEvidence = { e ->
                            openEvidence(context, viewModel.fileStore().fileFor(e.filePath))
                        },
                        onRemoveEvidence = { e -> viewModel.removeEvidence(e) },
                        onUpdateCrossingDates = viewModel::updateCrossingDates,
                    )
                }
            }
            if (!isEditing && current.dayConfidences.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    DayByDayEvidenceSection(days = current.dayConfidences)
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                VisaSection(
                    stayCountryCode = current.stay.countryCode,
                    applicableVisas = current.applicableVisas,
                    onVisaClick = onVisaClick,
                    onAddVisaClick = onAddVisaClick,
                )
            }
            if (!isEditing && (current.mergeCandidates.previous != null || current.mergeCandidates.next != null)) {
                item {
                    Spacer(Modifier.height(8.dp))
                    MergeSection(
                        candidates = current.mergeCandidates,
                        busy = busy,
                        onConfirmMerge = { otherStayId ->
                            viewModel.mergeWith(otherStayId) { result ->
                                if (result.isSuccess) onBack()
                            }
                        },
                    )
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Evidence (${current.evidence.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        enabled = !busy,
                        onClick = {
                            photoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (busy) "Adding…" else "Add photo")
                    }
                    Button(
                        enabled = !busy,
                        onClick = { documentLauncher.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Add document")
                    }
                }
            }
            if (current.evidence.isEmpty()) {
                item { EvidenceEmptyState() }
            } else {
                items(current.evidence, key = { it.id }) { evidence ->
                    val file = viewModel.fileStore().fileFor(evidence.filePath)
                    EvidenceRow(
                        typeLabel = evidence.type.displayLabel(),
                        createdAt = evidence.createdAt,
                        file = file,
                        onClick = { openEvidence(context, file) },
                        onDelete = { viewModel.removeEvidence(evidence) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    pendingEvidence?.let { (uri, defaultType) ->
        RadioOptionPickerDialog(
            title = "What kind of evidence?",
            options = EvidenceType.entries,
            initialSelection = defaultType,
            labelOf = { it.displayLabel() },
            onDismiss = { pendingEvidence = null },
            onConfirm = { type ->
                pendingDateForAttach = uri to type
                pendingEvidence = null
            },
        )
    }

    // Crossing-attach: pick the type then attach directly — no date picker,
    // the crossing already carries its own date.
    pendingCrossingAttach?.let { (crossingId, uri, defaultType) ->
        RadioOptionPickerDialog(
            title = "What kind of evidence?",
            options = EvidenceType.entries,
            initialSelection = defaultType,
            labelOf = { it.displayLabel() },
            onDismiss = { pendingCrossingAttach = null },
            onConfirm = { type ->
                viewModel.addCrossingEvidence(crossingId, uri, type)
                pendingCrossingAttach = null
                attachTarget = AttachTarget.Stay
            },
        )
    }

    pendingDateForAttach?.let { (uri, type) ->
        val today = remember {
            Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        }
        if (type.isDateRangeType()) {
            EvidenceDateRangePickerDialog(
                onDismiss = { pendingDateForAttach = null },
                onSkip = {
                    viewModel.addEvidence(uri, type, startDate = null, endDate = null)
                    pendingDateForAttach = null
                },
                onPicked = { start, end ->
                    viewModel.addEvidence(uri, type, startDate = start, endDate = end)
                    pendingDateForAttach = null
                },
            )
        } else {
            EvidenceDatePickerDialog(
                initialDate = today,
                onDismiss = { pendingDateForAttach = null },
                onSkip = {
                    viewModel.addEvidence(uri, type, startDate = null, endDate = null)
                    pendingDateForAttach = null
                },
                onPicked = { date ->
                    viewModel.addEvidence(uri, type, startDate = date, endDate = null)
                    pendingDateForAttach = null
                },
            )
        }
    }

    if (showSplitPicker) {
        val currentState = state
        if (currentState != null) {
            val tz = TimeZone.currentSystemDefault()
            val stay = currentState.stay
            val entryDayMs = stay.entryAt.toLocalDateTime(tz).date.toEpochDays() * MS_PER_DAY
            val effectiveExit = stay.exitAt ?: Clock.System.now()
            val exitDayMs = effectiveExit.toLocalDateTime(tz).date.toEpochDays() * MS_PER_DAY
            val midpointMs = (entryDayMs + exitDayMs) / 2
            DateOnlyPickerDialog(
                initial = Instant.fromEpochMilliseconds(midpointMs),
                tz = tz,
                onDismiss = { showSplitPicker = false },
                onPicked = { picked ->
                    viewModel.splitStay(picked) { showSplitPicker = false }
                },
                minExclusiveUtcMs = entryDayMs,
                maxExclusiveUtcMs = exitDayMs,
            )
        } else {
            showSplitPicker = false
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete this stay?") },
            text = {
                Text(
                    "The stay and any attached evidence (photos, documents) " +
                        "will be permanently removed. This cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        viewModel.deleteStay { result ->
                            if (result.isSuccess) {
                                showDeleteConfirm = false
                                onBack()
                            }
                        }
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun StayHeader(
    stay: CountryStay,
    derivedConfidence: StayConfidence,
    onCountryClick: (String) -> Unit,
) {
    val tz = TimeZone.currentSystemDefault()
    val entryDate = stay.entryAt.toLocalDateTime(tz).date
    val exitDate = stay.exitAt?.toLocalDateTime(tz)?.date
    val nowDate = Clock.System.now().toLocalDateTime(tz).date
    val effectiveExit = exitDate ?: nowDate
    val days = entryDate.toEpochDays().let { e -> effectiveExit.toEpochDays() - e + 1 }
    val isOpen = stay.exitAt == null

    Card(
        modifier = Modifier.fillMaxWidth().clickable { onCountryClick(stay.countryCode) },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SharedCountryFlag(
                countryCode = stay.countryCode,
                transitionKey = "stay-flag-${stay.id}",
                style = MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = CountryCatalog.nameFor(stay.countryCode),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = formatDateRange(
                        startEpochMs = stay.entryAt.toEpochMilliseconds(),
                        endEpochMs = stay.exitAt?.toEpochMilliseconds(),
                        nowLabel = "now",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(6.dp))
                BandChip(band = derivedConfidence)
            }
            Spacer(Modifier.size(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = days.toString(),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (isOpen) "days here" else "days",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun VisaSection(
    stayCountryCode: String,
    applicableVisas: List<Visa>,
    onVisaClick: (Long) -> Unit,
    onAddVisaClick: (countryCode: String) -> Unit,
) {
    Text(
        text = "Applicable visa(s)",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(8.dp))
    if (applicableVisas.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "No visa on file for this stay.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { onAddVisaClick(stayCountryCode) }) {
                    Text("Add visa")
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            applicableVisas.forEach { visa ->
                VisaLinkRow(visa = visa, onClick = { onVisaClick(visa.id) })
            }
        }
    }
}

@Composable
private fun VisaLinkRow(visa: Visa, onClick: () -> Unit) {
    val tz = TimeZone.currentSystemDefault()
    val from = visa.validFrom.toLocalDateTime(tz).date
    val until = visa.validUntil.toLocalDateTime(tz).date
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            val titleLabel = buildString {
                append(visa.type.displayLabel())
                if (visa.scope == VisaScope.SCHENGEN) append(" · Schengen")
            }
            Text(
                text = titleLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "$from – $until",
                style = MaterialTheme.typography.bodySmall,
            )
            visa.documentNumber?.takeIf { it.isNotBlank() }?.let { doc ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Doc · $doc",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun EvidenceEmptyState() {
    InlineEmptyState(
        emoji = "📸",
        text = "No evidence yet. Attach a photo (passport stamp, boarding pass) or a PDF.",
    )
}

@Composable
private fun MergeSection(
    candidates: MergeCandidates,
    busy: Boolean,
    onConfirmMerge: (otherStayId: Long) -> Unit,
) {
    val tz = TimeZone.currentSystemDefault()
    var pendingMerge by remember { mutableStateOf<CountryStay?>(null) }
    Text(
        text = "Merge with neighbor",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(8.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        candidates.previous?.let { prev ->
            MergeCandidateRow(
                label = "Merge with previous",
                stay = prev,
                tz = tz,
                onClick = { pendingMerge = prev },
            )
        }
        candidates.next?.let { next ->
            MergeCandidateRow(
                label = "Merge with next",
                stay = next,
                tz = tz,
                onClick = { pendingMerge = next },
            )
        }
    }
    pendingMerge?.let { other ->
        val entry = other.entryAt.toLocalDateTime(tz).date
        val exit = other.exitAt?.toLocalDateTime(tz)?.date?.toString() ?: "now"
        AlertDialog(
            onDismissRequest = { pendingMerge = null },
            title = { Text("Merge stays?") },
            text = {
                Text(
                    "The two stays in ${CountryCatalog.nameFor(other.countryCode)} " +
                        "($entry – $exit and this one) will be combined into a single " +
                        "stay spanning the full range. Notes are concatenated and any " +
                        "attached evidence moves with the merged stay. This cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        onConfirmMerge(other.id)
                        pendingMerge = null
                    },
                ) { Text("Merge") }
            },
            dismissButton = {
                TextButton(onClick = { pendingMerge = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun MergeCandidateRow(
    label: String,
    stay: CountryStay,
    tz: TimeZone,
    onClick: () -> Unit,
) {
    val entry = stay.entryAt.toLocalDateTime(tz).date
    val exit = stay.exitAt?.toLocalDateTime(tz)?.date?.toString() ?: "now"
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SharedCountryFlag(
                countryCode = stay.countryCode,
                transitionKey = "merge-candidate-${stay.id}",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$entry – $exit",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StayEditCard(
    stay: CountryStay,
    busy: Boolean,
    onCancel: () -> Unit,
    onSave: (
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        notes: String?,
    ) -> Unit,
) {
    val tz = TimeZone.currentSystemDefault()
    var country by remember(stay.id) { mutableStateOf(stay.countryCode) }
    var entryAt by remember(stay.id) { mutableStateOf(stay.entryAt) }
    var exitAt by remember(stay.id) { mutableStateOf(stay.exitAt) }
    var stillHere by remember(stay.id) { mutableStateOf(stay.exitAt == null) }
    var notes by remember(stay.id) { mutableStateOf(stay.notes.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var showEntryPicker by remember { mutableStateOf(false) }
    var showExitPicker by remember { mutableStateOf(false) }

    LaunchedEffect(stillHere) {
        if (stillHere) exitAt = null
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditFieldRow(
                label = "Country",
                value = "${countryCodeToFlag(country)}  ${CountryCatalog.nameFor(country)}",
                onClick = { showCountryPicker = true },
            )
            EditFieldRow(
                label = "Entry",
                value = entryAt.toLocalDateTime(tz).date.toString(),
                onClick = { showEntryPicker = true },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Still here", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "No exit date — stay is open",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Switch(checked = stillHere, onCheckedChange = { stillHere = it })
            }
            if (!stillHere) {
                EditFieldRow(
                    label = "Exit",
                    value = exitAt?.toLocalDateTime(tz)?.date?.toString() ?: "Pick a date",
                    onClick = { showExitPicker = true },
                )
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                placeholder = { Text("Optional context — purpose of trip, accommodation, etc.") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )
            errorText?.let { text ->
                Text(
                    text = text,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                OutlinedButton(onClick = onCancel, enabled = !busy) { Text("Cancel") }
                Button(
                    enabled = !busy,
                    onClick = {
                        val effectiveExit = if (stillHere) null else exitAt
                        if (effectiveExit != null && effectiveExit < entryAt) {
                            errorText = "Exit must be on or after entry"
                            return@Button
                        }
                        errorText = null
                        onSave(
                            country,
                            entryAt,
                            effectiveExit,
                            notes.trim().ifBlank { null },
                        )
                    },
                ) { Text(if (busy) "Saving…" else "Save") }
            }
        }
    }

    if (showCountryPicker) {
        CountrySearchSheet(
            currentSelection = country,
            title = "Country",
            onDismiss = { showCountryPicker = false },
            onSelect = { picked -> picked?.let { country = it } },
        )
    }
    if (showEntryPicker) {
        DateOnlyPickerDialog(
            initial = entryAt,
            tz = tz,
            onDismiss = { showEntryPicker = false },
            onPicked = { entryAt = it; showEntryPicker = false },
        )
    }
    if (showExitPicker) {
        DateOnlyPickerDialog(
            initial = exitAt ?: entryAt,
            tz = tz,
            onDismiss = { showExitPicker = false },
            onPicked = { exitAt = it; showExitPicker = false },
        )
    }
}

/**
 * Routes picker results from the platform photo/document launchers to the
 * right attach destination. The picker callback can't change at launch
 * time, so a single set of launchers is shared between the stay-evidence
 * flow and the per-crossing flows; this sealed type holds the current
 * target so the result lambda knows where to dispatch.
 */
private sealed interface AttachTarget {
    data object Stay : AttachTarget
    data class Crossing(val crossingId: Long) : AttachTarget
}

@Composable
private fun EditFieldRow(label: String, value: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(2.dp))
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

/**
 * Date picker for attaching evidence — the "when is this from" step that runs
 * after the type picker. Includes a Skip button so the user can attach without
 * a date (which falls back to "uniform across the stay" in the scorer).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EvidenceDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onSkip: () -> Unit,
    onPicked: (LocalDate) -> Unit,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.toEpochDays() * MS_PER_DAY,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { utcMs ->
                    onPicked(LocalDate.fromEpochDays((utcMs / MS_PER_DAY).toInt()))
                } ?: onSkip()
            }) { Text("Set date") }
        },
        dismissButton = {
            TextButton(onClick = onSkip) { Text("Skip") }
        },
    ) {
        Column {
            Text(
                text = "When is this evidence from?",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
            DatePicker(state = state)
        }
    }
}

/**
 * Date-range variant of [EvidenceDatePickerDialog] for LODGING /
 * COMMUNICATION / IDENTITY evidence — the categories that span multiple
 * days. Skip still attaches with both dates null (uniform-across-stay).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EvidenceDateRangePickerDialog(
    onDismiss: () -> Unit,
    onSkip: () -> Unit,
    onPicked: (LocalDate, LocalDate) -> Unit,
) {
    val state = rememberDateRangePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedStartDateMillis != null && state.selectedEndDateMillis != null,
                onClick = {
                    val s = state.selectedStartDateMillis
                    val e = state.selectedEndDateMillis
                    if (s != null && e != null) {
                        onPicked(
                            LocalDate.fromEpochDays((s / MS_PER_DAY).toInt()),
                            LocalDate.fromEpochDays((e / MS_PER_DAY).toInt()),
                        )
                    } else {
                        onSkip()
                    }
                },
            ) { Text("Set range") }
        },
        dismissButton = {
            TextButton(onClick = onSkip) { Text("Skip") }
        },
    ) {
        Column {
            Text(
                text = "When does this evidence cover?",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
            DateRangePicker(state = state)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateOnlyPickerDialog(
    initial: Instant,
    tz: TimeZone,
    onDismiss: () -> Unit,
    onPicked: (Instant) -> Unit,
    minExclusiveUtcMs: Long? = null,
    maxExclusiveUtcMs: Long? = null,
) {
    val initialLocal = initial.toLocalDateTime(tz)
    val selectableDates = remember(minExclusiveUtcMs, maxExclusiveUtcMs) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val afterMin = minExclusiveUtcMs?.let { utcTimeMillis > it } ?: true
                val beforeMax = maxExclusiveUtcMs?.let { utcTimeMillis < it } ?: true
                return afterMin && beforeMax
            }
        }
    }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialLocal.date.toEpochDays() * MS_PER_DAY,
        selectableDates = selectableDates,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { utcMs ->
                    val pickedDate = LocalDate.fromEpochDays((utcMs / MS_PER_DAY).toInt())
                    val combined = LocalDateTime(pickedDate, initialLocal.time)
                    onPicked(combined.toInstant(tz))
                } ?: onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state = state)
    }
}

private const val MS_PER_DAY = 86_400_000L
