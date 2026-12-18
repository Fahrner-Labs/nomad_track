package com.fahrnerlabs.nomadtrack.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material3.MaterialTheme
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
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.personalDocumentStatusLevel
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceRow
import com.fahrnerlabs.nomadtrack.evidence.openEvidence
import com.fahrnerlabs.nomadtrack.ui.components.NomadIconButton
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
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.ui.util.labelRes
import com.fahrnerlabs.nomadtrack.viewmodel.PersonalDocumentDetailViewModel
import java.io.File
import kotlin.time.Clock
import kotlin.time.Instant
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun PersonalDocumentDetailScreen(
    documentId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: PersonalDocumentDetailViewModel =
        koinViewModel(parameters = { parametersOf(documentId) })
    val document by viewModel.document.collectAsState()
    val evidence by viewModel.evidence.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val deleted by viewModel.deleted.collectAsState()
    val loaded by viewModel.loaded.collectAsState()

    val context = LocalContext.current
    val documentNumberLabel = stringResource(R.string.documents_document_number_label)
    val copiedToast = stringResource(R.string.documents_copied, documentNumberLabel)
    var pendingKind by remember { mutableStateOf<PersonalDocumentEvidenceType?>(null) }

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

    PersonalDocumentDetailContent(
        state = PersonalDocumentDetailState(
            document = document,
            isLoading = !loaded,
            evidence = evidence,
            busy = busy,
            fileStore = viewModel.fileStore(),
            now = Clock.System.now(),
        ),
        actions = PersonalDocumentDetailActions(
            onBack = onBack,
            onEdit = { onEdit(documentId) },
            tryDelete = viewModel::delete,
            onCopyDocumentNumber = { value ->
                copyToClipboard(context, value, documentNumberLabel, copiedToast)
            },
            onAddAttachment = { kind ->
                pendingKind = kind
                if (kind == PersonalDocumentEvidenceType.E_DOCUMENT) {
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
    viewModel: PersonalDocumentDetailViewModel,
    uri: Uri,
    kind: PersonalDocumentEvidenceType?,
) {
    if (kind != null) viewModel.addEvidence(uri, kind)
}

internal data class PersonalDocumentDetailState(
    val document: PersonalDocument?,
    val isLoading: Boolean = false,
    val evidence: List<PersonalDocumentEvidence> = emptyList(),
    val busy: Boolean = false,
    val fileStore: EvidenceFileStore,
    val now: Instant = Clock.System.now(),
)

internal data class PersonalDocumentDetailActions(
    val onBack: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val tryDelete: () -> Unit = {},
    val onCopyDocumentNumber: (String) -> Unit = {},
    val onAddAttachment: (PersonalDocumentEvidenceType) -> Unit = {},
    val onOpenEvidence: (File) -> Unit = {},
    val onDeleteEvidence: (PersonalDocumentEvidence) -> Unit = {},
)

@Composable
internal fun PersonalDocumentDetailContent(
    state: PersonalDocumentDetailState,
    actions: PersonalDocumentDetailActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showKindPicker by remember { mutableStateOf(false) }
    val document = state.document
    val subtitle = document?.let {
        "${it.type.displayLabel()} · ${CountryCatalog.nameFor(it.countryCode)}"
    }
    ScreenScaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = stringResource(R.string.documents_title),
                onNavigationClick = actions.onBack,
                subtitle = subtitle,
                actions = if (document != null) {
                    listOf(
                        ScreenHeaderAction(
                            icon = NomadIcons.Pencil,
                            contentDescription = stringResource(R.string.documents_edit),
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
            document == null && state.isLoading -> DetailLoadingContent(
                testTag = "document_detail_loading",
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
            document == null -> DetailNotFound(
                icon = NomadIcons.IdCard,
                title = stringResource(R.string.documents_not_found_title),
                body = stringResource(R.string.documents_not_found_body),
                actionLabel = stringResource(R.string.documents_back_to_profile),
                onAction = actions.onBack,
                modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()),
            )
            else -> PersonalDocumentDetailBody(
                state = state,
                document = document,
                actions = actions,
                onDeleteClick = { showDeleteConfirm = true },
                onAddAttachmentClick = { showKindPicker = true },
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
        }
    }

    if (showDeleteConfirm) {
        DetailDeleteConfirmDialog(
            title = stringResource(R.string.documents_delete_title),
            body = stringResource(R.string.documents_delete_body),
            confirmLabel = stringResource(R.string.documents_delete_confirm),
            onConfirm = {
                showDeleteConfirm = false
                actions.tryDelete()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    if (showKindPicker) {
        OptionsBottomSheet(
            title = stringResource(R.string.documents_attachment_kind_title),
            options = PersonalDocumentEvidenceType.entries,
            selected = PersonalDocumentEvidenceType.PHOTO_PAGE,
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
private fun PersonalDocumentDetailBody(
    state: PersonalDocumentDetailState,
    document: PersonalDocument,
    actions: PersonalDocumentDetailActions,
    onDeleteClick: () -> Unit,
    onAddAttachmentClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val thresholds = LocalStatusThresholds.current
    val nowMs = state.now.toEpochMilliseconds()
    val days = document.daysRemaining(state.now)
    val level = personalDocumentStatusLevel(
        type = document.type,
        daysRemaining = days,
        thresholds = thresholds,
    )
    val expiryText = document.validUntil?.let { formatFullDate(it.toEpochMilliseconds()) }
    val facts = documentFacts(document, expiryText)
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailStatusBlock(
            level = level,
            line = documentLevelLine(level, days),
            supporting = when {
                days == null -> stringResource(R.string.documents_supporting_no_expiry)
                days < 0 && expiryText != null -> stringResource(R.string.documents_supporting_expired, expiryText)
                expiryText != null -> stringResource(R.string.documents_supporting_valid_until, expiryText)
                else -> stringResource(R.string.documents_supporting_no_expiry)
            },
            ratio = validityRatio(document, nowMs),
            testTag = "document_detail_status",
        )
        KitSectionLabel(text = stringResource(R.string.documents_details_section))
        DetailFactCard {
            facts.forEachIndexed { index, fact ->
                if (index > 0) DetailFactDivider()
                DetailFactRow(
                    leading = fact.leading,
                    label = fact.label,
                    value = fact.value,
                    trailing = fact.copyValue?.let { value ->
                        {
                            NomadIconButton(
                                icon = NomadIcons.Copy,
                                contentDescription = stringResource(R.string.documents_copy),
                                onClick = { actions.onCopyDocumentNumber(value) },
                                tint = MaterialTheme.nomadColors.muted,
                            )
                        }
                    },
                )
            }
        }
        DetailAttachmentSection(
            title = stringResource(R.string.documents_attachment_section),
            isEmpty = state.evidence.isEmpty(),
            emptyIcon = NomadIcons.Paperclip,
            emptyTitle = stringResource(R.string.documents_attachment_empty_title),
            emptyBody = stringResource(R.string.documents_attachment_empty_body),
            addLabel = stringResource(R.string.documents_add_attachment),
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
            text = stringResource(R.string.documents_delete_document),
            onClick = onDeleteClick,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

private data class DocumentFact(
    val leading: DetailFactLeading,
    val label: String,
    val value: String,
    val copyValue: String? = null,
)

@Composable
private fun documentFacts(document: PersonalDocument, expiryText: String?): List<DocumentFact> = buildList {
    add(
        DocumentFact(
            leading = DetailFactLeading.Country(document.countryCode),
            label = stringResource(R.string.documents_issuing_country),
            value = CountryCatalog.nameFor(document.countryCode),
        ),
    )
    add(
        DocumentFact(
            leading = DetailFactLeading.Icon(NomadIcons.IdCard),
            label = stringResource(R.string.documents_type),
            value = document.type.displayLabel(),
        ),
    )
    document.documentNumber?.let { number ->
        add(
            DocumentFact(
                leading = DetailFactLeading.Icon(NomadIcons.FileText),
                label = stringResource(R.string.documents_document_number),
                value = number,
                copyValue = number,
            ),
        )
    }
    document.fullName?.let { name ->
        add(
            DocumentFact(
                leading = DetailFactLeading.Icon(NomadIcons.User),
                label = stringResource(R.string.documents_full_name),
                value = name,
            ),
        )
    }
    document.nationality?.takeIf { it.isNotBlank() }?.let { code ->
        add(
            DocumentFact(
                leading = DetailFactLeading.Country(code),
                label = stringResource(R.string.documents_nationality),
                value = CountryCatalog.nameFor(code),
            ),
        )
    }
    document.issuedAt?.let { issued ->
        add(
            DocumentFact(
                leading = DetailFactLeading.Icon(NomadIcons.CalendarDays),
                label = stringResource(R.string.documents_issued),
                value = formatFullDate(issued.toEpochMilliseconds()),
            ),
        )
    }
    add(
        DocumentFact(
            leading = DetailFactLeading.Icon(NomadIcons.CalendarDays),
            label = stringResource(R.string.documents_valid_until),
            value = expiryText ?: stringResource(R.string.documents_no_expiry),
        ),
    )
    document.notes?.let { notes ->
        add(
            DocumentFact(
                leading = DetailFactLeading.Icon(NomadIcons.FileText),
                label = stringResource(R.string.documents_notes),
                value = notes,
            ),
        )
    }
}

@Composable
private fun documentLevelLine(level: StatusLevel, days: Int?): String = when {
    days == null -> stringResource(R.string.documents_no_expiry)
    days < 0 -> {
        val over = -days
        pluralStringResource(R.plurals.documents_line_expired, over, over)
    }
    days == 0 -> stringResource(R.string.documents_expires_today)
    level == StatusLevel.GOOD -> pluralStringResource(R.plurals.documents_line_valid, days, days)
    else -> pluralStringResource(R.plurals.documents_line_expires_in, days, days)
}

private fun validityRatio(document: PersonalDocument, nowMs: Long): Float {
    val end = document.validUntil?.toEpochMilliseconds() ?: return 0f
    val start = document.issuedAt?.toEpochMilliseconds()
    if (start == null || end <= start) return if (nowMs >= end) 1f else 0f
    return ((nowMs - start).toFloat() / (end - start).toFloat()).coerceIn(0f, 1f)
}

private fun copyToClipboard(context: Context, value: String, label: String, toastMessage: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}
