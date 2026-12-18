package com.fahrnerlabs.nomadtrack.planner

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.isLoud
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceRow
import com.fahrnerlabs.nomadtrack.evidence.openEvidence
import com.fahrnerlabs.nomadtrack.ui.components.AppDatePickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.ConfirmDangerDialog
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.NomadSegmentedField
import com.fahrnerlabs.nomadtrack.ui.components.NomadTextField
import com.fahrnerlabs.nomadtrack.ui.components.RadioOptionPickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeaderNavigation
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.model.TripEditorPreviewUi
import com.fahrnerlabs.nomadtrack.ui.model.TripEditorSchengenUi
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.labelRes
import com.fahrnerlabs.nomadtrack.ui.util.pickerMillisToLocalDate
import com.fahrnerlabs.nomadtrack.ui.util.toPickerUtcMillis
import com.fahrnerlabs.nomadtrack.viewmodel.GraduationInfo
import com.fahrnerlabs.nomadtrack.viewmodel.PlannedTripEditorViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.PlannedTripInitial
import com.fahrnerlabs.nomadtrack.viewmodel.SaveResult
import java.io.File
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val EditorMidStyle = TextStyle(
    fontSize = 16.sp,
    lineHeight = 21.sp,
    fontWeight = FontWeight.Medium,
)
private val EditorSubStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 17.5.sp,
)
private val EditorBodyStyle = TextStyle(
    fontSize = 14.sp,
    lineHeight = 19.6.sp,
)
private val EditorLabelStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 17.sp,
    fontWeight = FontWeight.Medium,
)
private val EditorFieldValueStyle = TextStyle(
    fontSize = 15.sp,
    lineHeight = 20.sp,
)
private val EditorFooterStyle = TextStyle(
    fontSize = 12.sp,
    lineHeight = 15.6.sp,
)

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
    val preview by viewModel.preview.collectAsState()

    val context = LocalContext.current
    var pendingEvidence by remember { mutableStateOf<Pair<Uri, EvidenceType>?>(null) }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let { pendingEvidence = it to EvidenceType.LODGING } }
    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { pendingEvidence = it to EvidenceType.LODGING } }

    LaunchedEffect(result) { if (result is SaveResult.Saved) onSaved() }
    LaunchedEffect(deleted) { if (deleted) onBack() }

    val ready = initial
    if (ready == null) {
        Box(
            modifier = modifier.fillMaxSize().padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) { CircularProgressIndicator() }
    } else {
        PlannedTripEditorContent(
            state = PlannedTripEditorState(
                initial = ready,
                isEditing = viewModel.isEditing,
                saving = result is SaveResult.Saving,
                errorMessage = (result as? SaveResult.Failed)?.message,
                evidence = evidence,
                evidenceBusy = busy,
                graduation = graduation,
                fileStore = viewModel.fileStore(),
                preview = preview,
            ),
            actions = PlannedTripEditorActions(
                onBack = onBack,
                onDelete = viewModel::delete,
                onGraduate = viewModel::graduateEvidence,
                onSave = viewModel::save,
                onDraftChange = viewModel::updateDraft,
                onAddPhoto = {
                    photoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onAddDocument = { documentLauncher.launch(arrayOf("application/pdf")) },
                onOpenEvidence = { file -> openEvidence(context, file) },
                onDeleteEvidence = viewModel::removeEvidence,
            ),
            modifier = modifier,
            contentPadding = contentPadding,
        )
    }

    pendingEvidence?.let { (uri, defaultType) ->
        RadioOptionPickerDialog(
            title = stringResource(R.string.planner_evidence_kind_title),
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

internal data class PlannedTripEditorState(
    val initial: PlannedTripInitial,
    val isEditing: Boolean,
    val saving: Boolean,
    @StringRes val errorMessage: Int?,
    val evidence: List<PlannedTripEvidence>,
    val evidenceBusy: Boolean,
    val graduation: GraduationInfo?,
    val fileStore: EvidenceFileStore,
    val preview: TripEditorPreviewUi = TripEditorPreviewUi(),
)

internal data class PlannedTripEditorActions(
    val onBack: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onGraduate: () -> Unit = {},
    val onSave: (String, LocalDate, LocalDate, PlannedTripStatus, String) -> Unit,
    val onDraftChange: (String, LocalDate?, LocalDate?) -> Unit = { _, _, _ -> },
    val onAddPhoto: () -> Unit = {},
    val onAddDocument: () -> Unit = {},
    val onOpenEvidence: (File) -> Unit = {},
    val onDeleteEvidence: (PlannedTripEvidence) -> Unit = {},
)

private enum class DateField { START, END }

@Composable
internal fun PlannedTripEditorContent(
    state: PlannedTripEditorState,
    actions: PlannedTripEditorActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val initial = state.initial
    val colors = MaterialTheme.nomadColors
    var countryCode by remember { mutableStateOf(initial.countryCode) }
    var startMs by remember { mutableStateOf(initial.startDate?.toPickerUtcMillis()) }
    var endMs by remember { mutableStateOf(initial.endDate?.toPickerUtcMillis()) }
    var status by remember { mutableStateOf(initial.status) }
    var notes by remember { mutableStateOf(initial.notes) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var dateField by remember { mutableStateOf<DateField?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showGraduateConfirm by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<Int?>(null) }
    val haptic = LocalHapticFeedback.current
    val error = validationError ?: state.errorMessage

    val startDate = startMs?.let(::pickerMillisToLocalDate)
    val endDate = endMs?.let(::pickerMillisToLocalDate)
    LaunchedEffect(countryCode, startMs, endMs) {
        actions.onDraftChange(countryCode, startDate, endDate)
    }

    ScreenScaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = if (state.isEditing) {
                    stringResource(R.string.planner_editor_title_edit)
                } else {
                    stringResource(R.string.planner_editor_title_add)
                },
                onNavigationClick = actions.onBack,
                navigation = ScreenHeaderNavigation.Close,
            )
        },
        bottomBar = {
            TripEditorSaveBar(
                saving = state.saving,
                saveEnabled = !state.saving && !state.preview.draft,
                onClick = {
                    validationError = validatePlannedTrip(
                        countryCode = countryCode,
                        startMs = startMs,
                        endMs = endMs,
                    )
                    if (validationError == null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        actions.onSave(
                            countryCode,
                            startDate!!,
                            endDate!!,
                            status,
                            notes,
                        )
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
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
        ) {
            TripPickerField(
                label = stringResource(R.string.planner_country),
                value = countryCode.takeIf { it.isNotBlank() }?.let { CountryCatalog.nameFor(it) },
                placeholder = stringResource(R.string.planner_pick_country),
                leadingCountryCode = countryCode.takeIf { it.isNotBlank() },
                trailingIcon = NomadIcons.ChevronDown,
                onClick = { showCountryPicker = true },
                modifier = Modifier.testTag("trip_country_field"),
            )
            Spacer(Modifier.height(12.dp))
            TripPickerField(
                label = stringResource(R.string.planner_start),
                value = startDate?.let(::formatTripDate),
                placeholder = stringResource(R.string.planner_pick_date),
                trailingIcon = NomadIcons.CalendarDays,
                onClick = { dateField = DateField.START },
                modifier = Modifier.testTag("trip_start_field"),
            )
            Spacer(Modifier.height(12.dp))
            TripPickerField(
                label = stringResource(R.string.planner_end),
                value = endDate?.let(::formatTripDate),
                placeholder = stringResource(R.string.planner_pick_date),
                trailingIcon = NomadIcons.CalendarDays,
                onClick = { dateField = DateField.END },
                modifier = Modifier.testTag("trip_end_field"),
            )
            if (startDate != null && endDate != null && endDate >= startDate) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.planner_trip_length,
                        startDate.daysUntilInclusive(endDate),
                        startDate.daysUntilInclusive(endDate),
                    ),
                    style = EditorBodyStyle,
                    color = colors.muted,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            TripSectionLabel(
                text = stringResource(R.string.planner_section_if_save),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.planner_section_live_note),
                style = EditorFooterStyle,
                color = colors.muted,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(12.dp))
            TripEditorPreviewSection(
                preview = state.preview,
                countryName = countryCode.takeIf { it.isNotBlank() }?.let { CountryCatalog.nameFor(it) }.orEmpty(),
                fallbackEndDate = endDate,
            )
            TripEditorError(error)
            Spacer(Modifier.height(16.dp))
            TripStatusAndNotesFields(
                status = status,
                onStatusChange = { status = it },
                notes = notes,
                onNotesChange = { notes = it },
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.planner_wall_note),
                style = EditorFooterStyle,
                color = colors.muted,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            if (state.isEditing) {
                Spacer(Modifier.height(24.dp))
                PlannedTripEvidenceSection(
                    state = state,
                    onGraduate = { showGraduateConfirm = true },
                    onAddPhoto = actions.onAddPhoto,
                    onAddDocument = actions.onAddDocument,
                    onOpenEvidence = actions.onOpenEvidence,
                    onDeleteEvidence = actions.onDeleteEvidence,
                )
                Spacer(Modifier.height(24.dp))
                NomadButton(
                    text = stringResource(R.string.planner_delete_trip),
                    onClick = { showDeleteConfirm = true },
                    style = NomadButtonStyle.Quiet,
                    danger = true,
                    block = true,
                    leadingIcon = {
                        NomadIcon(NomadIcons.Trash2, contentDescription = null, size = 18.dp)
                    },
                    modifier = Modifier.testTag("trip_delete_button"),
                )
            }
        }
    }

    TripCountryDialog(
        countryCode = countryCode,
        visible = showCountryPicker,
        onDismiss = { showCountryPicker = false },
        onPicked = { picked -> picked?.let { countryCode = it } },
    )
    TripDateDialog(
        dateField = dateField,
        startMs = startMs,
        endMs = endMs,
        onDismiss = { dateField = null },
        onStartPicked = { ms ->
            startMs = ms
            if (endMs == null || endMs!! < ms) endMs = ms
        },
        onEndPicked = { endMs = it },
    )
    TripConfirmDialogs(
        showDeleteConfirm = showDeleteConfirm,
        showGraduateConfirm = showGraduateConfirm,
        onDeleteConfirm = {
            showDeleteConfirm = false
            actions.onDelete()
        },
        onDeleteDismiss = { showDeleteConfirm = false },
        onGraduateConfirm = {
            showGraduateConfirm = false
            actions.onGraduate()
        },
        onGraduateDismiss = { showGraduateConfirm = false },
    )
}

@Composable
private fun TripEditorError(@StringRes errorRes: Int?) {
    val message = errorRes ?: return
    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(message),
        color = MaterialTheme.nomadColors.danger,
        style = EditorBodyStyle,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun TripStatusAndNotesFields(
    status: PlannedTripStatus,
    onStatusChange: (PlannedTripStatus) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
) {
    NomadSegmentedField(
        label = stringResource(R.string.planner_section_status),
        options = PlannedTripStatus.entries,
        selected = status,
        onSelect = onStatusChange,
        optionLabel = { option ->
            stringResource(
                when (option) {
                    PlannedTripStatus.TENTATIVE -> R.string.planner_status_tentative
                    PlannedTripStatus.BOOKED -> R.string.planner_status_booked
                },
            )
        },
    )
    Spacer(Modifier.height(16.dp))
    NomadTextField(
        label = stringResource(R.string.planner_notes),
        value = notes,
        onValueChange = onNotesChange,
        placeholder = stringResource(R.string.planner_notes_placeholder),
        minLines = 3,
    )
}

@Composable
private fun TripEditorSaveBar(
    saving: Boolean,
    saveEnabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    Surface(color = colors.page) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
        ) {
            NomadButton(
                text = if (saving) {
                    stringResource(R.string.comp_saving)
                } else {
                    stringResource(R.string.planner_save)
                },
                onClick = onClick,
                enabled = saveEnabled,
                loading = saving,
                block = true,
                modifier = Modifier.testTag("trip_save_button"),
            )
        }
    }
}

@Composable
private fun TripCountryDialog(
    countryCode: String,
    visible: Boolean,
    onDismiss: () -> Unit,
    onPicked: (String?) -> Unit,
) {
    if (!visible) return
    CountrySearchSheet(
        currentSelection = countryCode.takeIf { it.isNotBlank() },
        title = stringResource(R.string.planner_country_sheet_title),
        onDismiss = onDismiss,
        onSelect = onPicked,
    )
}

@Composable
private fun TripDateDialog(
    dateField: DateField?,
    startMs: Long?,
    endMs: Long?,
    onDismiss: () -> Unit,
    onStartPicked: (Long) -> Unit,
    onEndPicked: (Long) -> Unit,
) {
    val field = dateField ?: return
    val current = when (field) {
        DateField.START -> startMs
        DateField.END -> endMs ?: startMs
    }
    AppDatePickerDialog(
        initialDate = current?.let(::pickerMillisToLocalDate),
        onDismiss = onDismiss,
        onPicked = { picked ->
            val ms = picked.toPickerUtcMillis()
            when (field) {
                DateField.START -> onStartPicked(ms)
                DateField.END -> onEndPicked(ms)
            }
            onDismiss()
        },
    )
}

@Composable
private fun TripConfirmDialogs(
    showDeleteConfirm: Boolean,
    showGraduateConfirm: Boolean,
    onDeleteConfirm: () -> Unit,
    onDeleteDismiss: () -> Unit,
    onGraduateConfirm: () -> Unit,
    onGraduateDismiss: () -> Unit,
) {
    if (showDeleteConfirm) {
        ConfirmDangerDialog(
            title = stringResource(R.string.planner_delete_title),
            body = stringResource(R.string.planner_delete_body),
            confirmLabel = stringResource(R.string.planner_delete_confirm),
            onConfirm = onDeleteConfirm,
            onDismiss = onDeleteDismiss,
        )
    }
    if (showGraduateConfirm) {
        ConfirmDangerDialog(
            title = stringResource(R.string.planner_graduate_confirm_title),
            body = stringResource(R.string.planner_graduate_confirm_body),
            confirmLabel = stringResource(R.string.planner_graduate_confirm_ok),
            onConfirm = onGraduateConfirm,
            onDismiss = onGraduateDismiss,
        )
    }
}

@Composable
private fun TripPickerField(
    label: String,
    value: String?,
    placeholder: String,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingCountryCode: String? = null,
) {
    val colors = MaterialTheme.nomadColors
    Column(modifier = modifier) {
        Text(
            text = label,
            style = EditorLabelStyle,
            color = colors.muted,
        )
        Spacer(Modifier.height(6.dp))
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(12.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.muted),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                leadingCountryCode?.let { code ->
                    CountryBadge(countryCode = code, size = 40.dp)
                }
                Text(
                    text = value ?: placeholder,
                    style = EditorFieldValueStyle,
                    color = if (value == null) colors.muted else colors.ink,
                    modifier = Modifier.weight(1f),
                )
                NomadIcon(
                    icon = trailingIcon,
                    contentDescription = null,
                    tint = colors.muted,
                    size = 20.dp,
                )
            }
        }
    }
}

@Composable
private fun TripEditorPreviewSection(
    preview: TripEditorPreviewUi,
    countryName: String,
    fallbackEndDate: LocalDate?,
) {
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (preview.draft) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.line),
            ) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    TripLevelLine(
                        level = StatusLevel.NORMAL,
                        text = stringResource(R.string.planner_editor_draft_hint),
                        iconOverride = NomadIcons.Info,
                    )
                }
            }
            return@Column
        }
        if (preview.noRecordedDays) {
            TripInfoNotice(
                title = stringResource(R.string.planner_editor_no_data_title),
                body = stringResource(R.string.planner_editor_no_data_body),
            )
            TripEditorCard {
                TripEditorLengthRow(lengthDays = preview.lengthDays.orZero())
                HorizontalDivider(color = colors.line)
                TripEditorConflictsRow(
                    overlaps = preview.overlaps,
                    countryName = countryName,
                )
            }
            return@Column
        }
        val schengen = preview.schengen
        if (schengen != null && schengen.level.isLoud) {
            EditorSchengenLoudCard(
                schengen = schengen,
                preview = preview,
                fallbackEndDate = fallbackEndDate,
            )
        }
        TripEditorCard {
            if (schengen != null && !schengen.level.isLoud) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.planner_editor_schengen_title),
                        style = EditorMidStyle,
                        color = colors.ink,
                    )
                    TripLevelLine(
                        level = StatusLevel.NORMAL,
                        text = stringResource(
                            R.string.planner_editor_schengen_line,
                            schengen.projectedDays,
                            schengen.limit,
                            schengen.daysLeft.coerceAtLeast(0),
                        ),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    TripProgressTrack(
                        progress = schengen.projectedDays.toFloat() / schengen.limit.toFloat(),
                        fillColor = colors.muted,
                        trackColor = colors.track,
                        markerColor = colors.muted,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                HorizontalDivider(color = colors.line)
            }
            preview.residency?.let { residency ->
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                R.string.planner_editor_183_title,
                                residency.countryName,
                                residency.taxYearStartYear,
                            ),
                            style = EditorMidStyle,
                            color = colors.ink,
                        )
                        Text(
                            text = stringResource(R.string.planner_editor_183_sub, residency.countryName),
                            style = EditorSubStyle,
                            color = colors.muted,
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.planner_editor_183_value,
                            residency.projectedDays,
                            residency.threshold,
                        ),
                        style = EditorBodyStyle.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.ink,
                    )
                }
                HorizontalDivider(color = colors.line)
            }
            TripEditorConflictsRow(
                overlaps = preview.overlaps,
                countryName = countryName,
            )
        }
    }
}

private fun Int?.orZero(): Int = this ?: 0

@Composable
private fun TripEditorCard(content: @Composable () -> Unit) {
    val colors = MaterialTheme.nomadColors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.line),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            content()
        }
    }
}

@Composable
private fun TripEditorLengthRow(lengthDays: Int) {
    val colors = MaterialTheme.nomadColors
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.planner_editor_length),
            style = EditorMidStyle,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = pluralStringResource(R.plurals.planner_trip_length, lengthDays, lengthDays),
            style = EditorBodyStyle.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
    }
}

@Composable
private fun TripEditorConflictsRow(
    overlaps: List<com.fahrnerlabs.nomadtrack.ui.model.TripOverlapUi>,
    countryName: String,
) {
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp),
    ) {
        Text(
            text = stringResource(R.string.planner_editor_conflicts),
            style = EditorMidStyle,
            color = colors.ink,
        )
        Spacer(Modifier.height(4.dp))
        if (overlaps.isEmpty()) {
            TripLevelLine(
                level = StatusLevel.GOOD,
                text = stringResource(R.string.planner_no_overlap),
                modifier = Modifier.padding(top = 4.dp),
            )
        } else {
            overlaps.forEachIndexed { index, overlap ->
                TripLevelLine(
                    level = StatusLevel.NORMAL,
                    text = overlapLineText(overlap, countryName, inEditor = true),
                    modifier = Modifier.padding(top = if (index == 0) 4.dp else 8.dp),
                    iconOverride = NomadIcons.Layers,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.planner_overlap_note),
                style = EditorSubStyle,
                color = colors.muted,
            )
        }
    }
}

@Composable
private fun EditorSchengenLoudCard(
    schengen: TripEditorSchengenUi,
    preview: TripEditorPreviewUi,
    fallbackEndDate: LocalDate?,
) {
    val colors = MaterialTheme.nomadColors
    val danger = schengen.level == StatusLevel.DANGER
    val container = if (danger) colors.dangerLoudFill else colors.warningLoudFill
    val statusColor = if (danger) colors.danger else colors.warning
    val big = if (schengen.daysOver > 0) schengen.daysOver else schengen.daysLeft.coerceAtLeast(0)
    val unit = if (schengen.daysOver > 0) {
        pluralStringResource(R.plurals.planner_loud_days_over_unit, schengen.daysOver, schengen.daysOver)
    } else {
        pluralStringResource(R.plurals.planner_loud_days_left_unit, big, big)
    }
    val supporting = if (schengen.daysOver > 0) {
        val date = schengen.breachDate ?: fallbackEndDate
        if (date != null) {
            stringResource(
                R.string.planner_editor_schengen_over_sub,
                schengen.limit,
                formatTripDate(date),
            )
        } else {
            stringResource(R.string.planner_editor_schengen_warn_sub_no_other, schengen.projectedDays, schengen.limit)
        }
    } else {
        val other = preview.otherNonSchengenTripName
        if (other != null) {
            stringResource(
                R.string.planner_editor_schengen_warn_sub,
                schengen.projectedDays,
                schengen.limit,
                other,
            )
        } else {
            stringResource(
                R.string.planner_editor_schengen_warn_sub_no_other,
                schengen.projectedDays,
                schengen.limit,
            )
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = container,
        contentColor = colors.ink,
    ) {
        Column(modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 16.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NomadIcon(
                    icon = if (danger) NomadIcons.StatusDanger else NomadIcons.StatusWarn,
                    contentDescription = null,
                    tint = statusColor,
                    size = 22.dp,
                )
                Text(
                    text = stringResource(R.string.planner_editor_schengen_loud_title),
                    style = EditorBodyStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = statusColor,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = big.toString(),
                    style = TextStyle(
                        fontSize = 34.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.4).sp,
                    ),
                    color = colors.ink,
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    text = unit,
                    style = TextStyle(fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
                    color = colors.supportingOnLoudFill,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            TripProgressTrack(
                progress = schengen.projectedDays.toFloat() / schengen.limit.toFloat(),
                fillColor = statusColor,
                trackColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.2f),
                markerColor = colors.supportingOnLoudFill,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = supporting,
                style = EditorBodyStyle,
                color = colors.supportingOnLoudFill,
            )
        }
    }
}

@Composable
private fun PlannedTripEvidenceSection(
    state: PlannedTripEditorState,
    onGraduate: () -> Unit,
    onAddPhoto: () -> Unit,
    onAddDocument: () -> Unit,
    onOpenEvidence: (File) -> Unit,
    onDeleteEvidence: (PlannedTripEvidence) -> Unit,
) {
    state.graduation?.let { info ->
        GraduationCard(evidenceCount = info.evidenceCount, busy = state.evidenceBusy, onGraduate = onGraduate)
        Spacer(Modifier.height(20.dp))
    }
    SectionLabel(stringResource(R.string.planner_evidence_section))
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        NomadButton(
            text = if (state.evidenceBusy) {
                stringResource(R.string.planner_adding)
            } else {
                stringResource(R.string.planner_add_photo)
            },
            enabled = !state.evidenceBusy,
            loading = state.evidenceBusy,
            onClick = onAddPhoto,
            modifier = Modifier.weight(1f),
            style = NomadButtonStyle.Secondary,
            leadingIcon = {
                NomadIcon(NomadIcons.Camera, contentDescription = null, size = 18.dp)
            },
        )
        NomadButton(
            text = stringResource(R.string.planner_add_document),
            enabled = !state.evidenceBusy,
            onClick = onAddDocument,
            modifier = Modifier.weight(1f),
            style = NomadButtonStyle.Secondary,
            leadingIcon = {
                NomadIcon(NomadIcons.FileText, contentDescription = null, size = 18.dp)
            },
        )
    }
    Spacer(Modifier.height(8.dp))
    if (state.evidence.isEmpty()) {
        Text(
            text = stringResource(R.string.planner_evidence_empty),
            style = EditorBodyStyle,
            color = MaterialTheme.nomadColors.muted,
        )
    } else {
        state.evidence.forEach { item ->
            val file = state.fileStore.fileFor(item.filePath)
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

@Composable
private fun GraduationCard(evidenceCount: Int, busy: Boolean, onGraduate: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.planner_graduate_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = pluralStringResource(R.plurals.planner_graduate_body, evidenceCount, evidenceCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.height(12.dp))
            NomadButton(
                text = stringResource(R.string.planner_graduate_button),
                onClick = onGraduate,
                enabled = !busy,
                style = NomadButtonStyle.Secondary,
                leadingIcon = {
                    NomadIcon(NomadIcons.Archive, contentDescription = null, size = 18.dp)
                },
            )
        }
    }
}

@StringRes
private fun validatePlannedTrip(
    countryCode: String,
    startMs: Long?,
    endMs: Long?,
): Int? {
    val start = startMs?.let(::pickerMillisToLocalDate)
    val end = endMs?.let(::pickerMillisToLocalDate)
    return when {
        countryCode.isBlank() -> R.string.planner_invalid_country
        start == null || end == null -> R.string.planner_invalid_dates
        end < start -> R.string.planner_invalid_range
        else -> null
    }
}

private fun LocalDate.daysUntilInclusive(end: LocalDate): Int =
    (end.toEpochDays() - toEpochDays()).toInt() + 1
