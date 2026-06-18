package com.fahrnerlabs.nomadtrack.profile

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet
import com.fahrnerlabs.nomadtrack.ui.components.OptionsBottomSheet
import com.fahrnerlabs.nomadtrack.ui.components.PickerField
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.viewmodel.PersonalDocumentEditorViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.PersonalDocumentFormFields
import com.fahrnerlabs.nomadtrack.viewmodel.SaveResult
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalDocumentEditorScreen(
    documentId: Long?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: PersonalDocumentEditorViewModel =
        koinViewModel(parameters = { parametersOf(documentId) })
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
                title = { Text(if (viewModel.isEditing) "Edit document" else "Add document") },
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
            ) { CircularProgressIndicator() }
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
@Suppress("LongMethod")
private fun EditorForm(
    initial: PersonalDocumentFormFields,
    saving: Boolean,
    errorMessage: String?,
    onSave: (PersonalDocumentFormFields) -> Unit,
    innerPadding: PaddingValues,
) {
    var type by remember { mutableStateOf(initial.type) }
    var countryCode by remember { mutableStateOf(initial.countryCode) }
    var documentNumber by remember { mutableStateOf(initial.documentNumber) }
    var fullName by remember { mutableStateOf(initial.fullName) }
    var nationalityCode by remember { mutableStateOf(initial.nationality) }
    var issuedAt by remember { mutableStateOf(initial.issuedAtEpochMs) }
    var validUntil by remember { mutableStateOf(initial.validUntilEpochMs) }
    var notes by remember { mutableStateOf(initial.notes) }

    var showCountryPicker by remember { mutableStateOf(false) }
    var showNationalityPicker by remember { mutableStateOf(false) }
    var typeDropdownOpen by remember { mutableStateOf(false) }
    var dateField by remember { mutableStateOf<DateField?>(null) }
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .animateContentSize(),
    ) {
        SectionLabel("Document")
        Spacer(Modifier.height(8.dp))
        PickerField(
            label = "Type",
            value = type.displayLabel(),
            placeholder = "Pick a document type",
            onClick = { typeDropdownOpen = true },
        )
        Spacer(Modifier.height(12.dp))
        PickerField(
            label = "Issuing country",
            value = countryCode.takeIf { it.isNotBlank() }
                ?.let { CountryCatalog.nameFor(it) },
            placeholder = "Tap to pick a country",
            onClick = { showCountryPicker = true },
            leading = if (countryCode.isNotBlank()) {
                { Text(text = countryCodeToFlag(countryCode), style = MaterialTheme.typography.titleLarge) }
            } else {
                null
            },
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = documentNumber,
            onValueChange = { documentNumber = it },
            label = { Text("Document number (optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(20.dp))

        SectionLabel("Holder")
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Full name (optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))
        PickerField(
            label = "Nationality (optional)",
            value = nationalityCode.takeIf { it.isNotBlank() }
                ?.let { CountryCatalog.nameFor(it) },
            placeholder = "Same as issuing country",
            onClick = { showNationalityPicker = true },
            leading = if (nationalityCode.isNotBlank()) {
                { Text(text = countryCodeToFlag(nationalityCode), style = MaterialTheme.typography.titleLarge) }
            } else {
                null
            },
        )
        Spacer(Modifier.height(20.dp))

        SectionLabel("Validity")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PickerField(
                label = "Issued (optional)",
                value = issuedAt?.let { formatFullDate(it) },
                placeholder = "Pick date",
                onClick = { dateField = DateField.ISSUED_AT },
                modifier = Modifier.weight(1f),
            )
            PickerField(
                label = "Valid until (optional)",
                value = validUntil?.let { formatFullDate(it) },
                placeholder = "Pick date",
                onClick = { dateField = DateField.VALID_UNTIL },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(20.dp))

        SectionLabel("Notes")
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            placeholder = { Text("e.g. issued at consulate, replacement for stolen passport") },
            modifier = Modifier.fillMaxWidth().height(128.dp),
            minLines = 4,
        )
        Spacer(Modifier.height(24.dp))

        errorMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(12.dp))
        }

        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onSave(
                    PersonalDocumentFormFields(
                        type = type,
                        countryCode = countryCode,
                        documentNumber = documentNumber,
                        fullName = fullName,
                        nationality = nationalityCode,
                        issuedAtEpochMs = issuedAt,
                        validUntilEpochMs = validUntil,
                        notes = notes,
                    ),
                )
            },
            enabled = !saving,
            modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 56.dp),
        ) {
            Text(
                text = if (saving) "Saving…" else "Save document",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(Modifier.height(24.dp))
    }

    if (typeDropdownOpen) {
        OptionsBottomSheet(
            title = "Document type",
            options = PersonalDocumentType.entries,
            selected = type,
            labelOf = { it.displayLabel() },
            onDismiss = { typeDropdownOpen = false },
            onSelect = { type = it },
        )
    }

    if (showCountryPicker) {
        CountrySearchSheet(
            currentSelection = countryCode.takeIf { it.isNotBlank() },
            title = "Issuing country",
            onDismiss = { showCountryPicker = false },
            onSelect = { picked -> picked?.let { countryCode = it } },
        )
    }

    if (showNationalityPicker) {
        CountrySearchSheet(
            currentSelection = nationalityCode.takeIf { it.isNotBlank() },
            title = "Nationality",
            onDismiss = { showNationalityPicker = false },
            onSelect = { picked -> picked?.let { nationalityCode = it } },
        )
    }

    dateField?.let { field ->
        val current = when (field) {
            DateField.VALID_UNTIL -> validUntil
            DateField.ISSUED_AT -> issuedAt
        }
        DocumentDatePickerDialog(
            initialMillis = current,
            onDismiss = { dateField = null },
            onPicked = { picked ->
                when (field) {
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
private fun DocumentDatePickerDialog(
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

private enum class DateField { ISSUED_AT, VALID_UNTIL }
