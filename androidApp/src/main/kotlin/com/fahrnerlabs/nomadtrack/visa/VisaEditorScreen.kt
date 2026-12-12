package com.fahrnerlabs.nomadtrack.visa

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_COUNTRIES
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet
import com.fahrnerlabs.nomadtrack.ui.components.OptionsBottomSheet
import com.fahrnerlabs.nomadtrack.ui.components.PickerField
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.labelRes
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.viewmodel.SaveResult
import com.fahrnerlabs.nomadtrack.viewmodel.VisaEditorViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.VisaFormFields
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.comp_add_visa
import com.fahrnerlabs.nomadtrack.ui.resources.comp_saving
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_back
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_country
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_country_sheet_title
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_coverage
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_coverage_schengen
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_coverage_single
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_document_number_optional
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_editor_title_edit
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_issued_optional
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_issuing_country
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_max_stay_optional
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_multi_entry
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_multi_entry_caption
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_notes
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_notes_placeholder
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_pick_country_placeholder
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_pick_date
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_pick_type
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_save
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_section_about
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_section_limits
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_section_validity
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_type
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_type_sheet_title
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_valid_from
import com.fahrnerlabs.nomadtrack.ui.resources.visadetail_valid_until
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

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
                title = {
                    Text(
                        if (viewModel.isEditing) {
                            stringResource(Res.string.visadetail_editor_title_edit)
                        } else {
                            stringResource(Res.string.comp_add_visa)
                        },
                    )
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.visadetail_back))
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
    val haptic = LocalHapticFeedback.current

    val countryIsSchengen = countryCode in SCHENGEN_COUNTRIES
    val effectiveScope = if (countryIsSchengen) scope else VisaScope.SINGLE
    val countryFieldLabel = if (effectiveScope == VisaScope.SCHENGEN) {
        stringResource(Res.string.visadetail_issuing_country)
    } else {
        stringResource(Res.string.visadetail_country)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .animateContentSize(),
    ) {
        SectionLabel(stringResource(Res.string.visadetail_section_about))
        Spacer(Modifier.height(8.dp))
        PickerField(
            label = countryFieldLabel,
            value = countryCode.takeIf { it.isNotBlank() }
                ?.let { CountryCatalog.nameFor(it) },
            placeholder = stringResource(Res.string.visadetail_pick_country_placeholder),
            onClick = { showCountryPicker = true },
            leading = if (countryCode.isNotBlank()) {
                {
                    Text(
                        text = countryCodeToFlag(countryCode),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            } else {
                null
            },
        )
        Spacer(Modifier.height(12.dp))

        PickerField(
            label = stringResource(Res.string.visadetail_type),
            value = type.displayLabel(),
            placeholder = stringResource(Res.string.visadetail_pick_type),
            onClick = { typeDropdownOpen = true },
        )
        Spacer(Modifier.height(12.dp))

        VisaCoverageSelector(visible = countryIsSchengen, selected = scope, onSelect = { scope = it })

        OutlinedTextField(
            value = documentNumber,
            onValueChange = { documentNumber = it },
            label = { Text(stringResource(Res.string.visadetail_document_number_optional)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(20.dp))

        SectionLabel(stringResource(Res.string.visadetail_section_validity))
        Spacer(Modifier.height(8.dp))
        VisaValidityFields(
            validFrom = validFrom,
            validUntil = validUntil,
            issuedAt = issuedAt,
            onOpenDate = { dateField = it },
        )
        Spacer(Modifier.height(20.dp))

        SectionLabel(stringResource(Res.string.visadetail_section_limits))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = maxStayDays,
            onValueChange = { input -> maxStayDays = input.filter { it.isDigit() } },
            label = { Text(stringResource(Res.string.visadetail_max_stay_optional)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))
        VisaMultiEntryRow(multiEntry = multiEntry, onMultiEntryChange = { multiEntry = it })
        Spacer(Modifier.height(20.dp))

        SectionLabel(stringResource(Res.string.visadetail_notes))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            placeholder = { Text(stringResource(Res.string.visadetail_notes_placeholder)) },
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

        VisaSaveButton(
            saving = saving,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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
        )
        Spacer(Modifier.height(24.dp))
    }

    VisaEditorOverlays(
        state = VisaEditorOverlayState(
            countryCode = countryCode,
            type = type,
            showCountryPicker = showCountryPicker,
            typeDropdownOpen = typeDropdownOpen,
            dateField = dateField,
            validFrom = validFrom,
            validUntil = validUntil,
            issuedAt = issuedAt,
        ),
        actions = VisaEditorOverlayActions(
            onCountryPicked = { picked -> picked?.let { countryCode = it } },
            onCountryPickerDismiss = { showCountryPicker = false },
            onTypePicked = { type = it },
            onTypeDropdownDismiss = { typeDropdownOpen = false },
            onDateFieldDismiss = { dateField = null },
            onDatePicked = { field, picked ->
                when (field) {
                    DateField.VALID_FROM -> validFrom = picked
                    DateField.VALID_UNTIL -> validUntil = picked
                    DateField.ISSUED_AT -> issuedAt = picked
                }
                dateField = null
            },
        ),
    )
}

private enum class DateField { VALID_FROM, VALID_UNTIL, ISSUED_AT }

@Composable
private fun VisaCoverageSelector(
    visible: Boolean,
    selected: VisaScope,
    onSelect: (VisaScope) -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Column {
            Text(
                text = stringResource(Res.string.visadetail_coverage),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selected == VisaScope.SINGLE,
                    onClick = { onSelect(VisaScope.SINGLE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) { Text(stringResource(Res.string.visadetail_coverage_single)) }
                SegmentedButton(
                    selected = selected == VisaScope.SCHENGEN,
                    onClick = { onSelect(VisaScope.SCHENGEN) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) { Text(stringResource(Res.string.visadetail_coverage_schengen)) }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun VisaValidityFields(
    validFrom: Long?,
    validUntil: Long?,
    issuedAt: Long?,
    onOpenDate: (DateField) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PickerField(
            label = stringResource(Res.string.visadetail_valid_from),
            value = validFrom?.let { formatFullDate(it) },
            placeholder = stringResource(Res.string.visadetail_pick_date),
            onClick = { onOpenDate(DateField.VALID_FROM) },
            modifier = Modifier.weight(1f),
        )
        PickerField(
            label = stringResource(Res.string.visadetail_valid_until),
            value = validUntil?.let { formatFullDate(it) },
            placeholder = stringResource(Res.string.visadetail_pick_date),
            onClick = { onOpenDate(DateField.VALID_UNTIL) },
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(12.dp))
    PickerField(
        label = stringResource(Res.string.visadetail_issued_optional),
        value = issuedAt?.let { formatFullDate(it) },
        placeholder = stringResource(Res.string.visadetail_pick_date),
        onClick = { onOpenDate(DateField.ISSUED_AT) },
    )
}

@Composable
private fun VisaMultiEntryRow(multiEntry: Boolean, onMultiEntryChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.visadetail_multi_entry),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = stringResource(Res.string.visadetail_multi_entry_caption),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = multiEntry, onCheckedChange = onMultiEntryChange)
    }
}

@Composable
private fun VisaSaveButton(saving: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !saving,
        modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 56.dp),
    ) {
        Text(
            text = if (saving) {
                stringResource(Res.string.comp_saving)
            } else {
                stringResource(Res.string.visadetail_save)
            },
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

private data class VisaEditorOverlayState(
    val countryCode: String,
    val type: VisaType,
    val showCountryPicker: Boolean,
    val typeDropdownOpen: Boolean,
    val dateField: DateField?,
    val validFrom: Long?,
    val validUntil: Long?,
    val issuedAt: Long?,
)

private data class VisaEditorOverlayActions(
    val onCountryPicked: (String?) -> Unit,
    val onCountryPickerDismiss: () -> Unit,
    val onTypePicked: (VisaType) -> Unit,
    val onTypeDropdownDismiss: () -> Unit,
    val onDateFieldDismiss: () -> Unit,
    val onDatePicked: (DateField, Long) -> Unit,
)

@Composable
private fun VisaEditorOverlays(state: VisaEditorOverlayState, actions: VisaEditorOverlayActions) {
    val countryCode = state.countryCode
    val type = state.type
    val showCountryPicker = state.showCountryPicker
    val typeDropdownOpen = state.typeDropdownOpen
    val dateField = state.dateField
    val validFrom = state.validFrom
    val validUntil = state.validUntil
    val issuedAt = state.issuedAt
    if (typeDropdownOpen) {
        OptionsBottomSheet(
            title = stringResource(Res.string.visadetail_type_sheet_title),
            options = VisaType.entries,
            selected = type,
            labelOf = { stringResource(it.labelRes()) },
            onDismiss = actions.onTypeDropdownDismiss,
            onSelect = actions.onTypePicked,
        )
    }
    if (showCountryPicker) {
        CountrySearchSheet(
            currentSelection = countryCode.takeIf { it.isNotBlank() },
            title = stringResource(Res.string.visadetail_country_sheet_title),
            onDismiss = actions.onCountryPickerDismiss,
            onSelect = actions.onCountryPicked,
        )
    }
    dateField?.let { field ->
        val current = when (field) {
            DateField.VALID_FROM -> validFrom
            DateField.VALID_UNTIL -> validUntil
            DateField.ISSUED_AT -> issuedAt
        }
        AppDatePickerDialog(
            initialDate = current?.let(::pickerMillisToLocalDate),
            onDismiss = actions.onDateFieldDismiss,
            onPicked = { pickedDate -> actions.onDatePicked(field, pickedDate.toPickerUtcMillis()) },
        )
    }
}
