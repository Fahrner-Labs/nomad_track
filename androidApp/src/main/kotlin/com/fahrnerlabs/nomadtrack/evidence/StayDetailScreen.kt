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
import androidx.compose.material.icons.outlined.PhotoLibrary
import com.fahrnerlabs.nomadtrack.ui.components.HeroStat
import com.fahrnerlabs.nomadtrack.ui.components.HeroCard
import com.fahrnerlabs.nomadtrack.ui.components.NoVisaCard
import com.fahrnerlabs.nomadtrack.ui.util.visaTitleLabel
import com.fahrnerlabs.nomadtrack.ui.util.noVisaNeededLabel
import com.fahrnerlabs.nomadtrack.ui.components.ConfirmDangerDialog
import com.fahrnerlabs.nomadtrack.ui.components.AppDateInstantPickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.StayForm
import com.fahrnerlabs.nomadtrack.ui.components.AppDatePickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.ConfidenceChip
import com.fahrnerlabs.nomadtrack.ui.components.AppDateRangePickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.exclusiveBoundsSelectable
import com.fahrnerlabs.nomadtrack.ui.util.toPickerUtcMillis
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
import com.fahrnerlabs.nomadtrack.ui.util.labelRes
import com.fahrnerlabs.nomadtrack.ui.util.formatDateRange
import com.fahrnerlabs.nomadtrack.ui.util.isDateRangeType
import com.fahrnerlabs.nomadtrack.viewmodel.MergeCandidates
import com.fahrnerlabs.nomadtrack.viewmodel.StayDetailViewModel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.comp_cancel
import com.fahrnerlabs.nomadtrack.ui.resources.comp_now
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_action_delete
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_action_edit
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_action_split
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_add_document
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_add_photo
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_adding
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_applicable_visas
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_back
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_days
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_days_here
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_delete
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_delete_body
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_delete_title
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_doc_number
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_evidence_count
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_evidence_date_title
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_evidence_empty
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_evidence_kind_title
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_evidence_range_title
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_merge_confirm
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_merge_dialog_body
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_merge_dialog_title
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_merge_next
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_merge_previous
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_merge_section
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_no_visa_on_file
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_save_failed
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_set_date
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_set_range
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_title
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_title_edit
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
    val citizenships by viewModel.citizenships.collectAsStateWithLifecycle()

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
    var editError by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showSplitPicker by remember { mutableStateOf(false) }

    // Resolved at composition — consumed inside the non-composable save callback.
    val saveFailedMessage = stringResource(Res.string.staydetail_save_failed)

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
                title = {
                    Text(
                        if (isEditing) {
                            stringResource(Res.string.staydetail_title_edit)
                        } else {
                            stringResource(Res.string.staydetail_title)
                        },
                    )
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.staydetail_back))
                    }
                },
                actions = {
                    if (!isEditing && state != null) {
                        IconButton(onClick = { isEditing = true }) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = stringResource(Res.string.staydetail_action_edit),
                            )
                        }
                        IconButton(onClick = { showSplitPicker = true }) {
                            Icon(
                                Icons.AutoMirrored.Filled.CallSplit,
                                contentDescription = stringResource(Res.string.staydetail_action_split),
                            )
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = stringResource(Res.string.staydetail_action_delete),
                            )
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
                        onCancel = { isEditing = false; editError = null },
                        onSave = { country, entry, exit, notes ->
                            editError = null
                            viewModel.saveEdit(
                                countryCode = country,
                                entryAt = entry,
                                exitAt = exit,
                                notes = notes,
                            ) { result ->
                                if (result.isSuccess) {
                                    isEditing = false
                                } else {
                                    editError = result.exceptionOrNull()?.message
                                        ?: saveFailedMessage
                                }
                            }
                        },
                        submitError = editError,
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
                    noVisaNeeded = noVisaNeededLabel(current.stay.countryCode, citizenships),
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
                    text = stringResource(Res.string.staydetail_evidence_count, current.evidence.size),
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
                        Text(
                            if (busy) {
                                stringResource(Res.string.staydetail_adding)
                            } else {
                                stringResource(Res.string.staydetail_add_photo)
                            },
                        )
                    }
                    Button(
                        enabled = !busy,
                        onClick = { documentLauncher.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(Res.string.staydetail_add_document))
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
            title = stringResource(Res.string.staydetail_evidence_kind_title),
            options = EvidenceType.entries,
            initialSelection = defaultType,
            labelOf = { stringResource(it.labelRes()) },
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
            title = stringResource(Res.string.staydetail_evidence_kind_title),
            options = EvidenceType.entries,
            initialSelection = defaultType,
            labelOf = { stringResource(it.labelRes()) },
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
            AppDateRangePickerDialog(
                initialStart = null,
                initialEnd = null,
                title = stringResource(Res.string.staydetail_evidence_range_title),
                confirmLabel = stringResource(Res.string.staydetail_set_range),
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
            AppDatePickerDialog(
                initialDate = today,
                title = stringResource(Res.string.staydetail_evidence_date_title),
                confirmLabel = stringResource(Res.string.staydetail_set_date),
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
            val entryDayMs = stay.entryAt.toLocalDateTime(tz).date.toPickerUtcMillis()
            val effectiveExit = stay.exitAt ?: Clock.System.now()
            val exitDayMs = effectiveExit.toLocalDateTime(tz).date.toPickerUtcMillis()
            val midpointMs = (entryDayMs + exitDayMs) / 2
            AppDateInstantPickerDialog(
                initial = Instant.fromEpochMilliseconds(midpointMs),
                tz = tz,
                onDismiss = { showSplitPicker = false },
                onPicked = { picked ->
                    viewModel.splitStay(picked) { showSplitPicker = false }
                },
                selectableDates = exclusiveBoundsSelectable(entryDayMs, exitDayMs),
            )
        } else {
            showSplitPicker = false
        }
    }

    if (showDeleteConfirm) {
        ConfirmDangerDialog(
            title = stringResource(Res.string.staydetail_delete_title),
            body = stringResource(Res.string.staydetail_delete_body),
            confirmLabel = stringResource(Res.string.staydetail_delete),
            confirmEnabled = !busy,
            onConfirm = {
                viewModel.deleteStay { result ->
                    if (result.isSuccess) {
                        showDeleteConfirm = false
                        onBack()
                    }
                }
            },
            onDismiss = { showDeleteConfirm = false },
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

    HeroCard(
        onClick = { onCountryClick(stay.countryCode) },
        leading = {
            SharedCountryFlag(
                countryCode = stay.countryCode,
                transitionKey = "stay-flag-${stay.id}",
                style = MaterialTheme.typography.headlineLarge,
            )
        },
        center = {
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
                    nowLabel = stringResource(Res.string.comp_now),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(6.dp))
            ConfidenceChip(band = derivedConfidence)
        },
        trailing = {
            HeroStat(
                value = days.toString(),
                label = if (isOpen) {
                    stringResource(Res.string.staydetail_days_here)
                } else {
                    stringResource(Res.string.staydetail_days)
                },
            )
        },
    )
}

@Composable
private fun VisaSection(
    stayCountryCode: String,
    applicableVisas: List<Visa>,
    onVisaClick: (Long) -> Unit,
    onAddVisaClick: (countryCode: String) -> Unit,
    noVisaNeeded: String? = null,
) {
    Text(
        text = stringResource(Res.string.staydetail_applicable_visas),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(8.dp))
    if (applicableVisas.isEmpty()) {
        if (noVisaNeeded != null) {
            Text(
                text = noVisaNeeded,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            NoVisaCard(
                message = stringResource(Res.string.staydetail_no_visa_on_file),
                onAddVisa = { onAddVisaClick(stayCountryCode) },
            )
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
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            val titleLabel =
                visaTitleLabel(visa.type.displayLabel(), visa.scope == VisaScope.SCHENGEN)
            Text(
                text = titleLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = formatDateRange(
                    startEpochMs = visa.validFrom.toEpochMilliseconds(),
                    endEpochMs = visa.validUntil.toEpochMilliseconds(),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
            visa.documentNumber?.takeIf { it.isNotBlank() }?.let { doc ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(Res.string.staydetail_doc_number, doc),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun EvidenceEmptyState() {
    InlineEmptyState(
        icon = Icons.Outlined.PhotoLibrary,
        text = stringResource(Res.string.staydetail_evidence_empty),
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
        text = stringResource(Res.string.staydetail_merge_section),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(8.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        candidates.previous?.let { prev ->
            MergeCandidateRow(
                label = stringResource(Res.string.staydetail_merge_previous),
                stay = prev,
                tz = tz,
                onClick = { pendingMerge = prev },
            )
        }
        candidates.next?.let { next ->
            MergeCandidateRow(
                label = stringResource(Res.string.staydetail_merge_next),
                stay = next,
                tz = tz,
                onClick = { pendingMerge = next },
            )
        }
    }
    pendingMerge?.let { other ->
        val entry = other.entryAt.toLocalDateTime(tz).date
        val exit = other.exitAt?.toLocalDateTime(tz)?.date?.toString()
            ?: stringResource(Res.string.comp_now)
        AlertDialog(
            onDismissRequest = { pendingMerge = null },
            title = { Text(stringResource(Res.string.staydetail_merge_dialog_title)) },
            text = {
                Text(
                    stringResource(
                        Res.string.staydetail_merge_dialog_body,
                        CountryCatalog.nameFor(other.countryCode),
                        entry.toString(),
                        exit,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        onConfirmMerge(other.id)
                        pendingMerge = null
                    },
                ) { Text(stringResource(Res.string.staydetail_merge_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingMerge = null }) {
                    Text(stringResource(Res.string.comp_cancel))
                }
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
    val exit = stay.exitAt?.toLocalDateTime(tz)?.date?.toString()
        ?: stringResource(Res.string.comp_now)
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
    submitError: String? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        StayForm(
            busy = busy,
            onCancel = onCancel,
            onSubmit = onSave,
            modifier = Modifier.padding(16.dp),
            stateKey = stay.id,
            initialCountryCode = stay.countryCode,
            initialEntryAt = stay.entryAt,
            initialExitAt = stay.exitAt,
            initialStillHere = stay.exitAt == null,
            initialNotes = stay.notes,
            submitError = submitError,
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

