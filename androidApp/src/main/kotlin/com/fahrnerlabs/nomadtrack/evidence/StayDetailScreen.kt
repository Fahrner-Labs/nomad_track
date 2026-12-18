package com.fahrnerlabs.nomadtrack.evidence

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.DayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.usecase.inclusiveStayDays
import com.fahrnerlabs.nomadtrack.ui.components.AppDateInstantPickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.AppDatePickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.AppDateRangePickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.ConfirmDangerDialog
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadgeDefaults
import com.fahrnerlabs.nomadtrack.ui.components.IconTile
import com.fahrnerlabs.nomadtrack.ui.components.bandLabel
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.NomadDialog
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.NoVisaCard
import com.fahrnerlabs.nomadtrack.ui.components.RadioOptionPickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeaderAction
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeaderNavigation
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import com.fahrnerlabs.nomadtrack.ui.components.StayForm
import com.fahrnerlabs.nomadtrack.ui.components.StayFormActions
import com.fahrnerlabs.nomadtrack.ui.components.StayFormController
import com.fahrnerlabs.nomadtrack.ui.components.StayFormState
import com.fahrnerlabs.nomadtrack.ui.components.exclusiveBoundsSelectable
import com.fahrnerlabs.nomadtrack.ui.screens.KitSectionLabel
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatDateRange
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.ui.util.isDateRangeType
import com.fahrnerlabs.nomadtrack.ui.util.labelRes
import com.fahrnerlabs.nomadtrack.ui.util.noVisaNeededLabel
import com.fahrnerlabs.nomadtrack.ui.util.toPickerUtcMillis
import com.fahrnerlabs.nomadtrack.ui.util.visaTitleLabel
import com.fahrnerlabs.nomadtrack.viewmodel.MergeCandidates
import com.fahrnerlabs.nomadtrack.viewmodel.StayDetailState
import com.fahrnerlabs.nomadtrack.viewmodel.StayDetailViewModel
import java.io.File
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val FactLabelStyle = TextStyle(
    fontSize = 12.sp,
    lineHeight = 15.6.sp,
)

private val FactValueStyle = TextStyle(
    fontSize = 15.sp,
    lineHeight = 20.sp,
    fontWeight = FontWeight.SemiBold,
)

private val StatusLineStyle = TextStyle(
    fontSize = 14.sp,
    lineHeight = 18.2.sp,
    fontWeight = FontWeight.SemiBold,
)

private val SupportingStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 17.5.sp,
)

/** The callbacks the stay detail content needs from its route wrapper. */
data class StayDetailActions(
    val onBack: () -> Unit = {},
    val onEditStart: () -> Unit = {},
    val onCountryClick: (String) -> Unit = {},
    val onVisaClick: (Long) -> Unit = {},
    val onAddVisaClick: (String) -> Unit = {},
    val onSplit: () -> Unit = {},
    val onAddPhoto: () -> Unit = {},
    val onAddDocument: () -> Unit = {},
    val onOpenEvidence: (Evidence) -> Unit = {},
    val onDeleteEvidence: (Evidence) -> Unit = {},
    val onDelete: () -> Unit = {},
    val onConfirmMerge: (Long) -> Unit = {},
    val onCrossingPhoto: (Long) -> Unit = {},
    val onCrossingDocument: (Long) -> Unit = {},
    val onUpdateCrossingDates: (crossingId: Long, departureAt: Instant, arrivalAt: Instant) -> Unit =
        { _, _, _ -> },
)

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

    var attachTarget by remember { mutableStateOf<AttachTarget>(AttachTarget.Stay) }
    var pendingEvidence by remember { mutableStateOf<Pair<Uri, EvidenceType>?>(null) }
    var pendingDateForAttach by remember { mutableStateOf<Pair<Uri, EvidenceType>?>(null) }
    var pendingCrossingAttach by remember { mutableStateOf<Triple<Long, Uri, EvidenceType>?>(null) }
    var isEditing by remember { mutableStateOf(false) }
    var editError by remember { mutableStateOf<String?>(null) }
    var showSplitPicker by remember { mutableStateOf(false) }
    val saveFailedMessage = stringResource(R.string.staydetail_save_failed)
    val fileStore = viewModel.fileStore()

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        when (val target = attachTarget) {
            AttachTarget.Stay -> pendingEvidence = uri to EvidenceType.VISUAL
            is AttachTarget.Crossing -> pendingCrossingAttach =
                Triple(target.crossingId, uri, EvidenceType.VISUAL)
        }
    }
    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        when (val target = attachTarget) {
            AttachTarget.Stay -> pendingEvidence = uri to EvidenceType.OTHER
            is AttachTarget.Crossing -> pendingCrossingAttach =
                Triple(target.crossingId, uri, EvidenceType.OTHER)
        }
    }

    val current = state
    if (isEditing && current != null) {
        StayEditContent(
            stay = current.stay,
            busy = busy,
            submitError = editError,
            onClose = {
                isEditing = false
                editError = null
            },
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
                        editError = result.exceptionOrNull()?.message ?: saveFailedMessage
                    }
                }
            },
            contentPadding = contentPadding,
            modifier = modifier,
        )
    } else {
        StayDetailContent(
            state = current,
            busy = busy,
            citizenships = citizenships,
            actions = StayDetailActions(
                onBack = onBack,
                onEditStart = {
                    editError = null
                    isEditing = true
                },
                onCountryClick = onCountryClick,
                onVisaClick = onVisaClick,
                onAddVisaClick = onAddVisaClick,
                onSplit = { showSplitPicker = true },
                onAddPhoto = {
                    attachTarget = AttachTarget.Stay
                    photoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onAddDocument = {
                    attachTarget = AttachTarget.Stay
                    documentLauncher.launch(arrayOf("application/pdf"))
                },
                onOpenEvidence = { evidence ->
                    openEvidence(context, fileStore.fileFor(evidence.filePath))
                },
                onDeleteEvidence = viewModel::removeEvidence,
                onDelete = {
                    viewModel.deleteStay { result -> if (result.isSuccess) onBack() }
                },
                onConfirmMerge = { otherStayId ->
                    viewModel.mergeWith(otherStayId) { result -> if (result.isSuccess) onBack() }
                },
                onCrossingPhoto = { crossingId ->
                    attachTarget = AttachTarget.Crossing(crossingId)
                    photoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onCrossingDocument = { crossingId ->
                    attachTarget = AttachTarget.Crossing(crossingId)
                    documentLauncher.launch(arrayOf("application/pdf"))
                },
                onUpdateCrossingDates = viewModel::updateCrossingDates,
            ),
            fileFor = { evidence -> fileStore.fileFor(evidence.filePath) },
            contentPadding = contentPadding,
            modifier = modifier,
        )
    }

    EvidenceKindDialog(
        pending = pendingEvidence,
        onDismiss = { pendingEvidence = null },
    ) { uri, type ->
        pendingDateForAttach = uri to type
        pendingEvidence = null
    }

    CrossingKindDialog(
        pending = pendingCrossingAttach,
        onDismiss = { pendingCrossingAttach = null },
    ) { crossingId, uri, type ->
        viewModel.addCrossingEvidence(crossingId, uri, type)
        pendingCrossingAttach = null
        attachTarget = AttachTarget.Stay
    }

    EvidenceDateDialog(
        pending = pendingDateForAttach,
        onDismiss = { pendingDateForAttach = null },
    ) { uri, type, start, end ->
        viewModel.addEvidence(uri, type, startDate = start, endDate = end)
        pendingDateForAttach = null
    }

    if (showSplitPicker) {
        SplitStayDateDialog(
            stay = current?.stay,
            onDismiss = { showSplitPicker = false },
            onPicked = { picked ->
                viewModel.splitStay(picked) { showSplitPicker = false }
            },
        )
    }
}

@Composable
private fun EvidenceKindDialog(
    pending: Pair<Uri, EvidenceType>?,
    onDismiss: () -> Unit,
    onPicked: (Uri, EvidenceType) -> Unit,
) {
    pending?.let { (uri, defaultType) ->
        RadioOptionPickerDialog(
            title = stringResource(R.string.staydetail_evidence_kind_title),
            options = EvidenceType.entries,
            initialSelection = defaultType,
            labelOf = { stringResource(it.labelRes()) },
            onDismiss = onDismiss,
            onConfirm = { type -> onPicked(uri, type) },
        )
    }
}

@Composable
private fun CrossingKindDialog(
    pending: Triple<Long, Uri, EvidenceType>?,
    onDismiss: () -> Unit,
    onPicked: (Long, Uri, EvidenceType) -> Unit,
) {
    pending?.let { (crossingId, uri, defaultType) ->
        RadioOptionPickerDialog(
            title = stringResource(R.string.staydetail_evidence_kind_title),
            options = EvidenceType.entries,
            initialSelection = defaultType,
            labelOf = { stringResource(it.labelRes()) },
            onDismiss = onDismiss,
            onConfirm = { type -> onPicked(crossingId, uri, type) },
        )
    }
}

@Composable
private fun EvidenceDateDialog(
    pending: Pair<Uri, EvidenceType>?,
    onDismiss: () -> Unit,
    onAdd: (Uri, EvidenceType, LocalDate?, LocalDate?) -> Unit,
) {
    pending?.let { (uri, type) ->
        val today = remember {
            Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        }
        if (type.isDateRangeType()) {
            AppDateRangePickerDialog(
                initialStart = null,
                initialEnd = null,
                title = stringResource(R.string.staydetail_evidence_range_title),
                confirmLabel = stringResource(R.string.staydetail_set_range),
                onDismiss = onDismiss,
                onSkip = { onAdd(uri, type, null, null) },
                onPicked = { start, end -> onAdd(uri, type, start, end) },
            )
        } else {
            AppDatePickerDialog(
                initialDate = today,
                title = stringResource(R.string.staydetail_evidence_date_title),
                confirmLabel = stringResource(R.string.staydetail_set_date),
                onDismiss = onDismiss,
                onSkip = { onAdd(uri, type, null, null) },
                onPicked = { date -> onAdd(uri, type, date, null) },
            )
        }
    }
}

@Composable
private fun SplitStayDateDialog(
    stay: CountryStay?,
    onDismiss: () -> Unit,
    onPicked: (Instant) -> Unit,
) {
    if (stay == null) {
        onDismiss()
        return
    }
    val tz = TimeZone.currentSystemDefault()
    val entryDayMs = stay.entryAt.toLocalDateTime(tz).date.toPickerUtcMillis()
    val effectiveExit = stay.exitAt ?: Clock.System.now()
    val exitDayMs = effectiveExit.toLocalDateTime(tz).date.toPickerUtcMillis()
    val midpointMs = (entryDayMs + exitDayMs) / 2
    AppDateInstantPickerDialog(
        initial = Instant.fromEpochMilliseconds(midpointMs),
        tz = tz,
        onDismiss = onDismiss,
        onPicked = onPicked,
        selectableDates = exclusiveBoundsSelectable(entryDayMs, exitDayMs),
    )
}

@Composable
@Suppress("LongParameterList")
internal fun StayDetailContent(
    state: StayDetailState?,
    busy: Boolean,
    actions: StayDetailActions,
    fileFor: (Evidence) -> File,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    citizenships: Set<String> = emptySet(),
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val current = state
    ScreenScaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = stringResource(R.string.staydetail_title),
                subtitle = current?.let { CountryCatalog.nameFor(it.stay.countryCode) },
                onNavigationClick = actions.onBack,
                actions = if (current != null) {
                    listOf(
                        ScreenHeaderAction(
                            icon = NomadIcons.Pencil,
                            contentDescription = stringResource(R.string.staydetail_action_edit),
                            onClick = actions.onEditStart,
                        ),
                    )
                } else {
                    emptyList()
                },
                overflowActions = if (current != null) {
                    listOf(
                        ScreenHeaderAction(
                            icon = NomadIcons.Split,
                            contentDescription = stringResource(R.string.staydetail_action_split),
                            onClick = actions.onSplit,
                        ),
                    )
                } else {
                    emptyList()
                },
            )
        },
    ) { innerPadding ->
        if (current == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            return@ScreenScaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("stay_detail_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "status") {
                StayStatusBlock(
                    stay = current.stay,
                    confidence = current.derivedConfidence,
                    days = current.dayConfidences,
                )
            }
            item(key = "details") {
                StayDetailsSection(
                    stay = current.stay,
                    onCountryClick = actions.onCountryClick,
                )
            }
            if (current.entryCrossing != null) {
                item(key = "crossings") {
                    CrossingsSection(
                        entryCrossing = current.entryCrossing,
                        exitCrossing = current.exitCrossing,
                        entryEvidence = current.entryCrossingEvidence,
                        exitEvidence = current.exitCrossingEvidence,
                        onPickPhotoForEntry = {
                            actions.onCrossingPhoto(current.entryCrossing.id)
                        },
                        onPickDocForEntry = {
                            actions.onCrossingDocument(current.entryCrossing.id)
                        },
                        onPickPhotoForExit = {
                            current.exitCrossing?.id?.let(actions.onCrossingPhoto)
                        },
                        onPickDocForExit = {
                            current.exitCrossing?.id?.let(actions.onCrossingDocument)
                        },
                        onOpenEvidence = actions.onOpenEvidence,
                        onRemoveEvidence = actions.onDeleteEvidence,
                        onUpdateCrossingDates = actions.onUpdateCrossingDates,
                    )
                }
            }
            if (current.dayConfidences.isNotEmpty()) {
                item(key = "daybyday") {
                    DayByDayEvidenceSection(days = current.dayConfidences)
                }
            }
            item(key = "visas") {
                VisaSection(
                    stayCountryCode = current.stay.countryCode,
                    applicableVisas = current.applicableVisas,
                    onVisaClick = actions.onVisaClick,
                    onAddVisaClick = actions.onAddVisaClick,
                    noVisaNeeded = noVisaNeededLabel(
                        current.stay.countryCode,
                        citizenships,
                    ),
                )
            }
            if (current.mergeCandidates.previous != null ||
                current.mergeCandidates.next != null
            ) {
                item(key = "merge") {
                    MergeSection(
                        candidates = current.mergeCandidates,
                        busy = busy,
                        onConfirmMerge = actions.onConfirmMerge,
                    )
                }
            }
            item(key = "evidence") {
                StayEvidenceSection(
                    evidence = current.evidence,
                    busy = busy,
                    fileFor = fileFor,
                    onAddPhoto = actions.onAddPhoto,
                    onAddDocument = actions.onAddDocument,
                    onOpenEvidence = actions.onOpenEvidence,
                    onDeleteEvidence = actions.onDeleteEvidence,
                )
            }
            item(key = "delete") {
                NomadButton(
                    text = stringResource(R.string.staydetail_delete_stay),
                    onClick = { showDeleteConfirm = true },
                    style = NomadButtonStyle.Quiet,
                    danger = true,
                    block = true,
                    leadingIcon = {
                        NomadIcon(icon = NomadIcons.Trash2, contentDescription = null, size = 18.dp)
                    },
                    modifier = Modifier.padding(top = 8.dp).testTag("stay_delete_button"),
                )
            }
        }
    }

    if (showDeleteConfirm && current != null) {
        val count = current.evidence.size
        ConfirmDangerDialog(
            title = stringResource(R.string.staydetail_delete_title),
            body = pluralStringResource(R.plurals.staydetail_delete_body, count, count),
            confirmLabel = stringResource(R.string.staydetail_delete_stay),
            confirmEnabled = !busy,
            onConfirm = {
                showDeleteConfirm = false
                actions.onDelete()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun StayStatusBlock(
    stay: CountryStay,
    confidence: StayConfidence,
    days: List<DayConfidence>,
) {
    val colors = MaterialTheme.nomadColors
    val levelColor: Color
    val mark: ImageVector
    val ratio: Float
    when (confidence) {
        StayConfidence.VERIFIED, StayConfidence.HIGH -> {
            levelColor = colors.good
            mark = NomadIcons.StatusGood
            ratio = if (days.isEmpty()) 1f else days.map { it.score }.average().toFloat()
        }
        StayConfidence.MEDIUM -> {
            levelColor = colors.muted
            mark = NomadIcons.Info
            ratio = if (days.isEmpty()) 0.6f else days.map { it.score }.average().toFloat()
        }
        StayConfidence.LOW -> {
            levelColor = colors.warning
            mark = NomadIcons.StatusWarn
            ratio = if (days.isEmpty()) 0.25f else days.map { it.score }.average().toFloat()
        }
    }
    val zone = TimeZone.currentSystemDefault()
    val entry = formatFullDate(stay.entryAt.toEpochMilliseconds(), zone)
    val stayDays = inclusiveStayDays(stay, Clock.System.now())
    val daysLabel = pluralStringResource(R.plurals.stays_days, stayDays, stayDays)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        contentColor = colors.ink,
        border = BorderStroke(1.dp, colors.line),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NomadIcon(
                    icon = mark,
                    contentDescription = null,
                    tint = levelColor,
                    size = 18.dp,
                    modifier = Modifier.padding(top = 1.dp),
                )
                Text(
                    text = stringResource(R.string.stays_confidence, confidence.bandLabel()),
                    style = StatusLineStyle,
                    color = levelColor,
                )
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.track),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio.coerceIn(0f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(levelColor),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(
                    R.string.staydetail_status_supporting,
                    entry,
                    daysLabel,
                ),
                style = SupportingStyle,
                color = colors.muted,
            )
        }
    }
}

@Composable
private fun StayDetailsSection(
    stay: CountryStay,
    onCountryClick: (String) -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    val zone = TimeZone.currentSystemDefault()
    val stayDays = inclusiveStayDays(stay, Clock.System.now())
    val daysLabel = pluralStringResource(R.plurals.stays_days, stayDays, stayDays)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        KitSectionLabel(text = stringResource(R.string.staydetail_details))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.card,
            contentColor = colors.ink,
            border = BorderStroke(1.dp, colors.line),
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                StayFactRow(
                    leading = {
                        CountryBadge(
                            countryCode = stay.countryCode,
                            size = CountryBadgeDefaults.rowSize,
                        )
                    },
                    label = stringResource(R.string.staydetail_field_country),
                    value = CountryCatalog.nameFor(stay.countryCode),
                    onClick = { onCountryClick(stay.countryCode) },
                )
                RowDivider()
                StayFactRow(
                    leading = { IconTile(icon = NomadIcons.CalendarDays) },
                    label = stringResource(R.string.staydetail_field_entered),
                    value = formatFullDate(stay.entryAt.toEpochMilliseconds(), zone),
                )
                RowDivider()
                StayFactRow(
                    leading = { IconTile(icon = NomadIcons.CalendarDays) },
                    label = stringResource(R.string.staydetail_field_left),
                    value = stay.exitAt?.let {
                        formatFullDate(it.toEpochMilliseconds(), zone)
                    } ?: stringResource(R.string.comp_now),
                )
                RowDivider()
                StayFactRow(
                    leading = { IconTile(icon = NomadIcons.Timer) },
                    label = stringResource(R.string.staydetail_field_days),
                    value = daysLabel,
                )
                val notes = stay.notes?.takeIf { it.isNotBlank() }
                if (notes != null) {
                    RowDivider()
                    StayFactRow(
                        leading = { IconTile(icon = NomadIcons.FileText) },
                        label = stringResource(R.string.staydetail_field_notes),
                        value = notes,
                    )
                }
            }
        }
    }
}

@Composable
private fun StayFactRow(
    leading: @Composable () -> Unit,
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.nomadColors
    val base = Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(vertical = 10.dp)
    Row(
        modifier = base,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading()
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = FactLabelStyle, color = colors.muted)
            Spacer(Modifier.height(2.dp))
            Text(text = value, style = FactValueStyle, color = colors.ink)
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(color = MaterialTheme.nomadColors.line)
}

@Composable
private fun StayEvidenceSection(
    evidence: List<Evidence>,
    busy: Boolean,
    fileFor: (Evidence) -> File,
    onAddPhoto: () -> Unit,
    onAddDocument: () -> Unit,
    onOpenEvidence: (Evidence) -> Unit,
    onDeleteEvidence: (Evidence) -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KitSectionLabel(
            text = stringResource(R.string.staydetail_evidence_count, evidence.size),
        )
        if (evidence.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.card,
                contentColor = colors.ink,
                border = BorderStroke(1.dp, colors.line),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconTile(icon = NomadIcons.Paperclip)
                    Text(
                        text = stringResource(R.string.staydetail_evidence_empty),
                        style = SupportingStyle,
                        color = colors.muted,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.card,
                contentColor = colors.ink,
                border = BorderStroke(1.dp, colors.line),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    evidence.forEachIndexed { index, item ->
                        if (index > 0) RowDivider()
                        EvidenceRow(
                            typeLabel = item.type.displayLabel(),
                            createdAt = item.createdAt,
                            file = fileFor(item),
                            onClick = { onOpenEvidence(item) },
                            onDelete = { onDeleteEvidence(item) },
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NomadButton(
                text = if (busy) {
                    stringResource(R.string.staydetail_adding)
                } else {
                    stringResource(R.string.staydetail_add_photo)
                },
                enabled = !busy,
                loading = busy,
                onClick = onAddPhoto,
                modifier = Modifier.weight(1f),
                style = NomadButtonStyle.Secondary,
                leadingIcon = {
                    NomadIcon(icon = NomadIcons.Images, contentDescription = null, size = 18.dp)
                },
            )
            NomadButton(
                text = stringResource(R.string.staydetail_add_document),
                enabled = !busy,
                onClick = onAddDocument,
                modifier = Modifier.weight(1f),
                style = NomadButtonStyle.Secondary,
                leadingIcon = {
                    NomadIcon(icon = NomadIcons.FileText, contentDescription = null, size = 18.dp)
                },
            )
        }
    }
}

@Composable
private fun VisaSection(
    stayCountryCode: String,
    applicableVisas: List<Visa>,
    onVisaClick: (Long) -> Unit,
    onAddVisaClick: (countryCode: String) -> Unit,
    noVisaNeeded: String? = null,
) {
    val colors = MaterialTheme.nomadColors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KitSectionLabel(text = stringResource(R.string.staydetail_applicable_visas))
        if (applicableVisas.isEmpty()) {
            if (noVisaNeeded != null) {
                Text(
                    text = noVisaNeeded,
                    style = SupportingStyle,
                    color = colors.muted,
                )
            } else {
                NoVisaCard(
                    message = stringResource(R.string.staydetail_no_visa_on_file),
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
}

@Composable
private fun VisaLinkRow(visa: Visa, onClick: () -> Unit) {
    val colors = MaterialTheme.nomadColors
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        contentColor = colors.ink,
        border = BorderStroke(1.dp, colors.line),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconTile(icon = NomadIcons.IdCard)
            Column(modifier = Modifier.weight(1f)) {
                val titleLabel =
                    visaTitleLabel(visa.type.displayLabel(), visa.scope == VisaScope.SCHENGEN)
                Text(
                    text = titleLabel,
                    style = FactValueStyle,
                    color = colors.ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = formatDateRange(
                        startEpochMs = visa.validFrom.toEpochMilliseconds(),
                        endEpochMs = visa.validUntil.toEpochMilliseconds(),
                    ),
                    style = SupportingStyle,
                    color = colors.muted,
                )
                visa.documentNumber?.takeIf { it.isNotBlank() }?.let { doc ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.staydetail_doc_number, doc),
                        style = SupportingStyle,
                        color = colors.muted,
                    )
                }
            }
            NomadIcon(
                icon = NomadIcons.ChevronRight,
                contentDescription = null,
                tint = colors.muted,
                size = 20.dp,
            )
        }
    }
}

@Composable
private fun MergeSection(
    candidates: MergeCandidates,
    busy: Boolean,
    onConfirmMerge: (otherStayId: Long) -> Unit,
) {
    val tz = TimeZone.currentSystemDefault()
    var pendingMerge by remember { mutableStateOf<CountryStay?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KitSectionLabel(text = stringResource(R.string.staydetail_merge_section))
        candidates.previous?.let { prev ->
            MergeCandidateRow(
                label = stringResource(R.string.staydetail_merge_previous),
                stay = prev,
                tz = tz,
                onClick = { pendingMerge = prev },
            )
        }
        candidates.next?.let { next ->
            MergeCandidateRow(
                label = stringResource(R.string.staydetail_merge_next),
                stay = next,
                tz = tz,
                onClick = { pendingMerge = next },
            )
        }
    }
    pendingMerge?.let { other ->
        val entry = other.entryAt.toLocalDateTime(tz).date
        val exit = other.exitAt?.toLocalDateTime(tz)?.date?.toString()
            ?: stringResource(R.string.comp_now)
        NomadDialog(
            title = stringResource(R.string.staydetail_merge_dialog_title),
            body = stringResource(
                R.string.staydetail_merge_dialog_body,
                CountryCatalog.nameFor(other.countryCode),
                entry.toString(),
                exit,
            ),
            onDismissRequest = { pendingMerge = null },
            confirmLabel = stringResource(R.string.staydetail_merge_confirm),
            confirmStyle = NomadButtonStyle.Secondary,
            confirmEnabled = !busy,
            onConfirm = {
                onConfirmMerge(other.id)
                pendingMerge = null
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
    val colors = MaterialTheme.nomadColors
    val entry = stay.entryAt.toLocalDateTime(tz).date
    val exit = stay.exitAt?.toLocalDateTime(tz)?.date?.toString()
        ?: stringResource(R.string.comp_now)
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        contentColor = colors.ink,
        border = BorderStroke(1.dp, colors.line),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CountryBadge(
                countryCode = stay.countryCode,
                size = CountryBadgeDefaults.rowSize,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = FactValueStyle, color = colors.ink)
                Spacer(Modifier.height(2.dp))
                Text(text = "$entry – $exit", style = SupportingStyle, color = colors.muted)
            }
            NomadIcon(
                icon = NomadIcons.ChevronRight,
                contentDescription = null,
                tint = colors.muted,
                size = 20.dp,
            )
        }
    }
}

/** The stay editor frame (FAH-706 `form`): close X, form column, one Save bar. */
@Composable
@Suppress("LongParameterList")
internal fun StayEditContent(
    stay: CountryStay,
    busy: Boolean,
    submitError: String?,
    onClose: () -> Unit,
    onSave: (
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        notes: String?,
    ) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val colors = MaterialTheme.nomadColors
    val tz = TimeZone.currentSystemDefault()
    val formState = StayFormState(
        busy = busy,
        stateKey = stay.id,
        initialCountryCode = stay.countryCode,
        initialEntryAt = stay.entryAt,
        initialExitAt = stay.exitAt,
        initialStillHere = stay.exitAt == null,
        initialNotes = stay.notes,
        currentOpenStayCountry = stay.takeIf { it.exitAt == null }?.countryCode,
        submitError = submitError,
    )
    // The controller is a snapshot of the stay values; keying it on those values
    // resets the form when tracking closes the stay while the editor is open.
    val form = remember(stay.id, stay.countryCode, stay.entryAt, stay.exitAt, stay.notes) {
        StayFormController(formState, tz)
    }
    val formActions = StayFormActions(onCancel = onClose, onSubmit = onSave)
    var dirty by remember(stay.id) { mutableStateOf(false) }
    var showDiscard by remember(stay.id) { mutableStateOf(false) }
    val exitError = stringResource(R.string.comp_stayform_exit_before_entry)
    BackHandler(enabled = true) {
        if (dirty) showDiscard = true else onClose()
    }
    ScreenScaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = stringResource(R.string.staydetail_title_edit),
                onNavigationClick = { if (dirty) showDiscard = true else onClose() },
                navigation = ScreenHeaderNavigation.Close,
            )
        },
        bottomBar = {
            Surface(color = colors.page) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
                ) {
                    NomadButton(
                        text = if (busy) {
                            stringResource(R.string.comp_saving)
                        } else {
                            stringResource(R.string.comp_save_stay)
                        },
                        onClick = { form.submit(formActions, exitError) },
                        enabled = !busy && form.country.isNotBlank(),
                        loading = busy,
                        block = true,
                        modifier = Modifier.testTag("stay_save_button"),
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
        ) {
            StayForm(
                state = formState,
                actions = formActions,
                controller = form,
                showActions = false,
                onDirtyChange = { dirty = it },
            )
        }
    }
    if (showDiscard) {
        NomadDialog(
            title = stringResource(R.string.comp_discard_title),
            body = stringResource(R.string.comp_discard_body),
            onDismissRequest = { showDiscard = false },
            confirmLabel = stringResource(R.string.comp_discard),
            confirmStyle = NomadButtonStyle.Secondary,
            onConfirm = {
                showDiscard = false
                onClose()
            },
            dismissLabel = stringResource(R.string.comp_keep_editing),
        )
    }
}

/**
 * Routes picker results from the platform photo/document launchers to the
 * right attach destination. The picker callback can't change at launch time,
 * so one set of launchers is shared between the stay-evidence flow and the
 * per-crossing flows.
 */
private sealed interface AttachTarget {
    data object Stay : AttachTarget
    data class Crossing(val crossingId: Long) : AttachTarget
}

