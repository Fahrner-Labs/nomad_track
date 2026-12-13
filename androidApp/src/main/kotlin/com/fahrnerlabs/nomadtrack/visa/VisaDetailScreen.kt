package com.fahrnerlabs.nomadtrack.visa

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material.icons.outlined.PhotoLibrary
import com.fahrnerlabs.nomadtrack.ui.components.HeroStat
import com.fahrnerlabs.nomadtrack.ui.components.HeroCard
import com.fahrnerlabs.nomadtrack.ui.util.visaTitleLabel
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
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidence
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceRow
import com.fahrnerlabs.nomadtrack.evidence.openEvidence
import com.fahrnerlabs.nomadtrack.ui.components.InlineEmptyState
import com.fahrnerlabs.nomadtrack.ui.components.RadioOptionPickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.SharedCountryFlag
import com.fahrnerlabs.nomadtrack.ui.util.formatDateRange
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import kotlin.time.Clock
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.labelRes
import com.fahrnerlabs.nomadtrack.viewmodel.VisaDetailViewModel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_add_document
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_add_photo
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_adding
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_back
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_days_left
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_days_per_entry
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_delete
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_delete_body
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_delete_confirm
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_delete_title
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_document_number
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_edit
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_entries
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_attachment_count
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_attachment_empty
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_attachment_kind_title
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_expired
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_issued
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_max_stay
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_multi_entry
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_notes
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_single_entry
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_title
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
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

    var showDeleteConfirm by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var pendingEvidence by remember { mutableStateOf<Pair<Uri, VisaEvidenceType>?>(null) }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let { pendingEvidence = it to VisaEvidenceType.VISA_PAGE } }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { pendingEvidence = it to VisaEvidenceType.E_VISA } }

    LaunchedEffect(deleted) { if (deleted) onBack() }

    Scaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.visadetail_title)) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.visadetail_back))
                    }
                },
                actions = {
                    IconButton(onClick = { onEdit(visaId) }) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = stringResource(Res.string.visadetail_edit),
                        )
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = stringResource(Res.string.visadetail_delete),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        val current = visa
        if (current == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        VisaBody(
            state = VisaBodyState(
                visa = current,
                evidence = evidence,
                busy = busy,
                fileStore = viewModel.fileStore(),
            ),
            actions = VisaBodyActions(
                onAddPhotoClick = {
                    photoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onAddDocumentClick = {
                    documentLauncher.launch(arrayOf("application/pdf"))
                },
                onOpenEvidence = { file -> openEvidence(context, file) },
                onDeleteEvidence = viewModel::removeEvidence,
            ),
            padding = innerPadding,
        )
    }

    if (showDeleteConfirm) {
        ConfirmDangerDialog(
            title = stringResource(Res.string.visadetail_delete_title),
            body = stringResource(Res.string.visadetail_delete_body),
            confirmLabel = stringResource(Res.string.visadetail_delete_confirm),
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
            title = stringResource(Res.string.visadetail_attachment_kind_title),
            options = VisaEvidenceType.entries,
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

private data class VisaBodyState(
    val visa: Visa,
    val evidence: List<VisaEvidence>,
    val busy: Boolean,
    val fileStore: EvidenceFileStore,
)

private data class VisaBodyActions(
    val onAddPhotoClick: () -> Unit,
    val onAddDocumentClick: () -> Unit,
    val onOpenEvidence: (File) -> Unit,
    val onDeleteEvidence: (VisaEvidence) -> Unit,
)

@Composable
private fun VisaBody(
    state: VisaBodyState,
    actions: VisaBodyActions,
    padding: PaddingValues,
) {
    val visa = state.visa
    val evidence = state.evidence
    val busy = state.busy
    val fileStore = state.fileStore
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
        HeaderCard(visa)
        Spacer(Modifier.height(12.dp))
        visa.documentNumber?.let {
            DetailRow(stringResource(Res.string.visadetail_document_number), it)
        }
        visa.issuedAt?.let {
            DetailRow(stringResource(Res.string.visadetail_issued), formatFullDate(it.toEpochMilliseconds()))
        }
        visa.maxStayDays?.let {
            DetailRow(
                stringResource(Res.string.visadetail_max_stay),
                pluralStringResource(Res.plurals.visadetail_days_per_entry, it, it),
            )
        }
        DetailRow(
            stringResource(Res.string.visadetail_entries),
            if (visa.multiEntry) {
                stringResource(Res.string.visadetail_multi_entry)
            } else {
                stringResource(Res.string.visadetail_single_entry)
            },
        )
        visa.notes?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(Res.string.visadetail_notes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(Res.string.visadetail_attachment_count, evidence.size),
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
                        stringResource(Res.string.visadetail_adding)
                    } else {
                        stringResource(Res.string.visadetail_add_photo)
                    },
                )
            }
            Button(enabled = !busy, onClick = onAddDocumentClick, modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.visadetail_add_document))
            }
        }
        Spacer(Modifier.height(8.dp))
        if (evidence.isEmpty()) {
            InlineEmptyState(
                icon = Icons.Outlined.PhotoLibrary,
                text = stringResource(Res.string.visadetail_attachment_empty),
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
private fun HeaderCard(visa: Visa) {
    val now = Clock.System.now()
    val daysRemaining = visa.daysRemaining(now)
    val isExpired = daysRemaining < 0
    val isUrgent = !isExpired && daysRemaining <= URGENT_DAYS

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
                countryCode = visa.countryCode,
                transitionKey = "visa-flag-${visa.id}",
                style = MaterialTheme.typography.headlineLarge,
            )
        },
        center = {
            Text(
                text = CountryCatalog.nameFor(visa.countryCode),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            val subtitle =
                visaTitleLabel(visa.type.displayLabel(), visa.scope == VisaScope.SCHENGEN)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = formatDateRange(
                    startEpochMs = visa.validFrom.toEpochMilliseconds(),
                    endEpochMs = visa.validUntil.toEpochMilliseconds(),
                ),
                style = MaterialTheme.typography.labelMedium,
            )
        },
        trailing = {
            if (isExpired) {
                Text(
                    text = stringResource(Res.string.visadetail_expired),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                HeroStat(
                    value = daysRemaining.toString(),
                    label = stringResource(Res.string.visadetail_days_left),
                )
            }
        },
    )
}

private const val URGENT_DAYS = 30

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
