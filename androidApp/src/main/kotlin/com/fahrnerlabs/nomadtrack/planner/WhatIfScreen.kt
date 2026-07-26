package com.fahrnerlabs.nomadtrack.planner

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.ui.components.AppDatePickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet
import com.fahrnerlabs.nomadtrack.ui.components.PickerField
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.ui.util.pickerMillisToLocalDate
import com.fahrnerlabs.nomadtrack.ui.util.toPickerUtcMillis
import com.fahrnerlabs.nomadtrack.viewmodel.DraftTrip
import com.fahrnerlabs.nomadtrack.viewmodel.WhatIfViewModel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.planner_back
import com.fahrnerlabs.nomadtrack.ui.resources.planner_country
import com.fahrnerlabs.nomadtrack.ui.resources.planner_country_sheet_title
import com.fahrnerlabs.nomadtrack.ui.resources.planner_end
import com.fahrnerlabs.nomadtrack.ui.resources.planner_invalid_country
import com.fahrnerlabs.nomadtrack.ui.resources.planner_invalid_dates
import com.fahrnerlabs.nomadtrack.ui.resources.planner_invalid_range
import com.fahrnerlabs.nomadtrack.ui.resources.planner_pick_country
import com.fahrnerlabs.nomadtrack.ui.resources.planner_pick_date
import com.fahrnerlabs.nomadtrack.ui.resources.planner_start
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_add_button
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_add_section
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_baseline
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_caption
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_commit
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_drafts_section
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_empty
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_remove
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_title
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatIfScreen(
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: WhatIfViewModel = koinViewModel()
    val state by viewModel.state.collectAsState()
    val committed by viewModel.committed.collectAsState()

    LaunchedEffect(committed) { if (committed) onBack() }

    Scaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.planner_whatif_title)) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.planner_back))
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
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(
                text = stringResource(Res.string.planner_whatif_caption),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.savedCount > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = pluralStringResource(Res.plurals.planner_whatif_baseline, state.savedCount, state.savedCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(16.dp))

            state.simulation?.let { simulation ->
                ProjectionCard(simulation)
                Spacer(Modifier.height(20.dp))
            }

            SectionLabel(stringResource(Res.string.planner_whatif_drafts_section))
            Spacer(Modifier.height(8.dp))
            if (state.drafts.isEmpty()) {
                Text(
                    text = stringResource(Res.string.planner_whatif_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                state.drafts.forEachIndexed { index, draft ->
                    DraftRow(draft = draft, onRemove = { viewModel.removeDraft(index) })
                    Spacer(Modifier.height(8.dp))
                }
            }
            Spacer(Modifier.height(20.dp))

            AddDraftForm(onAdd = viewModel::addDraft)

            if (state.drafts.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = viewModel::commit,
                    modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 56.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.planner_whatif_commit),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DraftRow(draft: DraftTrip, onRemove: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(countryCodeToFlag(draft.countryCode), style = MaterialTheme.typography.titleLarge)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = CountryCatalog.nameFor(draft.countryCode),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "${draft.startDate} – ${draft.endDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.planner_whatif_remove))
            }
        }
    }
}

@Composable
private fun AddDraftForm(
    onAdd: (String, kotlinx.datetime.LocalDate, kotlinx.datetime.LocalDate) -> Unit,
) {
    var countryCode by remember { mutableStateOf("") }
    var startMs by remember { mutableStateOf<Long?>(null) }
    var endMs by remember { mutableStateOf<Long?>(null) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var dateField by remember { mutableStateOf<Field?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val invalidCountry = stringResource(Res.string.planner_invalid_country)
    val invalidDates = stringResource(Res.string.planner_invalid_dates)
    val invalidRange = stringResource(Res.string.planner_invalid_range)

    SectionLabel(stringResource(Res.string.planner_whatif_add_section))
    Spacer(Modifier.height(8.dp))
    PickerField(
        label = stringResource(Res.string.planner_country),
        value = countryCode.takeIf { it.isNotBlank() }?.let { CountryCatalog.nameFor(it) },
        placeholder = stringResource(Res.string.planner_pick_country),
        onClick = { showCountryPicker = true },
        leading = if (countryCode.isNotBlank()) {
            { Text(countryCodeToFlag(countryCode), style = MaterialTheme.typography.titleLarge) }
        } else {
            null
        },
    )
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PickerField(
            label = stringResource(Res.string.planner_start),
            value = startMs?.let { formatFullDate(it) },
            placeholder = stringResource(Res.string.planner_pick_date),
            onClick = { dateField = Field.START },
            modifier = Modifier.weight(1f),
        )
        PickerField(
            label = stringResource(Res.string.planner_end),
            value = endMs?.let { formatFullDate(it) },
            placeholder = stringResource(Res.string.planner_pick_date),
            onClick = { dateField = Field.END },
            modifier = Modifier.weight(1f),
        )
    }
    error?.let {
        Spacer(Modifier.height(8.dp))
        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
    Spacer(Modifier.height(12.dp))
    OutlinedButton(
        onClick = {
            val start = startMs?.let(::pickerMillisToLocalDate)
            val end = endMs?.let(::pickerMillisToLocalDate)
            error = when {
                countryCode.isBlank() -> invalidCountry
                start == null || end == null -> invalidDates
                end < start -> invalidRange
                else -> null
            }
            if (error == null) {
                onAdd(countryCode, start!!, end!!)
                countryCode = ""
                startMs = null
                endMs = null
            }
        },
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(Res.string.planner_whatif_add_button)) }

    if (showCountryPicker) {
        CountrySearchSheet(
            currentSelection = countryCode.takeIf { it.isNotBlank() },
            title = stringResource(Res.string.planner_country_sheet_title),
            onDismiss = { showCountryPicker = false },
            onSelect = { picked -> picked?.let { countryCode = it } },
        )
    }
    dateField?.let { field ->
        val current = when (field) {
            Field.START -> startMs
            Field.END -> endMs ?: startMs
        }
        AppDatePickerDialog(
            initialDate = current?.let(::pickerMillisToLocalDate),
            onDismiss = { dateField = null },
            onPicked = { picked ->
                val ms = picked.toPickerUtcMillis()
                when (field) {
                    Field.START -> {
                        startMs = ms
                        if (endMs == null || endMs!! < ms) endMs = ms
                    }
                    Field.END -> endMs = ms
                }
                dateField = null
            },
        )
    }
}

private enum class Field { START, END }
