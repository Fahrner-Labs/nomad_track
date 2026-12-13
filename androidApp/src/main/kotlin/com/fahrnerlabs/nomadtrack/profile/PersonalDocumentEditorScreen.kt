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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.ui.components.AppDatePickerDialog
import com.fahrnerlabs.nomadtrack.ui.util.pickerMillisToLocalDate
import com.fahrnerlabs.nomadtrack.ui.util.toPickerUtcMillis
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
import com.fahrnerlabs.nomadtrack.ui.util.labelRes
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.viewmodel.PersonalDocumentEditorViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.PersonalDocumentFormFields
import com.fahrnerlabs.nomadtrack.viewmodel.SaveResult
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.comp_saving
import com.fahrnerlabs.nomadtrack.ui.resources.documents_back
import com.fahrnerlabs.nomadtrack.ui.resources.documents_document_number_optional
import com.fahrnerlabs.nomadtrack.ui.resources.documents_editor_title_add
import com.fahrnerlabs.nomadtrack.ui.resources.documents_editor_title_edit
import com.fahrnerlabs.nomadtrack.ui.resources.documents_full_name_optional
import com.fahrnerlabs.nomadtrack.ui.resources.documents_issued_optional
import com.fahrnerlabs.nomadtrack.ui.resources.documents_issuing_country
import com.fahrnerlabs.nomadtrack.ui.resources.documents_nationality
import com.fahrnerlabs.nomadtrack.ui.resources.documents_nationality_optional
import com.fahrnerlabs.nomadtrack.ui.resources.documents_nationality_placeholder
import com.fahrnerlabs.nomadtrack.ui.resources.documents_notes
import com.fahrnerlabs.nomadtrack.ui.resources.documents_notes_placeholder
import com.fahrnerlabs.nomadtrack.ui.resources.documents_pick_country_placeholder
import com.fahrnerlabs.nomadtrack.ui.resources.documents_pick_date
import com.fahrnerlabs.nomadtrack.ui.resources.documents_pick_type
import com.fahrnerlabs.nomadtrack.ui.resources.documents_save
import com.fahrnerlabs.nomadtrack.ui.resources.documents_section_document
import com.fahrnerlabs.nomadtrack.ui.resources.documents_section_holder
import com.fahrnerlabs.nomadtrack.ui.resources.documents_section_validity
import com.fahrnerlabs.nomadtrack.ui.resources.documents_type
import com.fahrnerlabs.nomadtrack.ui.resources.documents_type_sheet_title
import com.fahrnerlabs.nomadtrack.ui.resources.documents_valid_until_optional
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
                title = {
                    Text(
                        if (viewModel.isEditing) {
                            stringResource(Res.string.documents_editor_title_edit)
                        } else {
                            stringResource(Res.string.documents_editor_title_add)
                        },
                    )
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.documents_back))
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
        PersonalDocumentDetailsSection(
            type = type,
            countryCode = countryCode,
            documentNumber = documentNumber,
            onOpenType = { typeDropdownOpen = true },
            onOpenCountry = { showCountryPicker = true },
            onDocumentNumberChange = { documentNumber = it },
        )

        PersonalDocumentHolderSection(
            fullName = fullName,
            nationalityCode = nationalityCode,
            onFullNameChange = { fullName = it },
            onOpenNationality = { showNationalityPicker = true },
        )

        PersonalDocumentValiditySection(
            issuedAt = issuedAt,
            validUntil = validUntil,
            onOpenDate = { dateField = it },
        )

        PersonalDocumentNotesSection(notes = notes, onNotesChange = { notes = it })

        errorMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(12.dp))
        }

        PersonalDocumentSaveButton(
            saving = saving,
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
        )
        Spacer(Modifier.height(24.dp))
    }

    if (typeDropdownOpen) {
        OptionsBottomSheet(
            title = stringResource(Res.string.documents_type_sheet_title),
            options = PersonalDocumentType.entries,
            selected = type,
            labelOf = { stringResource(it.labelRes()) },
            onDismiss = { typeDropdownOpen = false },
            onSelect = { type = it },
        )
    }

    if (showCountryPicker) {
        CountrySearchSheet(
            currentSelection = countryCode.takeIf { it.isNotBlank() },
            title = stringResource(Res.string.documents_issuing_country),
            onDismiss = { showCountryPicker = false },
            onSelect = { picked -> picked?.let { countryCode = it } },
        )
    }

    if (showNationalityPicker) {
        CountrySearchSheet(
            currentSelection = nationalityCode.takeIf { it.isNotBlank() },
            title = stringResource(Res.string.documents_nationality),
            onDismiss = { showNationalityPicker = false },
            onSelect = { picked -> picked?.let { nationalityCode = it } },
        )
    }

    dateField?.let { field ->
        val current = when (field) {
            DateField.VALID_UNTIL -> validUntil
            DateField.ISSUED_AT -> issuedAt
        }
        AppDatePickerDialog(
            initialDate = current?.let(::pickerMillisToLocalDate),
            onDismiss = { dateField = null },
            onPicked = { pickedDate ->
                val picked = pickedDate.toPickerUtcMillis()
                when (field) {
                    DateField.VALID_UNTIL -> validUntil = picked
                    DateField.ISSUED_AT -> issuedAt = picked
                }
                dateField = null
            },
        )
    }
}

private enum class DateField { ISSUED_AT, VALID_UNTIL }

@Composable
private fun PersonalDocumentDetailsSection(
    type: PersonalDocumentType,
    countryCode: String,
    documentNumber: String,
    onOpenType: () -> Unit,
    onOpenCountry: () -> Unit,
    onDocumentNumberChange: (String) -> Unit,
) {
    SectionLabel(stringResource(Res.string.documents_section_document))
    Spacer(Modifier.height(8.dp))
    PickerField(
        label = stringResource(Res.string.documents_type),
        value = type.displayLabel(),
        placeholder = stringResource(Res.string.documents_pick_type),
        onClick = onOpenType,
    )
    Spacer(Modifier.height(12.dp))
    PickerField(
        label = stringResource(Res.string.documents_issuing_country),
        value = countryCode.takeIf { it.isNotBlank() }
            ?.let { CountryCatalog.nameFor(it) },
        placeholder = stringResource(Res.string.documents_pick_country_placeholder),
        onClick = onOpenCountry,
        leading = if (countryCode.isNotBlank()) {
            { Text(text = countryCodeToFlag(countryCode), style = MaterialTheme.typography.titleLarge) }
        } else {
            null
        },
    )
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        value = documentNumber,
        onValueChange = onDocumentNumberChange,
        label = { Text(stringResource(Res.string.documents_document_number_optional)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun PersonalDocumentHolderSection(
    fullName: String,
    nationalityCode: String,
    onFullNameChange: (String) -> Unit,
    onOpenNationality: () -> Unit,
) {
    SectionLabel(stringResource(Res.string.documents_section_holder))
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
        value = fullName,
        onValueChange = onFullNameChange,
        label = { Text(stringResource(Res.string.documents_full_name_optional)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
    Spacer(Modifier.height(12.dp))
    PickerField(
        label = stringResource(Res.string.documents_nationality_optional),
        value = nationalityCode.takeIf { it.isNotBlank() }
            ?.let { CountryCatalog.nameFor(it) },
        placeholder = stringResource(Res.string.documents_nationality_placeholder),
        onClick = onOpenNationality,
        leading = if (nationalityCode.isNotBlank()) {
            { Text(text = countryCodeToFlag(nationalityCode), style = MaterialTheme.typography.titleLarge) }
        } else {
            null
        },
    )
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun PersonalDocumentValiditySection(
    issuedAt: Long?,
    validUntil: Long?,
    onOpenDate: (DateField) -> Unit,
) {
    SectionLabel(stringResource(Res.string.documents_section_validity))
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PickerField(
            label = stringResource(Res.string.documents_issued_optional),
            value = issuedAt?.let { formatFullDate(it) },
            placeholder = stringResource(Res.string.documents_pick_date),
            onClick = { onOpenDate(DateField.ISSUED_AT) },
            modifier = Modifier.weight(1f),
        )
        PickerField(
            label = stringResource(Res.string.documents_valid_until_optional),
            value = validUntil?.let { formatFullDate(it) },
            placeholder = stringResource(Res.string.documents_pick_date),
            onClick = { onOpenDate(DateField.VALID_UNTIL) },
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun PersonalDocumentNotesSection(notes: String, onNotesChange: (String) -> Unit) {
    SectionLabel(stringResource(Res.string.documents_notes))
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
        value = notes,
        onValueChange = onNotesChange,
        placeholder = { Text(stringResource(Res.string.documents_notes_placeholder)) },
        modifier = Modifier.fillMaxWidth().height(128.dp),
        minLines = 4,
    )
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun PersonalDocumentSaveButton(saving: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !saving,
        modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 56.dp),
    ) {
        Text(
            text = if (saving) {
                stringResource(Res.string.comp_saving)
            } else {
                stringResource(Res.string.documents_save)
            },
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
