package com.fahrnerlabs.nomadtrack.planner

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceRow
import com.fahrnerlabs.nomadtrack.evidence.openEvidence
import com.fahrnerlabs.nomadtrack.ui.components.AppDatePickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.ConfirmDangerDialog
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet
import com.fahrnerlabs.nomadtrack.ui.components.PickerField
import com.fahrnerlabs.nomadtrack.ui.components.RadioOptionPickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.ui.util.labelRes
import com.fahrnerlabs.nomadtrack.ui.util.pickerMillisToLocalDate
import com.fahrnerlabs.nomadtrack.ui.util.toPickerUtcMillis
import com.fahrnerlabs.nomadtrack.viewmodel.GraduationInfo
import com.fahrnerlabs.nomadtrack.viewmodel.PlannedTripEditorViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.PlannedTripInitial
import com.fahrnerlabs.nomadtrack.viewmodel.SaveResult
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.planner_graduate_confirm_ok
import com.fahrnerlabs.nomadtrack.ui.resources.planner_graduate_confirm_body
import com.fahrnerlabs.nomadtrack.ui.resources.planner_graduate_confirm_title
import com.fahrnerlabs.nomadtrack.ui.resources.planner_graduate_button
import com.fahrnerlabs.nomadtrack.ui.resources.planner_graduate_body
import com.fahrnerlabs.nomadtrack.ui.resources.planner_graduate_title
import com.fahrnerlabs.nomadtrack.ui.resources.comp_saving
import com.fahrnerlabs.nomadtrack.ui.resources.planner_add_document
import com.fahrnerlabs.nomadtrack.ui.resources.planner_add_photo
import com.fahrnerlabs.nomadtrack.ui.resources.planner_adding
import com.fahrnerlabs.nomadtrack.ui.resources.planner_back
import com.fahrnerlabs.nomadtrack.ui.resources.planner_country
import com.fahrnerlabs.nomadtrack.ui.resources.planner_country_sheet_title
import com.fahrnerlabs.nomadtrack.ui.resources.planner_delete
import com.fahrnerlabs.nomadtrack.ui.resources.planner_delete_body
import com.fahrnerlabs.nomadtrack.ui.resources.planner_delete_confirm
import com.fahrnerlabs.nomadtrack.ui.resources.planner_delete_title
import com.fahrnerlabs.nomadtrack.ui.resources.planner_editor_title_add
import com.fahrnerlabs.nomadtrack.ui.resources.planner_editor_title_edit
import com.fahrnerlabs.nomadtrack.ui.resources.planner_end
import com.fahrnerlabs.nomadtrack.ui.resources.planner_evidence_empty
import com.fahrnerlabs.nomadtrack.ui.resources.planner_evidence_hint_new
import com.fahrnerlabs.nomadtrack.ui.resources.planner_evidence_kind_title
import com.fahrnerlabs.nomadtrack.ui.resources.planner_evidence_section
import com.fahrnerlabs.nomadtrack.ui.resources.planner_invalid_country
import com.fahrnerlabs.nomadtrack.ui.resources.planner_invalid_dates
import com.fahrnerlabs.nomadtrack.ui.resources.planner_invalid_range
import com.fahrnerlabs.nomadtrack.ui.resources.planner_notes
import com.fahrnerlabs.nomadtrack.ui.resources.planner_notes_placeholder
import com.fahrnerlabs.nomadtrack.ui.resources.planner_pick_country
import com.fahrnerlabs.nomadtrack.ui.resources.planner_pick_date
import com.fahrnerlabs.nomadtrack.ui.resources.planner_save
import com.fahrnerlabs.nomadtrack.ui.resources.planner_section_dates
import com.fahrnerlabs.nomadtrack.ui.resources.planner_section_status
import com.fahrnerlabs.nomadtrack.ui.resources.planner_start
import com.fahrnerlabs.nomadtrack.ui.resources.planner_status_booked
import com.fahrnerlabs.nomadtrack.ui.resources.planner_status_tentative
import com.fahrnerlabs.nomadtrack.ui.resources.planner_wall_note
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannedTripEditorScreen(
    tripId: Long?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: PlannedTripEditorViewModel = koinViewModel(parameters = { parametersOf(tripId) })
    val initial by viewModel.initial.collectAsState()
    val result by viewModel.result.collectAsState()
    val evidence by viewModel.evidence.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val deleted by viewModel.deleted.collectAsState()
    val graduation by viewModel.graduation.collectAsState()

    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showGraduateConfirm by remember { mutableStateOf(false) }
    var pendingEvidence by remember { mutableStateOf<Pair<Uri, EvidenceType>?>(null) }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let { pendingEvidence = it to EvidenceType.LODGING } }
    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { pendingEvidence = it to EvidenceType.LODGING } }

    LaunchedEffect(result) { if (result is SaveResult.Saved) onSaved() }
    LaunchedEffect(deleted) { if (deleted) onBack() }

    Scaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (viewModel.isEditing) {
                            stringResource(Res.string.planner_editor_title_edit)
                        } else {
                            stringResource(Res.string.planner_editor_title_add)
                        },
                    )
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.planner_back))
                    }
                },
                actions = {
                    if (viewModel.isEditing) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Filled.Delete, stringResource(Res.string.planner_delete))
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        val ready = initial
        if (ready == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        EditorForm(
            state = PlannedTripEditorState(
                initial = ready,
                isEditing = viewModel.isEditing,
                saving = result is SaveResult.Saving,
                evidence = evidence,
                evidenceBusy = busy,
                graduation = graduation,
                fileStore = viewModel.fileStore(),
            ),
            actions = PlannedTripEditorActions(
                onGraduate = { showGraduateConfirm = true },
                onSave = viewModel::save,
                onAddPhoto = {
                    photoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onAddDocument = { documentLauncher.launch(arrayOf("application/pdf")) },
                onOpenEvidence = { file -> openEvidence(context, file) },
                onDeleteEvidence = viewModel::removeEvidence,
            ),
            innerPadding = innerPadding,
        )
    }

    if (showDeleteConfirm) {
        ConfirmDangerDialog(
            title = stringResource(Res.string.planner_delete_title),
            body = stringResource(Res.string.planner_delete_body),
            confirmLabel = stringResource(Res.string.planner_delete_confirm),
            onConfirm = {
                showDeleteConfirm = false
                viewModel.delete()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    if (showGraduateConfirm) {
        ConfirmDangerDialog(
            title = stringResource(Res.string.planner_graduate_confirm_title),
            body = stringResource(Res.string.planner_graduate_confirm_body),
            confirmLabel = stringResource(Res.string.planner_graduate_confirm_ok),
            onConfirm = {
                showGraduateConfirm = false
                viewModel.graduateEvidence()
            },
            onDismiss = { showGraduateConfirm = false },
        )
    }

    pendingEvidence?.let { (uri, defaultType) ->
        RadioOptionPickerDialog(
            title = stringResource(Res.string.planner_evidence_kind_title),
            options = EvidenceType.entries,
            initialSelection = defaultType,
            labelOf = { stringResource(it.labelRes()) },
            onDismiss = { pendingEvidence = null },
            onConfirm = { type ->
                viewModel.addEvidence(uri, type)
                pendingEvidence = null
            },
        )
    }
}

private data class PlannedTripEditorState(
    val initial: PlannedTripInitial,
    val isEditing: Boolean,
    val saving: Boolean,
    val evidence: List<PlannedTripEvidence>,
    val evidenceBusy: Boolean,
    val graduation: GraduationInfo?,
    val fileStore: EvidenceFileStore,
)

private data class PlannedTripEditorActions(
    val onGraduate: () -> Unit,
    val onSave: (String, LocalDate, LocalDate, PlannedTripStatus, String) -> Unit,
    val onAddPhoto: () -> Unit,
    val onAddDocument: () -> Unit,
    val onOpenEvidence: (File) -> Unit,
    val onDeleteEvidence: (PlannedTripEvidence) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorForm(
    state: PlannedTripEditorState,
    actions: PlannedTripEditorActions,
    innerPadding: PaddingValues,
) {
    val initial = state.initial
    val isEditing = state.isEditing
    val saving = state.saving
    val evidence = state.evidence
    val evidenceBusy = state.evidenceBusy
    val graduation = state.graduation
    val fileStore = state.fileStore
    val onGraduate = actions.onGraduate
    val onSave = actions.onSave
    val onAddPhoto = actions.onAddPhoto
    val onAddDocument = actions.onAddDocument
    val onOpenEvidence = actions.onOpenEvidence
    val onDeleteEvidence = actions.onDeleteEvidence
    var countryCode by remember { mutableStateOf(initial.countryCode) }
    var startMs by remember { mutableStateOf(initial.startDate?.toPickerUtcMillis()) }
    var endMs by remember { mutableStateOf(initial.endDate?.toPickerUtcMillis()) }
    var status by remember { mutableStateOf(initial.status) }
    var notes by remember { mutableStateOf(initial.notes) }

    var showCountryPicker by remember { mutableStateOf(false) }
    var dateField by remember { mutableStateOf<DateField?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val haptic = LocalHapticFeedback.current

    val invalidCountry = stringResource(Res.string.planner_invalid_country)
    val invalidDates = stringResource(Res.string.planner_invalid_dates)
    val invalidRange = stringResource(Res.string.planner_invalid_range)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        PlannedTripDetailsSection(
            countryCode = countryCode,
            startMs = startMs,
            endMs = endMs,
            onOpenCountry = { showCountryPicker = true },
            onOpenDate = { dateField = it },
        )

        PlannedTripStatusSection(status = status, onStatusChange = { status = it })

        PlannedTripNotesSection(notes = notes, onNotesChange = { notes = it })

        error?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(12.dp))
        }

        PlannedTripSaveButton(
            saving = saving,
            onClick = {
                val start = startMs?.let(::pickerMillisToLocalDate)
                val end = endMs?.let(::pickerMillisToLocalDate)
                error = validatePlannedTrip(
                    countryCode = countryCode,
                    startMs = startMs,
                    endMs = endMs,
                    invalidCountry = invalidCountry,
                    invalidDates = invalidDates,
                    invalidRange = invalidRange,
                )
                if (error == null) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSave(countryCode, start!!, end!!, status, notes)
                }
            },
        )
        Spacer(Modifier.height(24.dp))

        PlannedTripEvidenceSection(
            isEditing = isEditing,
            evidence = evidence,
            evidenceBusy = evidenceBusy,
            graduation = graduation,
            fileStore = fileStore,
            actions = PlannedTripEvidenceActions(
                onGraduate = onGraduate,
                onAddPhoto = onAddPhoto,
                onAddDocument = onAddDocument,
                onOpenEvidence = onOpenEvidence,
                onDeleteEvidence = onDeleteEvidence,
            ),
        )
        Spacer(Modifier.height(24.dp))
    }

    PlannedTripDialogs(
        state = PlannedTripDialogState(
            countryCode = countryCode,
            showCountryPicker = showCountryPicker,
            dateField = dateField,
            startMs = startMs,
            endMs = endMs,
        ),
        actions = PlannedTripDialogActions(
            onCountryPicked = { picked -> picked?.let { countryCode = it } },
            onCountryPickerDismiss = { showCountryPicker = false },
            onDateFieldDismiss = { dateField = null },
            onStartPicked = { ms ->
                startMs = ms
                if (endMs == null || endMs!! < ms) endMs = ms
            },
            onEndPicked = { endMs = it },
        ),
    )
}

private enum class DateField { START, END }

@Composable
private fun PlannedTripDetailsSection(
    countryCode: String,
    startMs: Long?,
    endMs: Long?,
    onOpenCountry: () -> Unit,
    onOpenDate: (DateField) -> Unit,
) {
    PickerField(
        label = stringResource(Res.string.planner_country),
        value = countryCode.takeIf { it.isNotBlank() }?.let { CountryCatalog.nameFor(it) },
        placeholder = stringResource(Res.string.planner_pick_country),
        onClick = onOpenCountry,
        leading = if (countryCode.isNotBlank()) {
            {
                Text(
                    text = countryCodeToFlag(countryCode),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        } else {
            null
        },
    )
    Spacer(Modifier.height(20.dp))

    SectionLabel(stringResource(Res.string.planner_section_dates))
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PickerField(
            label = stringResource(Res.string.planner_start),
            value = startMs?.let { formatFullDate(it) },
            placeholder = stringResource(Res.string.planner_pick_date),
            onClick = { onOpenDate(DateField.START) },
            modifier = Modifier.weight(1f),
        )
        PickerField(
            label = stringResource(Res.string.planner_end),
            value = endMs?.let { formatFullDate(it) },
            placeholder = stringResource(Res.string.planner_pick_date),
            onClick = { onOpenDate(DateField.END) },
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun PlannedTripStatusSection(
    status: PlannedTripStatus,
    onStatusChange: (PlannedTripStatus) -> Unit,
) {
    SectionLabel(stringResource(Res.string.planner_section_status))
    Spacer(Modifier.height(8.dp))
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = status == PlannedTripStatus.TENTATIVE,
            onClick = { onStatusChange(PlannedTripStatus.TENTATIVE) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        ) { Text(stringResource(Res.string.planner_status_tentative)) }
        SegmentedButton(
            selected = status == PlannedTripStatus.BOOKED,
            onClick = { onStatusChange(PlannedTripStatus.BOOKED) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        ) { Text(stringResource(Res.string.planner_status_booked)) }
    }
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun PlannedTripNotesSection(notes: String, onNotesChange: (String) -> Unit) {
    SectionLabel(stringResource(Res.string.planner_notes))
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
        value = notes,
        onValueChange = onNotesChange,
        placeholder = { Text(stringResource(Res.string.planner_notes_placeholder)) },
        modifier = Modifier.fillMaxWidth().height(112.dp),
        minLines = 3,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(Res.string.planner_wall_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun PlannedTripSaveButton(saving: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !saving,
        modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 56.dp),
    ) {
        Text(
            text = if (saving) {
                stringResource(Res.string.comp_saving)
            } else {
                stringResource(Res.string.planner_save)
            },
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

private fun validatePlannedTrip(
    countryCode: String,
    startMs: Long?,
    endMs: Long?,
    invalidCountry: String,
    invalidDates: String,
    invalidRange: String,
): String? {
    val start = startMs?.let(::pickerMillisToLocalDate)
    val end = endMs?.let(::pickerMillisToLocalDate)
    return when {
        countryCode.isBlank() -> invalidCountry
        start == null || end == null -> invalidDates
        end < start -> invalidRange
        else -> null
    }
}

private data class PlannedTripEvidenceActions(
    val onGraduate: () -> Unit,
    val onAddPhoto: () -> Unit,
    val onAddDocument: () -> Unit,
    val onOpenEvidence: (File) -> Unit,
    val onDeleteEvidence: (PlannedTripEvidence) -> Unit,
)

@Composable
private fun PlannedTripEvidenceSection(
    isEditing: Boolean,
    evidence: List<PlannedTripEvidence>,
    evidenceBusy: Boolean,
    graduation: GraduationInfo?,
    fileStore: EvidenceFileStore,
    actions: PlannedTripEvidenceActions,
) {
    val onGraduate = actions.onGraduate
    val onAddPhoto = actions.onAddPhoto
    val onAddDocument = actions.onAddDocument
    val onOpenEvidence = actions.onOpenEvidence
    val onDeleteEvidence = actions.onDeleteEvidence
    // Graduation: once the trip is realized (recorded presence overlaps),
    // offer to move its booking confirmations onto the stay records.
    graduation?.let { info ->
        GraduationCard(evidenceCount = info.evidenceCount, busy = evidenceBusy, onGraduate = onGraduate)
        Spacer(Modifier.height(20.dp))
    }

    // Evidence: booking confirmations. Attach only makes sense once the
    // trip has an id, so it appears only when editing an existing trip.
    SectionLabel(stringResource(Res.string.planner_evidence_section))
    Spacer(Modifier.height(8.dp))
    if (!isEditing) {
        Text(
            text = stringResource(Res.string.planner_evidence_hint_new),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                enabled = !evidenceBusy,
                onClick = onAddPhoto,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    if (evidenceBusy) {
                        stringResource(Res.string.planner_adding)
                    } else {
                        stringResource(Res.string.planner_add_photo)
                    },
                )
            }
            OutlinedButton(
                enabled = !evidenceBusy,
                onClick = onAddDocument,
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(Res.string.planner_add_document)) }
        }
        Spacer(Modifier.height(8.dp))
        if (evidence.isEmpty()) {
            Text(
                text = stringResource(Res.string.planner_evidence_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            evidence.forEach { item ->
                val file = fileStore.fileFor(item.filePath)
                EvidenceRow(
                    typeLabel = stringResource(item.type.labelRes()),
                    createdAt = item.createdAt,
                    file = file,
                    onClick = { onOpenEvidence(file) },
                    onDelete = { onDeleteEvidence(item) },
                )
                HorizontalDivider()
            }
        }
    }
}

private data class PlannedTripDialogState(
    val countryCode: String,
    val showCountryPicker: Boolean,
    val dateField: DateField?,
    val startMs: Long?,
    val endMs: Long?,
)

private data class PlannedTripDialogActions(
    val onCountryPicked: (String?) -> Unit,
    val onCountryPickerDismiss: () -> Unit,
    val onDateFieldDismiss: () -> Unit,
    val onStartPicked: (Long) -> Unit,
    val onEndPicked: (Long) -> Unit,
)

@Composable
private fun PlannedTripDialogs(state: PlannedTripDialogState, actions: PlannedTripDialogActions) {
    val countryCode = state.countryCode
    val showCountryPicker = state.showCountryPicker
    val dateField = state.dateField
    val startMs = state.startMs
    val endMs = state.endMs
    if (showCountryPicker) {
        CountrySearchSheet(
            currentSelection = countryCode.takeIf { it.isNotBlank() },
            title = stringResource(Res.string.planner_country_sheet_title),
            onDismiss = actions.onCountryPickerDismiss,
            onSelect = actions.onCountryPicked,
        )
    }

    dateField?.let { field ->
        // The "To" picker opens on the start date when the end isn't set yet,
        // so a trip's two dates stay anchored together.
        val current = when (field) {
            DateField.START -> startMs
            DateField.END -> endMs ?: startMs
        }
        AppDatePickerDialog(
            initialDate = current?.let(::pickerMillisToLocalDate),
            onDismiss = actions.onDateFieldDismiss,
            onPicked = { picked ->
                val ms = picked.toPickerUtcMillis()
                when (field) {
                    DateField.START -> actions.onStartPicked(ms)
                    DateField.END -> actions.onEndPicked(ms)
                }
                actions.onDateFieldDismiss()
            },
        )
    }
}

@Composable
private fun GraduationCard(evidenceCount: Int, busy: Boolean, onGraduate: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(Res.string.planner_graduate_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = pluralStringResource(Res.plurals.planner_graduate_body, evidenceCount, evidenceCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onGraduate, enabled = !busy) {
                Text(stringResource(Res.string.planner_graduate_button))
            }
        }
    }
}
