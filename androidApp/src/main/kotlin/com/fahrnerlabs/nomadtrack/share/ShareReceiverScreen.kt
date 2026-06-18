package com.fahrnerlabs.nomadtrack.share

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.SuggestionConfidence
import kotlinx.datetime.LocalDate
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import com.fahrnerlabs.nomadtrack.ui.util.isDateRangeType
import com.fahrnerlabs.nomadtrack.viewmodel.PersonalDocumentShareUi
import com.fahrnerlabs.nomadtrack.viewmodel.ShareAnchor
import com.fahrnerlabs.nomadtrack.viewmodel.ShareAttachmentResult
import com.fahrnerlabs.nomadtrack.viewmodel.ShareReceiverState
import com.fahrnerlabs.nomadtrack.viewmodel.ShareReceiverViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.ShareSuggestionUi
import com.fahrnerlabs.nomadtrack.viewmodel.ShareTarget
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareReceiverScreen(
    onClose: () -> Unit,
    onAttachedToStay: (stayId: Long) -> Unit,
    onAttachedToDocument: (documentId: Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: ShareReceiverViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Attach shared file") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel")
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
            )
        },
    ) { inner ->
        when (val current = state) {
            ShareReceiverState.Loading -> LoadingBox(modifier = Modifier.fillMaxSize().padding(inner))
            ShareReceiverState.Empty -> EmptyState(
                modifier = Modifier.fillMaxSize().padding(inner),
                onClose = onClose,
            )
            is ShareReceiverState.Failed -> FailureState(
                modifier = Modifier.fillMaxSize().padding(inner),
                message = current.message,
                onClose = onClose,
            )
            is ShareReceiverState.Ready -> ReadyContent(
                modifier = Modifier.fillMaxSize().padding(inner),
                state = current,
                onPickTarget = viewModel::selectTarget,
                onPickStay = viewModel::selectStay,
                onPickType = viewModel::selectType,
                onPickAnchor = viewModel::selectAnchor,
                onPickStartDate = viewModel::selectStartDate,
                onPickDateRange = viewModel::selectDateRange,
                onPickDocument = viewModel::selectDocument,
                onPickDocumentEvidenceType = viewModel::selectDocumentEvidenceType,
                onConfirm = {
                    viewModel.attach { result ->
                        result.onSuccess { attached ->
                            when (attached) {
                                is ShareAttachmentResult.Stay -> onAttachedToStay(attached.stayId)
                                is ShareAttachmentResult.PersonalDocument ->
                                    onAttachedToDocument(attached.documentId)
                            }
                        }
                    }
                },
                onCancel = onClose,
            )
        }
    }
}

@Composable
private fun LoadingBox(modifier: Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text(text = "Looking for a matching stay…", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier, onClose: () -> Unit) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            Text(text = "Nothing to attach", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Share a photo or document from another app to attach it here.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = onClose) { Text("Close") }
        }
    }
}

@Composable
private fun FailureState(modifier: Modifier, message: String, onClose: () -> Unit) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onClose) { Text("Close") }
        }
    }
}

@Composable
@Suppress("LongParameterList", "LongMethod")
private fun ReadyContent(
    modifier: Modifier,
    state: ShareReceiverState.Ready,
    onPickTarget: (ShareTarget) -> Unit,
    onPickStay: (Long) -> Unit,
    onPickType: (EvidenceType) -> Unit,
    onPickAnchor: (ShareAnchor) -> Unit,
    onPickStartDate: (LocalDate?) -> Unit,
    onPickDateRange: (LocalDate?, LocalDate?) -> Unit,
    onPickDocument: (Long) -> Unit,
    onPickDocumentEvidenceType: (PersonalDocumentEvidenceType) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val scroll = rememberScrollState()
    val pickedSuggestion = state.suggestions.firstOrNull { it.stayId == state.selectedStayId }
    val hasExitCrossing = pickedSuggestion?.exitCrossingId != null
    Column(modifier = modifier.verticalScroll(scroll)) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PreviewCard(state = state)
            TargetRow(selected = state.target, onSelect = onPickTarget)

            when (state.target) {
                ShareTarget.Stay -> {
                    EvidenceTypeRow(selected = state.selectedType, onSelect = onPickType)
                    AnchorRow(
                        selected = state.selectedAnchor,
                        hasExit = hasExitCrossing,
                        onSelect = onPickAnchor,
                    )
                    if (state.selectedAnchor == ShareAnchor.Stay) {
                        EvidenceDateRow(
                            type = state.selectedType,
                            start = state.selectedStartDate,
                            end = state.selectedEndDate,
                            onSelectStart = onPickStartDate,
                            onSelectRange = onPickDateRange,
                        )
                    }
                    if (state.suggestions.isNotEmpty()) {
                        SectionLabel("Attach to")
                        state.suggestions.forEachIndexed { index, suggestion ->
                            SuggestionRow(
                                suggestion = suggestion,
                                selected = suggestion.stayId == state.selectedStayId,
                                isTop = index == 0,
                                onClick = { onPickStay(suggestion.stayId) },
                            )
                        }
                    }
                }
                ShareTarget.PersonalDocument -> {
                    DocumentEvidenceTypeRow(
                        selected = state.selectedDocumentEvidenceType,
                        onSelect = onPickDocumentEvidenceType,
                    )
                    if (state.personalDocuments.isEmpty()) {
                        NoDocumentsState()
                    } else {
                        SectionLabel("Attach to")
                        state.personalDocuments.forEach { doc ->
                            DocumentRow(
                                doc = doc,
                                selected = doc.documentId == state.selectedDocumentId,
                                onClick = { onPickDocument(doc.documentId) },
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                OutlinedButton(onClick = onCancel, enabled = !state.busy) { Text("Cancel") }
                Button(
                    enabled = !state.busy && state.canConfirm,
                    onClick = onConfirm,
                ) {
                    Text(if (state.busy) "Attaching…" else "Attach")
                }
            }
        }
    }
}

@Composable
private fun TargetRow(
    selected: ShareTarget,
    onSelect: (ShareTarget) -> Unit,
) {
    SectionLabel("Attach to")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            ShareTarget.Stay to "A stay",
            ShareTarget.PersonalDocument to "A personal document",
        ).forEach { (target, label) ->
            AssistChip(
                onClick = { onSelect(target) },
                label = { Text(label) },
                colors = if (target == selected) {
                    AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                } else {
                    AssistChipDefaults.assistChipColors()
                },
            )
        }
    }
}

@Composable
private fun DocumentEvidenceTypeRow(
    selected: PersonalDocumentEvidenceType,
    onSelect: (PersonalDocumentEvidenceType) -> Unit,
) {
    SectionLabel("Kind of scan")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PersonalDocumentEvidenceType.entries.chunked(3).forEach { rowChoices ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowChoices.forEach { type ->
                    AssistChip(
                        onClick = { onSelect(type) },
                        label = { Text(type.displayLabel()) },
                        colors = if (type == selected) {
                            AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        } else {
                            AssistChipDefaults.assistChipColors()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DocumentRow(
    doc: PersonalDocumentShareUi,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val container = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(container)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(4.dp))
        Text(
            text = countryCodeToFlag(doc.countryCode),
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${doc.typeLabel} · ${doc.countryName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
            )
            doc.documentNumber?.let { number ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = number,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.75f),
                )
            }
        }
    }
}

@Composable
private fun NoDocumentsState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "No documents yet",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Add a passport or ID under the Profile tab first, then share again to attach this file.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PreviewCard(state: ShareReceiverState.Ready) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = labelForMime(state.mimeType),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            state.geotagCountryCode?.let { code ->
                Text(
                    text = "Geotag: ${countryCodeToFlag(code)} ${CountryCatalog.nameFor(code)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun AnchorRow(
    selected: ShareAnchor,
    hasExit: Boolean,
    onSelect: (ShareAnchor) -> Unit,
) {
    SectionLabel("What does this document?")
    val choices = listOf(
        ShareAnchor.Stay to "Day(s) in country",
        ShareAnchor.EntryCrossing to "Border crossing in",
        ShareAnchor.ExitCrossing to "Border crossing out",
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { (anchor, label) ->
            val enabled = anchor != ShareAnchor.ExitCrossing || hasExit
            AssistChip(
                onClick = { if (enabled) onSelect(anchor) },
                enabled = enabled,
                label = { Text(label) },
                colors = if (anchor == selected) {
                    AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                } else {
                    AssistChipDefaults.assistChipColors()
                },
            )
        }
    }
}

@Composable
private fun EvidenceTypeRow(
    selected: EvidenceType,
    onSelect: (EvidenceType) -> Unit,
) {
    SectionLabel("Kind of evidence")
    val choices = listOf(
        EvidenceType.VISUAL,
        EvidenceType.LODGING,
        EvidenceType.DAILY_ACTIVITY,
        EvidenceType.COMMUNICATION,
        EvidenceType.IDENTITY,
        EvidenceType.OTHER,
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.chunked(3).forEach { rowChoices ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowChoices.forEach { type ->
                    AssistChip(
                        onClick = { onSelect(type) },
                        label = { Text(type.displayLabel()) },
                        colors = if (type == selected) {
                            AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        } else {
                            AssistChipDefaults.assistChipColors()
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EvidenceDateRow(
    type: EvidenceType,
    start: LocalDate?,
    end: LocalDate?,
    onSelectStart: (LocalDate?) -> Unit,
    onSelectRange: (LocalDate?, LocalDate?) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    val isRange = type.isDateRangeType()
    SectionLabel(if (isRange) "Date range" else "Date")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .clickable { showPicker = true }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatDateLabel(isRange, start, end),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = formatDateHint(isRange, start, end),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (start != null || end != null) {
            TextButton(onClick = {
                if (isRange) onSelectRange(null, null) else onSelectStart(null)
            }) { Text("Clear") }
        }
    }
    if (showPicker) {
        if (isRange) {
            DateRangePickerDialog(
                initialStart = start,
                initialEnd = end,
                onDismiss = { showPicker = false },
                onConfirm = { newStart, newEnd ->
                    onSelectRange(newStart, newEnd)
                    showPicker = false
                },
            )
        } else {
            SingleDatePickerDialog(
                initial = start,
                onDismiss = { showPicker = false },
                onConfirm = { picked ->
                    onSelectStart(picked)
                    showPicker = false
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SingleDatePickerDialog(
    initial: LocalDate?,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    val initialMs = (initial ?: LocalDate.fromEpochDays(EPOCH_TODAY_GUESS))
        .toEpochDays() * MS_PER_DAY
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMs)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { utcMs ->
                    onConfirm(LocalDate.fromEpochDays((utcMs / MS_PER_DAY).toInt()))
                } ?: onDismiss()
            }) { Text("OK") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRangePickerDialog(
    initialStart: LocalDate?,
    initialEnd: LocalDate?,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, LocalDate) -> Unit,
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStart?.let { it.toEpochDays() * MS_PER_DAY },
        initialSelectedEndDateMillis = initialEnd?.let { it.toEpochDays() * MS_PER_DAY },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedStartDateMillis != null && state.selectedEndDateMillis != null,
                onClick = {
                    val s = state.selectedStartDateMillis
                    val e = state.selectedEndDateMillis
                    if (s != null && e != null) {
                        onConfirm(
                            LocalDate.fromEpochDays((s / MS_PER_DAY).toInt()),
                            LocalDate.fromEpochDays((e / MS_PER_DAY).toInt()),
                        )
                    } else {
                        onDismiss()
                    }
                },
            ) { Text("OK") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    ) {
        DateRangePicker(state = state)
    }
}

private fun formatDateLabel(isRange: Boolean, start: LocalDate?, end: LocalDate?): String = when {
    !isRange -> start?.toString() ?: "No date set"
    start == null && end == null -> "No range set"
    start != null && end != null -> "$start – $end"
    start != null -> "$start – (pick end)"
    else -> "(pick start) – $end"
}

private fun formatDateHint(isRange: Boolean, start: LocalDate?, end: LocalDate?): String = when {
    !isRange && start == null -> "Tap to pick the day this evidence is from"
    !isRange -> "Tap to change"
    isRange && start == null && end == null ->
        "Tap to pick the period this evidence covers"
    else -> "Tap to change"
}

@Composable
private fun SuggestionRow(
    suggestion: ShareSuggestionUi,
    selected: Boolean,
    isTop: Boolean,
    onClick: () -> Unit,
) {
    val container = when {
        selected -> MaterialTheme.colorScheme.primaryContainer
        isTop -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    }
    val contentColor = when {
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(container)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(4.dp))
        Text(
            text = countryCodeToFlag(suggestion.countryCode),
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = suggestion.countryName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                )
                Spacer(Modifier.width(8.dp))
                ConfidenceBadge(suggestion.confidence)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = stayRangeLabel(suggestion),
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.75f),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = suggestion.reason,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
private fun ConfidenceBadge(confidence: SuggestionConfidence) {
    val (label, container, content) = when (confidence) {
        SuggestionConfidence.HIGH -> Triple(
            "Best match",
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.onPrimary,
        )
        SuggestionConfidence.MEDIUM -> Triple(
            "Maybe",
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.onTertiary,
        )
        SuggestionConfidence.LOW -> Triple(
            "Fallback",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = content,
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(container)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
    )
}

private fun stayRangeLabel(suggestion: ShareSuggestionUi): String {
    val start = formatDayMonth(suggestion.entryEpochMs)
    val end = suggestion.exitEpochMs?.let(::formatDayMonth) ?: "now"
    return "$start – $end"
}

private fun labelForMime(mime: String): String = when {
    mime.startsWith("image/") -> "Image"
    mime == "application/pdf" -> "PDF document"
    else -> mime
}

private const val MS_PER_DAY = 86_400_000L
// 2026-01-01 expressed as epoch days — only used as a harmless seed for the
// initial picker position when the user hasn't set a date yet and there's no
// EXIF date either; the picker immediately renders today's date because the
// Material 3 picker snaps to today on first composition regardless.
private const val EPOCH_TODAY_GUESS = 20454
