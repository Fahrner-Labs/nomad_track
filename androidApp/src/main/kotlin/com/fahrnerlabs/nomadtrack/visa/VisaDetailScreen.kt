package com.fahrnerlabs.nomadtrack.visa

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidence
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.visaStatusLevel
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceRow
import com.fahrnerlabs.nomadtrack.evidence.openEvidence
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.OptionsBottomSheet
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeaderAction
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import com.fahrnerlabs.nomadtrack.ui.screens.DetailAttachmentSection
import com.fahrnerlabs.nomadtrack.ui.screens.DetailDeleteButton
import com.fahrnerlabs.nomadtrack.ui.screens.DetailDeleteConfirmDialog
import com.fahrnerlabs.nomadtrack.ui.screens.DetailFactCard
import com.fahrnerlabs.nomadtrack.ui.screens.DetailFactDivider
import com.fahrnerlabs.nomadtrack.ui.screens.DetailFactLeading
import com.fahrnerlabs.nomadtrack.ui.screens.DetailFactRow
import com.fahrnerlabs.nomadtrack.ui.screens.DetailLoadingContent
import com.fahrnerlabs.nomadtrack.ui.screens.DetailNotFound
import com.fahrnerlabs.nomadtrack.ui.screens.DetailStatusBlock
import com.fahrnerlabs.nomadtrack.ui.screens.KitSectionLabel
import com.fahrnerlabs.nomadtrack.ui.theme.LocalStatusThresholds
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.ui.util.labelRes
import com.fahrnerlabs.nomadtrack.ui.util.visaTitleLabel
import com.fahrnerlabs.nomadtrack.viewmodel.VisaDetailViewModel
import java.io.File
import kotlin.time.Clock
import kotlin.time.Instant
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun VisaDetailScreen(
    visaId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: VisaDetailViewModel = koinViewModel(parameters = { parametersOf(visaId) })
    val visa by viewModel.visa.collectAsState()
    val evidence by viewModel.evidence.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val deleted by viewModel.deleted.collectAsState()
    val loaded by viewModel.loaded.collectAsState()

    val context = LocalContext.current
    var pendingKind by remember { mutableStateOf<VisaEvidenceType?>(null) }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let { addPendingEvidence(viewModel, it, pendingKind) }
        pendingKind = null
    }
    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let { addPendingEvidence(viewModel, it, pendingKind) }
        pendingKind = null
    }

    LaunchedEffect(deleted) { if (deleted) onBack() }

    VisaDetailContent(
        state = VisaDetailState(
            visa = visa,
            isLoading = !loaded,
            evidence = evidence,
            busy = busy,
            fileStore = viewModel.fileStore(),
            now = Clock.System.now(),
        ),
        actions = VisaDetailActions(
            onBack = onBack,
            onEdit = { onEdit(visaId) },
            tryDelete = viewModel::delete,
            onAddAttachment = { kind ->
                pendingKind = kind
                if (kind.usesDocumentPicker()) {
                    documentLauncher.launch(arrayOf("application/pdf"))
                } else {
                    photoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                }
            },
            onOpenEvidence = { file -> openEvidence(context, file) },
            onDeleteEvidence = viewModel::removeEvidence,
        ),
        modifier = modifier,
        contentPadding = contentPadding,
    )
}

private fun addPendingEvidence(
    viewModel: VisaDetailViewModel,
    uri: Uri,
    kind: VisaEvidenceType?,
) {
    if (kind != null) viewModel.addEvidence(uri, kind)
}

private fun VisaEvidenceType.usesDocumentPicker(): Boolean = when (this) {
    VisaEvidenceType.E_VISA,
    VisaEvidenceType.APPROVAL_LETTER,
    VisaEvidenceType.PERMIT,
    -> true
    VisaEvidenceType.VISA_PAGE,
    VisaEvidenceType.ENTRY_STAMP,
    VisaEvidenceType.EXIT_STAMP,
    VisaEvidenceType.PHOTO,
    VisaEvidenceType.OTHER,
    -> false
}

internal data class VisaDetailState(
    val visa: Visa?,
    val isLoading: Boolean = false,
    val evidence: List<VisaEvidence> = emptyList(),
    val busy: Boolean = false,
    val fileStore: EvidenceFileStore,
    val now: Instant = Clock.System.now(),
)

internal data class VisaDetailActions(
    val onBack: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val tryDelete: () -> Unit = {},
    val onAddAttachment: (VisaEvidenceType) -> Unit = {},
    val onOpenEvidence: (File) -> Unit = {},
    val onDeleteEvidence: (VisaEvidence) -> Unit = {},
)

@Composable
internal fun VisaDetailContent(
    state: VisaDetailState,
    actions: VisaDetailActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showKindPicker by remember { mutableStateOf(false) }
    val visa = state.visa
    val subtitle = visa?.let {
        val typeLabel = visaTitleLabel(
            it.type.displayLabel(),
            it.scope == VisaScope.SCHENGEN,
        )
        "${CountryCatalog.nameFor(it.countryCode)} · $typeLabel"
    }
    ScreenScaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = stringResource(R.string.visadetail_title),
                onNavigationClick = actions.onBack,
                subtitle = subtitle,
                actions = if (visa != null) {
                    listOf(
                        ScreenHeaderAction(
                            icon = NomadIcons.Pencil,
                            contentDescription = stringResource(R.string.visadetail_edit),
                            onClick = actions.onEdit,
                        ),
                    )
                } else {
                    emptyList()
                },
            )
        },
    ) { innerPadding ->
        when {
            visa == null && state.isLoading -> DetailLoadingContent(
                testTag = "visa_detail_loading",
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
            visa == null -> DetailNotFound(
                icon = NomadIcons.IdCard,
                title = stringResource(R.string.visadetail_not_found_title),
                body = stringResource(R.string.visadetail_not_found_body),
                actionLabel = stringResource(R.string.visadetail_back_to_list),
                onAction = actions.onBack,
                modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()),
            )
            else -> VisaDetailBody(
                state = state,
                visa = visa,
                actions = actions,
                onDeleteClick = { showDeleteConfirm = true },
                onAddAttachmentClick = { showKindPicker = true },
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
        }
    }

    if (showDeleteConfirm) {
        DetailDeleteConfirmDialog(
            title = stringResource(R.string.visadetail_delete_title),
            body = stringResource(R.string.visadetail_delete_body),
            confirmLabel = stringResource(R.string.visadetail_delete_confirm),
            onConfirm = {
                showDeleteConfirm = false
                actions.tryDelete()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    if (showKindPicker) {
        OptionsBottomSheet(
            title = stringResource(R.string.visadetail_attachment_kind_title),
            options = VisaEvidenceType.entries,
            selected = VisaEvidenceType.VISA_PAGE,
            labelOf = { stringResource(it.labelRes()) },
            onDismiss = { showKindPicker = false },
            onSelect = { kind ->
                showKindPicker = false
                actions.onAddAttachment(kind)
            },
        )
    }
}

@Composable
private fun VisaDetailBody(
    state: VisaDetailState,
    visa: Visa,
    actions: VisaDetailActions,
    onDeleteClick: () -> Unit,
    onAddAttachmentClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val thresholds = LocalStatusThresholds.current
    val nowMs = state.now.toEpochMilliseconds()
    val days = visa.daysRemaining(state.now)
    val level = visaStatusLevel(
        type = visa.type,
        maxStayDays = visa.maxStayDays,
        daysUntilExpiry = days,
        thresholds = thresholds,
    )
    val expiryText = formatFullDate(visa.validUntil.toEpochMilliseconds())
    val facts = visaFacts(visa)
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailStatusBlock(
            level = level,
            line = visaLevelLine(level, days),
            supporting = if (days < 0) {
                stringResource(R.string.visas_supporting_expired_at, expiryText)
            } else {
                stringResource(R.string.visas_supporting_valid_until, expiryText)
            },
            ratio = validityRatio(visa, nowMs),
            testTag = "visa_detail_status",
        )
        KitSectionLabel(text = stringResource(R.string.visadetail_details_section))
        DetailFactCard {
            facts.forEachIndexed { index, fact ->
                if (index > 0) DetailFactDivider()
                DetailFactRow(leading = fact.leading, label = fact.label, value = fact.value)
            }
        }
        DetailAttachmentSection(
            title = stringResource(R.string.visadetail_attachment_section),
            isEmpty = state.evidence.isEmpty(),
            emptyIcon = NomadIcons.Paperclip,
            emptyTitle = stringResource(R.string.visadetail_attachment_empty_title),
            emptyBody = stringResource(R.string.visadetail_attachment_empty_body),
            addLabel = stringResource(R.string.visadetail_add_attachment),
            adding = state.busy,
            onAddAttachment = onAddAttachmentClick,
        ) {
            state.evidence.forEachIndexed { index, item ->
                if (index > 0) DetailFactDivider()
                val file = state.fileStore.fileFor(item.filePath)
                EvidenceRow(
                    typeLabel = item.type.displayLabel(),
                    createdAt = item.createdAt,
                    file = file,
                    onClick = { actions.onOpenEvidence(file) },
                    onDelete = { actions.onDeleteEvidence(item) },
                )
            }
        }
        DetailDeleteButton(
            text = stringResource(R.string.visadetail_delete_visa),
            onClick = onDeleteClick,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

private data class VisaFact(
    val leading: DetailFactLeading,
    val label: String,
    val value: String,
)

@Composable
private fun visaFacts(visa: Visa): List<VisaFact> = buildList {
    add(
        VisaFact(
            leading = DetailFactLeading.Country(visa.countryCode),
            label = stringResource(R.string.visadetail_country),
            value = CountryCatalog.nameFor(visa.countryCode),
        ),
    )
    add(
        VisaFact(
            leading = DetailFactLeading.Icon(NomadIcons.IdCard),
            label = stringResource(R.string.visadetail_type),
            value = visaTitleLabel(
                visa.type.displayLabel(),
                visa.scope == VisaScope.SCHENGEN,
            ),
        ),
    )
    add(
        VisaFact(
            leading = DetailFactLeading.Icon(NomadIcons.CalendarDays),
            label = stringResource(R.string.visadetail_valid_from),
            value = formatFullDate(visa.validFrom.toEpochMilliseconds()),
        ),
    )
    add(
        VisaFact(
            leading = DetailFactLeading.Icon(NomadIcons.CalendarDays),
            label = stringResource(R.string.visadetail_valid_until),
            value = formatFullDate(visa.validUntil.toEpochMilliseconds()),
        ),
    )
    visa.issuedAt?.let { issued ->
        add(
            VisaFact(
                leading = DetailFactLeading.Icon(NomadIcons.CalendarDays),
                label = stringResource(R.string.visadetail_issued),
                value = formatFullDate(issued.toEpochMilliseconds()),
            ),
        )
    }
    visa.maxStayDays?.let { maxStay ->
        add(
            VisaFact(
                leading = DetailFactLeading.Icon(NomadIcons.Timer),
                label = stringResource(R.string.visadetail_max_stay),
                value = pluralStringResource(R.plurals.visadetail_days_per_entry, maxStay, maxStay),
            ),
        )
    }
    add(
        VisaFact(
            leading = DetailFactLeading.Icon(NomadIcons.ArrowLeftRight),
            label = stringResource(R.string.visadetail_entries),
            value = if (visa.multiEntry) {
                stringResource(R.string.visadetail_multi_entry)
            } else {
                stringResource(R.string.visadetail_single_entry)
            },
        ),
    )
    visa.documentNumber?.let { number ->
        add(
            VisaFact(
                leading = DetailFactLeading.Icon(NomadIcons.FileText),
                label = stringResource(R.string.visadetail_document_number),
                value = number,
            ),
        )
    }
    visa.notes?.let { notes ->
        add(
            VisaFact(
                leading = DetailFactLeading.Icon(NomadIcons.FileText),
                label = stringResource(R.string.visadetail_notes),
                value = notes,
            ),
        )
    }
}

@Composable
private fun visaLevelLine(level: StatusLevel, days: Int): String = when {
    days < 0 -> {
        val over = -days
        pluralStringResource(R.plurals.visas_expired_days_ago, over, over)
    }
    days == 0 -> stringResource(R.string.visas_expires_today)
    level == StatusLevel.GOOD -> pluralStringResource(R.plurals.visas_valid_days_left, days, days)
    else -> pluralStringResource(R.plurals.visas_expires_in, days, days)
}

private fun validityRatio(visa: Visa, nowMs: Long): Float {
    val start = visa.validFrom.toEpochMilliseconds()
    val end = visa.validUntil.toEpochMilliseconds()
    if (end <= start) return if (nowMs >= end) 1f else 0f
    return ((nowMs - start).toFloat() / (end - start).toFloat()).coerceIn(0f, 1f)
}
