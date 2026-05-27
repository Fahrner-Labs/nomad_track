package com.fahrnerlabs.nomadtrack.visa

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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_COUNTRIES
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.viewmodel.SaveResult
import com.fahrnerlabs.nomadtrack.viewmodel.VisaEditorViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.VisaFormFields
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val visaDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisaEditorScreen(
    visaId: Long?,
    initialCountryCode: String?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: VisaEditorViewModel = koinViewModel(
        parameters = { parametersOf(visaId, initialCountryCode) },
    )
    val initial by viewModel.initial.collectAsState()
    val result by viewModel.result.collectAsState()

    LaunchedEffect(result) {
        if (result is SaveResult.Saved) onSaved()
    }

    Scaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(if (viewModel.isEditing) "Edit visa" else "Add visa") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        val ready = initial
        if (ready == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { Text("Loading…") }
            return@Scaffold
        }
        EditorForm(
            initial = ready,
            saving = result is SaveResult.Saving,
            errorMessage = (result as? SaveResult.InvalidInput)?.message,
            onSave = viewModel::save,
            innerPadding = innerPadding,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorForm(
    initial: VisaFormFields,
    saving: Boolean,
    errorMessage: String?,
    onSave: (VisaFormFields) -> Unit,
    innerPadding: PaddingValues,
) {
    var countryCode by remember { mutableStateOf(initial.countryCode) }
    var type by remember { mutableStateOf(initial.type) }
    var scope by remember { mutableStateOf(initial.scope) }
    var documentNumber by remember { mutableStateOf(initial.documentNumber) }
    var issuedAt by remember { mutableStateOf(initial.issuedAtEpochMs) }
    var validFrom by remember { mutableStateOf(initial.validFromEpochMs) }
    var validUntil by remember { mutableStateOf(initial.validUntilEpochMs) }
    var maxStayDays by remember { mutableStateOf(initial.maxStayDays) }
    var multiEntry by remember { mutableStateOf(initial.multiEntry) }
    var notes by remember { mutableStateOf(initial.notes) }

    var showCountryPicker by remember { mutableStateOf(false) }
    var dateField by remember { mutableStateOf<DateField?>(null) }
    var typeDropdownOpen by remember { mutableStateOf(false) }

    val countryIsSchengen = countryCode in SCHENGEN_COUNTRIES
    val effectiveScope = if (countryIsSchengen) scope else VisaScope.SINGLE
    val countryLabel = if (effectiveScope == VisaScope.SCHENGEN) "Issuing country *" else "Country *"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        OutlinedTextField(
            value = countryCode.takeIf { it.isNotBlank() }
                ?.let { "$it · ${CountryCatalog.nameFor(it)}" }
                ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(countryLabel) },
            placeholder = { Text("Tap to pick") },
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                TextButton(onClick = { showCountryPicker = true }) { Text("Pick") }
            },
        )
        Spacer(Modifier.height(12.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = type.displayLabel(),
                onValueChange = {},
                readOnly = true,
                label = { Text("Type *") },
                trailingIcon = {
                    TextButton(onClick = { typeDropdownOpen = true }) { Text("Change") }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            DropdownMenu(
                expanded = typeDropdownOpen,
                onDismissRequest = { typeDropdownOpen = false },
            ) {
                VisaType.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.displayLabel()) },
                        onClick = {
                            type = option
                            typeDropdownOpen = false
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (countryIsSchengen) {
            ScopePicker(
                selected = effectiveScope,
                onSelect = { scope = it },
            )
            Spacer(Modifier.height(12.dp))
        }

        OutlinedTextField(
            value = documentNumber,
            onValueChange = { documentNumber = it },
            label = { Text("Document number (optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(
                label = "Valid from *",
                epochMs = validFrom,
                onClick = { dateField = DateField.VALID_FROM },
                modifier = Modifier.weight(1f),
            )
            DateField(
                label = "Valid until *",
                epochMs = validUntil,
                onClick = { dateField = DateField.VALID_UNTIL },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(12.dp))

        DateField(
            label = "Issued at (optional)",
            epochMs = issuedAt,
            onClick = { dateField = DateField.ISSUED_AT },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = maxStayDays,
            onValueChange = { input -> maxStayDays = input.filter { it.isDigit() } },
            label = { Text("Max stay days per entry (optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = multiEntry, onCheckedChange = { multiEntry = it })
            Spacer(Modifier.height(0.dp))
            Text("Multi-entry visa", style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes (optional)") },
            modifier = Modifier.fillMaxWidth().height(120.dp),
        )
        Spacer(Modifier.height(16.dp))

        errorMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(8.dp))
        }

        TextButton(
            onClick = {
                onSave(
                    VisaFormFields(
                        countryCode = countryCode,
                        type = type,
                        scope = effectiveScope,
                        documentNumber = documentNumber,
                        issuedAtEpochMs = issuedAt,
                        validFromEpochMs = validFrom,
                        validUntilEpochMs = validUntil,
                        maxStayDays = maxStayDays,
                        multiEntry = multiEntry,
                        notes = notes,
                    ),
                )
            },
            enabled = !saving,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (saving) "Saving…" else "Save")
        }
    }

    if (showCountryPicker) {
        CountrySearchSheet(
            currentSelection = countryCode.takeIf { it.isNotBlank() },
            title = "Visa country",
            onDismiss = { showCountryPicker = false },
            onSelect = { picked -> picked?.let { countryCode = it } },
        )
    }

    dateField?.let { field ->
        val current = when (field) {
            DateField.VALID_FROM -> validFrom
            DateField.VALID_UNTIL -> validUntil
            DateField.ISSUED_AT -> issuedAt
        }
        VisaDatePickerDialog(
            initialMillis = current,
            onDismiss = { dateField = null },
            onPicked = { picked ->
                when (field) {
                    DateField.VALID_FROM -> validFrom = picked
                    DateField.VALID_UNTIL -> validUntil = picked
                    DateField.ISSUED_AT -> issuedAt = picked
                }
                dateField = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisaDatePickerDialog(
    initialMillis: Long?,
    onDismiss: () -> Unit,
    onPicked: (Long) -> Unit,
) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                pickerState.selectedDateMillis?.let(onPicked) ?: onDismiss()
            }) { Text("OK") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

@Composable
private fun DateField(
    label: String,
    epochMs: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = epochMs?.let { visaDateFormat.format(Date(it)) } ?: "",
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        placeholder = { Text("Tap to pick") },
        trailingIcon = {
            TextButton(onClick = onClick) { Text("Pick") }
        },
        modifier = modifier,
    )
}

@Composable
private fun ScopePicker(selected: VisaScope, onSelect: (VisaScope) -> Unit) {
    Column {
        Text(
            text = "Visa coverage",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        ScopeOption(
            label = "This country only",
            selected = selected == VisaScope.SINGLE,
            onSelect = { onSelect(VisaScope.SINGLE) },
        )
        ScopeOption(
            label = "Whole Schengen area",
            selected = selected == VisaScope.SCHENGEN,
            onSelect = { onSelect(VisaScope.SCHENGEN) },
        )
    }
}

@Composable
private fun ScopeOption(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}

private enum class DateField { VALID_FROM, VALID_UNTIL, ISSUED_AT }
