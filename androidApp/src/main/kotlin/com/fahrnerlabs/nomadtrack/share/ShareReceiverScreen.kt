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
import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.ui.components.LabelChip
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.components.AppDatePickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.AppDateRangePickerDialog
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
import com.fahrnerlabs.nomadtrack.domain.model.ShareSuggestionReason
import com.fahrnerlabs.nomadtrack.domain.model.SuggestionConfidence
import kotlinx.datetime.LocalDate
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.ui.util.isDateRangeType
import com.fahrnerlabs.nomadtrack.viewmodel.PersonalDocumentShareUi
import com.fahrnerlabs.nomadtrack.viewmodel.ShareAnchor
import com.fahrnerlabs.nomadtrack.viewmodel.ShareAttachmentResult
import com.fahrnerlabs.nomadtrack.viewmodel.ShareReceiverState
import com.fahrnerlabs.nomadtrack.viewmodel.ShareReceiverViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.ShareSuggestionUi
import com.fahrnerlabs.nomadtrack.viewmodel.ShareTarget
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.comp_cancel
import com.fahrnerlabs.nomadtrack.ui.resources.comp_now
import com.fahrnerlabs.nomadtrack.ui.resources.share_anchor_entry
import com.fahrnerlabs.nomadtrack.ui.resources.share_load_failed
import com.fahrnerlabs.nomadtrack.ui.resources.share_anchor_exit
import com.fahrnerlabs.nomadtrack.ui.resources.share_anchor_question
import com.fahrnerlabs.nomadtrack.ui.resources.share_anchor_stay
import com.fahrnerlabs.nomadtrack.ui.resources.share_attach
import com.fahrnerlabs.nomadtrack.ui.resources.share_attach_to
import com.fahrnerlabs.nomadtrack.ui.resources.share_attaching
import com.fahrnerlabs.nomadtrack.ui.resources.share_clear
import com.fahrnerlabs.nomadtrack.ui.resources.share_close
import com.fahrnerlabs.nomadtrack.ui.resources.share_confidence_best
import com.fahrnerlabs.nomadtrack.ui.resources.share_confidence_fallback
import com.fahrnerlabs.nomadtrack.ui.resources.share_confidence_maybe
import com.fahrnerlabs.nomadtrack.ui.resources.share_empty_body
import com.fahrnerlabs.nomadtrack.ui.resources.share_empty_title
import com.fahrnerlabs.nomadtrack.ui.resources.share_geotag
import com.fahrnerlabs.nomadtrack.ui.resources.share_hint_change
import com.fahrnerlabs.nomadtrack.ui.resources.share_hint_pick_day
import com.fahrnerlabs.nomadtrack.ui.resources.share_hint_pick_period
import com.fahrnerlabs.nomadtrack.ui.resources.share_kind_of_evidence
import com.fahrnerlabs.nomadtrack.ui.resources.share_kind_of_scan
import com.fahrnerlabs.nomadtrack.ui.resources.share_loading_matching_stay
import com.fahrnerlabs.nomadtrack.ui.resources.share_mime_image
import com.fahrnerlabs.nomadtrack.ui.resources.share_mime_pdf
import com.fahrnerlabs.nomadtrack.ui.resources.share_no_date_set
import com.fahrnerlabs.nomadtrack.ui.resources.share_no_documents_body
import com.fahrnerlabs.nomadtrack.ui.resources.share_no_documents_title
import com.fahrnerlabs.nomadtrack.ui.resources.share_no_range_set
import com.fahrnerlabs.nomadtrack.ui.resources.share_range_pick_end
import com.fahrnerlabs.nomadtrack.ui.resources.share_range_pick_start
import com.fahrnerlabs.nomadtrack.ui.resources.share_reason_here_now
import com.fahrnerlabs.nomadtrack.ui.resources.share_reason_here_now_country
import com.fahrnerlabs.nomadtrack.ui.resources.share_reason_open_stay
import com.fahrnerlabs.nomadtrack.ui.resources.share_reason_recent_stay
import com.fahrnerlabs.nomadtrack.ui.resources.share_reason_taken_during_stay
import com.fahrnerlabs.nomadtrack.ui.resources.share_reason_taken_in
import com.fahrnerlabs.nomadtrack.ui.resources.share_reason_visited
import com.fahrnerlabs.nomadtrack.ui.resources.share_section_date
import com.fahrnerlabs.nomadtrack.ui.resources.share_section_date_range
import com.fahrnerlabs.nomadtrack.ui.resources.share_target_document
import com.fahrnerlabs.nomadtrack.ui.resources.share_target_stay
import com.fahrnerlabs.nomadtrack.ui.resources.share_title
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
                title = { Text(stringResource(Res.string.share_title)) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(Res.string.comp_cancel),
                        )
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
            ShareReceiverState.Failed -> FailureState(
                modifier = Modifier.fillMaxSize().padding(inner),
                message = stringResource(Res.string.share_load_failed),
                onClose = onClose,
            )
            is ShareReceiverState.Ready -> ReadyContent(
                modifier = Modifier.fillMaxSize().padding(inner),
                state = current,
                actions = ShareReceiverActions(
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
                ),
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
            Text(
                text = stringResource(Res.string.share_loading_matching_stay),
                style = MaterialTheme.typography.bodyMedium,
            )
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
            Text(
                text = stringResource(Res.string.share_empty_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(Res.string.share_empty_body),
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = onClose) { Text(stringResource(Res.string.share_close)) }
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
            OutlinedButton(onClick = onClose) { Text(stringResource(Res.string.share_close)) }
        }
    }
}

private data class ShareReceiverActions(
    val onPickTarget: (ShareTarget) -> Unit,
    val onPickStay: (Long) -> Unit,
    val onPickType: (EvidenceType) -> Unit,
    val onPickAnchor: (ShareAnchor) -> Unit,
    val onPickStartDate: (LocalDate?) -> Unit,
    val onPickDateRange: (LocalDate?, LocalDate?) -> Unit,
    val onPickDocument: (Long) -> Unit,
    val onPickDocumentEvidenceType: (PersonalDocumentEvidenceType) -> Unit,
    val onConfirm: () -> Unit,
    val onCancel: () -> Unit,
)

@Composable
private fun ReadyContent(
    modifier: Modifier,
    state: ShareReceiverState.Ready,
    actions: ShareReceiverActions,
) {
    val onPickTarget = actions.onPickTarget
    val onPickStay = actions.onPickStay
    val onPickType = actions.onPickType
    val onPickAnchor = actions.onPickAnchor
    val onPickStartDate = actions.onPickStartDate
    val onPickDateRange = actions.onPickDateRange
    val onPickDocument = actions.onPickDocument
    val onPickDocumentEvidenceType = actions.onPickDocumentEvidenceType
    val onConfirm = actions.onConfirm
    val onCancel = actions.onCancel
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
                        SectionLabel(stringResource(Res.string.share_attach_to))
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
                        SectionLabel(stringResource(Res.string.share_attach_to))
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
                OutlinedButton(onClick = onCancel, enabled = !state.busy) {
                    Text(stringResource(Res.string.comp_cancel))
                }
                Button(
                    enabled = !state.busy && state.canConfirm,
                    onClick = onConfirm,
                ) {
                    Text(
                        if (state.busy) {
                            stringResource(Res.string.share_attaching)
                        } else {
                            stringResource(Res.string.share_attach)
                        },
                    )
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
    SectionLabel(stringResource(Res.string.share_attach_to))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            ShareTarget.Stay to stringResource(Res.string.share_target_stay),
            ShareTarget.PersonalDocument to stringResource(Res.string.share_target_document),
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
    SectionLabel(stringResource(Res.string.share_kind_of_scan))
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
        MaterialTheme.colorScheme.surfaceContainerLow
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
                text = "${doc.type.displayLabel()} · ${doc.countryName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
            )
            doc.documentNumber?.let { number ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = number,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.share_no_documents_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(Res.string.share_no_documents_body),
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
                    text = stringResource(
                        Res.string.share_geotag,
                        countryCodeToFlag(code),
                        CountryCatalog.nameFor(code),
                    ),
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
    SectionLabel(stringResource(Res.string.share_anchor_question))
    val choices = listOf(
        ShareAnchor.Stay to stringResource(Res.string.share_anchor_stay),
        ShareAnchor.EntryCrossing to stringResource(Res.string.share_anchor_entry),
        ShareAnchor.ExitCrossing to stringResource(Res.string.share_anchor_exit),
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
    SectionLabel(stringResource(Res.string.share_kind_of_evidence))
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
    SectionLabel(
        if (isRange) {
            stringResource(Res.string.share_section_date_range)
        } else {
            stringResource(Res.string.share_section_date)
        },
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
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
            }) { Text(stringResource(Res.string.share_clear)) }
        }
    }
    if (showPicker) {
        if (isRange) {
            AppDateRangePickerDialog(
                initialStart = start,
                initialEnd = end,
                onDismiss = { showPicker = false },
                onPicked = { newStart, newEnd ->
                    onSelectRange(newStart, newEnd)
                    showPicker = false
                },
            )
        } else {
            AppDatePickerDialog(
                initialDate = start,
                onDismiss = { showPicker = false },
                onPicked = { picked ->
                    onSelectStart(picked)
                    showPicker = false
                },
            )
        }
    }
}

@Composable
private fun formatDateLabel(isRange: Boolean, start: LocalDate?, end: LocalDate?): String = when {
    !isRange -> start?.toString() ?: stringResource(Res.string.share_no_date_set)
    start == null && end == null -> stringResource(Res.string.share_no_range_set)
    start != null && end != null -> "$start – $end"
    start != null -> stringResource(Res.string.share_range_pick_end, start)
    else -> stringResource(Res.string.share_range_pick_start, end.toString())
}

@Composable
private fun formatDateHint(isRange: Boolean, start: LocalDate?, end: LocalDate?): String = when {
    !isRange && start == null -> stringResource(Res.string.share_hint_pick_day)
    !isRange -> stringResource(Res.string.share_hint_change)
    isRange && start == null && end == null ->
        stringResource(Res.string.share_hint_pick_period)
    else -> stringResource(Res.string.share_hint_change)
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
        isTop -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = reasonLabel(suggestion.reason),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ConfidenceBadge(confidence: SuggestionConfidence) {
    val (label, container, content) = when (confidence) {
        SuggestionConfidence.HIGH -> Triple(
            stringResource(Res.string.share_confidence_best),
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.onPrimary,
        )
        SuggestionConfidence.MEDIUM -> Triple(
            stringResource(Res.string.share_confidence_maybe),
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.onTertiary,
        )
        SuggestionConfidence.LOW -> Triple(
            stringResource(Res.string.share_confidence_fallback),
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    LabelChip(
        text = label,
        container = container,
        content = content,
        shape = RoundedCornerShape(percent = 50),
    )
}

@Composable
private fun stayRangeLabel(suggestion: ShareSuggestionUi): String {
    val start = formatDayMonth(suggestion.entryEpochMs)
    val end = suggestion.exitEpochMs?.let(::formatDayMonth)
        ?: stringResource(Res.string.comp_now)
    return "$start – $end"
}

@Composable
private fun reasonLabel(reason: ShareSuggestionReason): String = when (reason) {
    is ShareSuggestionReason.TakenInCountry -> stringResource(
        Res.string.share_reason_taken_in,
        formatFullDate(reason.takenAt.toEpochMilliseconds()),
        reason.countryCode,
    )
    is ShareSuggestionReason.HereNowIn ->
        stringResource(Res.string.share_reason_here_now_country, reason.countryCode)
    ShareSuggestionReason.HereNow ->
        stringResource(Res.string.share_reason_here_now)
    ShareSuggestionReason.TakenDuringStay ->
        stringResource(Res.string.share_reason_taken_during_stay)
    is ShareSuggestionReason.Visited ->
        stringResource(Res.string.share_reason_visited, reason.countryCode)
    ShareSuggestionReason.CurrentlyOpenStay ->
        stringResource(Res.string.share_reason_open_stay)
    ShareSuggestionReason.RecentStay ->
        stringResource(Res.string.share_reason_recent_stay)
}

@Composable
private fun labelForMime(mime: String): String = when {
    mime.startsWith("image/") -> stringResource(Res.string.share_mime_image)
    mime == "application/pdf" -> stringResource(Res.string.share_mime_pdf)
    else -> mime
}
