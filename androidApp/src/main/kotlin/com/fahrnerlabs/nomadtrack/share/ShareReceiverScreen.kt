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
import com.fahrnerlabs.nomadtrack.domain.model.SuggestionConfidence
import kotlinx.datetime.LocalDate
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import com.fahrnerlabs.nomadtrack.viewmodel.ShareReceiverState
import com.fahrnerlabs.nomadtrack.viewmodel.ShareReceiverViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.ShareSuggestionUi
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareReceiverScreen(
    onClose: () -> Unit,
    onAttached: (stayId: Long) -> Unit,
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
                title = { Text("Attach to a stay") },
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
                onPickStay = viewModel::selectStay,
                onPickType = viewModel::selectType,
                onPickDate = viewModel::selectDate,
                onConfirm = {
                    viewModel.attach { result ->
                        result.onSuccess { onAttached(current.selectedStayId ?: return@onSuccess) }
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
private fun ReadyContent(
    modifier: Modifier,
    state: ShareReceiverState.Ready,
    onPickStay: (Long) -> Unit,
    onPickType: (EvidenceType) -> Unit,
    onPickDate: (LocalDate?) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val scroll = rememberScrollState()
    Column(modifier = modifier.verticalScroll(scroll)) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PreviewCard(state = state)
            EvidenceTypeRow(selected = state.selectedType, onSelect = onPickType)
            EvidenceDateRow(selected = state.selectedDate, onSelect = onPickDate)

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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                OutlinedButton(onClick = onCancel, enabled = !state.busy) { Text("Cancel") }
                Button(
                    enabled = !state.busy && state.selectedStayId != null,
                    onClick = onConfirm,
                ) {
                    Text(if (state.busy) "Attaching…" else "Attach")
                }
            }
        }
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
private fun EvidenceTypeRow(
    selected: EvidenceType,
    onSelect: (EvidenceType) -> Unit,
) {
    SectionLabel("Kind of evidence")
    val choices = listOf(
        EvidenceType.PHOTO,
        EvidenceType.PASSPORT_STAMP,
        EvidenceType.BOARDING_PASS,
        EvidenceType.HOTEL_BOOKING,
        EvidenceType.RECEIPT,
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
    selected: LocalDate?,
    onSelect: (LocalDate?) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    SectionLabel("Date")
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
                text = selected?.toString() ?: "No date set",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (selected == null) {
                    "Tap to pick the day this evidence is from"
                } else {
                    "Tap to change"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (selected != null) {
            TextButton(onClick = { onSelect(null) }) { Text("Clear") }
        }
    }
    if (showPicker) {
        val initialMs = (selected ?: LocalDate.fromEpochDays(EPOCH_TODAY_GUESS))
            .toEpochDays() * MS_PER_DAY
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMs)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { utcMs ->
                        onSelect(LocalDate.fromEpochDays((utcMs / MS_PER_DAY).toInt()))
                    }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = state)
        }
    }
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
