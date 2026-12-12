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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.outlined.Description
import com.fahrnerlabs.nomadtrack.ui.components.HeroStat
import com.fahrnerlabs.nomadtrack.ui.components.HeroCard
import com.fahrnerlabs.nomadtrack.ui.components.ConfirmDangerDialog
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceRow
import com.fahrnerlabs.nomadtrack.evidence.openEvidence
import com.fahrnerlabs.nomadtrack.ui.components.InlineEmptyState
import com.fahrnerlabs.nomadtrack.ui.components.RadioOptionPickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.SharedCountryFlag
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.labelRes
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.viewmodel.PersonalDocumentDetailViewModel
import kotlin.time.Clock
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.documents_add_pdf
import com.fahrnerlabs.nomadtrack.ui.resources.documents_add_photo
import com.fahrnerlabs.nomadtrack.ui.resources.documents_adding
import com.fahrnerlabs.nomadtrack.ui.resources.documents_back
import com.fahrnerlabs.nomadtrack.ui.resources.documents_copied
import com.fahrnerlabs.nomadtrack.ui.resources.documents_copy
import com.fahrnerlabs.nomadtrack.ui.resources.documents_days_left
import com.fahrnerlabs.nomadtrack.ui.resources.documents_delete
import com.fahrnerlabs.nomadtrack.ui.resources.documents_delete_body
import com.fahrnerlabs.nomadtrack.ui.resources.documents_delete_confirm
import com.fahrnerlabs.nomadtrack.ui.resources.documents_delete_title
import com.fahrnerlabs.nomadtrack.ui.resources.documents_document_number
import com.fahrnerlabs.nomadtrack.ui.resources.documents_document_number_label
import com.fahrnerlabs.nomadtrack.ui.resources.documents_edit
import com.fahrnerlabs.nomadtrack.ui.resources.documents_attachment_count
import com.fahrnerlabs.nomadtrack.ui.resources.documents_attachment_empty
import com.fahrnerlabs.nomadtrack.ui.resources.documents_attachment_kind_title
import com.fahrnerlabs.nomadtrack.ui.resources.documents_expired
import com.fahrnerlabs.nomadtrack.ui.resources.documents_expires
import com.fahrnerlabs.nomadtrack.ui.resources.documents_full_name
import com.fahrnerlabs.nomadtrack.ui.resources.documents_issued
import com.fahrnerlabs.nomadtrack.ui.resources.documents_nationality
import com.fahrnerlabs.nomadtrack.ui.resources.documents_no_expiry
import com.fahrnerlabs.nomadtrack.ui.resources.documents_notes
import com.fahrnerlabs.nomadtrack.ui.resources.documents_title
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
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

    var showDeleteConfirm by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var pendingEvidence by remember {
        mutableStateOf<Pair<Uri, PersonalDocumentEvidenceType>?>(null)
    }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let { pendingEvidence = it to PersonalDocumentEvidenceType.PHOTO_PAGE } }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { pendingEvidence = it to PersonalDocumentEvidenceType.E_DOCUMENT } }

    LaunchedEffect(deleted) { if (deleted) onBack() }

    Scaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.documents_title)) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.documents_back))
                    }
                },
                actions = {
                    IconButton(onClick = { onEdit(documentId) }) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = stringResource(Res.string.documents_edit),
                        )
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = stringResource(Res.string.documents_delete),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        val current = document
        if (current == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        // Resolved at composition — consumed inside the non-composable copy callback.
        val documentNumberLabel = stringResource(Res.string.documents_document_number_label)
        val copiedToast = stringResource(Res.string.documents_copied, documentNumberLabel)
        DocumentBody(
            state = PersonalDocumentBodyState(
                doc = current,
                evidence = evidence,
                busy = busy,
                fileStore = viewModel.fileStore(),
            ),
            actions = PersonalDocumentBodyActions(
                onCopyDocumentNumber = { value ->
                    copyToClipboard(context, value, documentNumberLabel, copiedToast)
                },
                onAddPhotoClick = {
                    photoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onAddDocumentClick = { documentLauncher.launch(arrayOf("application/pdf")) },
                onOpenEvidence = { file -> openEvidence(context, file) },
                onDeleteEvidence = viewModel::removeEvidence,
            ),
            padding = innerPadding,
        )
    }

    if (showDeleteConfirm) {
        ConfirmDangerDialog(
            title = stringResource(Res.string.documents_delete_title),
            body = stringResource(Res.string.documents_delete_body),
            confirmLabel = stringResource(Res.string.documents_delete_confirm),
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showDeleteConfirm = false
                viewModel.delete()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    pendingEvidence?.let { (uri, defaultType) ->
        RadioOptionPickerDialog(
            title = stringResource(Res.string.documents_attachment_kind_title),
            options = PersonalDocumentEvidenceType.entries,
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

private data class PersonalDocumentBodyState(
    val doc: PersonalDocument,
    val evidence: List<PersonalDocumentEvidence>,
    val busy: Boolean,
    val fileStore: EvidenceFileStore,
)

private data class PersonalDocumentBodyActions(
    val onCopyDocumentNumber: (String) -> Unit,
    val onAddPhotoClick: () -> Unit,
    val onAddDocumentClick: () -> Unit,
    val onOpenEvidence: (File) -> Unit,
    val onDeleteEvidence: (PersonalDocumentEvidence) -> Unit,
)

@Composable
private fun DocumentBody(
    state: PersonalDocumentBodyState,
    actions: PersonalDocumentBodyActions,
    padding: PaddingValues,
) {
    val doc = state.doc
    val evidence = state.evidence
    val busy = state.busy
    val fileStore = state.fileStore
    val onCopyDocumentNumber = actions.onCopyDocumentNumber
    val onAddPhotoClick = actions.onAddPhotoClick
    val onAddDocumentClick = actions.onAddDocumentClick
    val onOpenEvidence = actions.onOpenEvidence
    val onDeleteEvidence = actions.onDeleteEvidence
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        HeaderCard(doc)
        Spacer(Modifier.height(12.dp))
        doc.documentNumber?.let {
            CopyableRow(stringResource(Res.string.documents_document_number), it, onCopyDocumentNumber)
        }
        doc.fullName?.let { DetailRow(stringResource(Res.string.documents_full_name), it) }
        doc.nationality?.takeIf { it.isNotBlank() }?.let { code ->
            DetailRow(stringResource(Res.string.documents_nationality), CountryCatalog.nameFor(code))
        }
        doc.issuedAt?.let {
            DetailRow(stringResource(Res.string.documents_issued), formatFullDate(it.toEpochMilliseconds()))
        }
        doc.notes?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(Res.string.documents_notes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(Res.string.documents_attachment_count, evidence.size),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(enabled = !busy, onClick = onAddPhotoClick, modifier = Modifier.weight(1f)) {
                Text(
                    if (busy) {
                        stringResource(Res.string.documents_adding)
                    } else {
                        stringResource(Res.string.documents_add_photo)
                    },
                )
            }
            Button(enabled = !busy, onClick = onAddDocumentClick, modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.documents_add_pdf))
            }
        }
        Spacer(Modifier.height(8.dp))
        if (evidence.isEmpty()) {
            InlineEmptyState(
                icon = Icons.Outlined.Description,
                text = stringResource(Res.string.documents_attachment_empty),
            )
        } else {
            evidence.forEach { item ->
                val file = fileStore.fileFor(item.filePath)
                EvidenceRow(
                    typeLabel = item.type.displayLabel(),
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

@Composable
private fun HeaderCard(doc: PersonalDocument) {
    val now = Clock.System.now()
    val daysRemaining = doc.daysRemaining(now)
    val isExpired = daysRemaining != null && daysRemaining < 0
    val isUrgent = daysRemaining != null && !isExpired && daysRemaining <= URGENT_DAYS

    val container = when {
        isExpired -> MaterialTheme.colorScheme.errorContainer
        isUrgent -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val onContainer = when {
        isExpired -> MaterialTheme.colorScheme.onErrorContainer
        isUrgent -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    HeroCard(
        containerColor = container,
        contentColor = onContainer,
        leading = {
            SharedCountryFlag(
                countryCode = doc.countryCode,
                transitionKey = "personal-doc-flag-${doc.id}",
                style = MaterialTheme.typography.headlineLarge,
            )
        },
        center = {
            Text(
                text = doc.type.displayLabel(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = CountryCatalog.nameFor(doc.countryCode),
                style = MaterialTheme.typography.bodyMedium,
            )
            doc.validUntil?.let { expiry ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        Res.string.documents_expires,
                        formatFullDate(expiry.toEpochMilliseconds()),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        },
        trailing = {
            when {
                daysRemaining == null -> Text(
                    text = stringResource(Res.string.documents_no_expiry),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                isExpired -> Text(
                    text = stringResource(Res.string.documents_expired),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                else -> HeroStat(
                    value = daysRemaining.toString(),
                    label = stringResource(Res.string.documents_days_left),
                )
            }
        },
    )
}

private const val URGENT_DAYS = 180

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun CopyableRow(label: String, value: String, onCopy: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = value, style = MaterialTheme.typography.bodyLarge)
        }
        IconButton(onClick = { onCopy(value) }) {
            Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(Res.string.documents_copy))
        }
    }
}

private fun copyToClipboard(context: Context, value: String, label: String, toastMessage: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}
