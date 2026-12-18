package com.fahrnerlabs.nomadtrack.visa

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_COUNTRIES
import com.fahrnerlabs.nomadtrack.ui.components.AppDatePickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.NomadSegmentedField
import com.fahrnerlabs.nomadtrack.ui.components.NomadSwitchRow
import com.fahrnerlabs.nomadtrack.ui.components.NomadTextField
import com.fahrnerlabs.nomadtrack.ui.components.OptionsBottomSheet
import com.fahrnerlabs.nomadtrack.ui.components.PickerField
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeaderNavigation
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import com.fahrnerlabs.nomadtrack.ui.screens.EditorErrorMessage
import com.fahrnerlabs.nomadtrack.ui.screens.EditorErrorSummary
import com.fahrnerlabs.nomadtrack.ui.screens.EditorSaveBar
import com.fahrnerlabs.nomadtrack.ui.screens.FormSection
import com.fahrnerlabs.nomadtrack.ui.screens.KitCard
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.ui.util.labelRes
import com.fahrnerlabs.nomadtrack.ui.util.pickerMillisToLocalDate
import com.fahrnerlabs.nomadtrack.ui.util.toPickerUtcMillis
import com.fahrnerlabs.nomadtrack.viewmodel.SaveResult
import com.fahrnerlabs.nomadtrack.viewmodel.VisaEditorViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.VisaFormFields
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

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

    val ready = initial
    if (ready == null) {
        ScreenScaffold(
            modifier = modifier.padding(contentPadding),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                ScreenHeader.Pushed(
                    title = editorTitle(viewModel.isEditing),
                    onNavigationClick = onBack,
                    navigation = ScreenHeaderNavigation.Close,
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
        }
    } else {
        VisaEditorContent(
            initial = ready,
            isEditing = viewModel.isEditing,
            saving = result is SaveResult.Saving,
            errorMessage = (result as? SaveResult.Failed)?.message,
            onBack = onBack,
            onSave = viewModel::save,
            modifier = modifier,
            contentPadding = contentPadding,
        )
    }
}

@Composable
private fun editorTitle(isEditing: Boolean): String = if (isEditing) {
    stringResource(R.string.visadetail_editor_title_edit)
} else {
    stringResource(R.string.comp_add_visa)
}

@Suppress("LongParameterList", "LongMethod")
@Composable
internal fun VisaEditorContent(
    initial: VisaFormFields,
    isEditing: Boolean,
    saving: Boolean,
    @StringRes errorMessage: Int?,
    onBack: () -> Unit,
    onSave: (VisaFormFields) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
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
    var showValidation by remember { mutableStateOf(false) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var dateField by remember { mutableStateOf<DateField?>(null) }
    var typeSheetOpen by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    val fromValue = validFrom
    val untilValue = validUntil
    val errors = visaFieldErrors(countryCode, fromValue, untilValue)
    val errorCount = errors.count
    val countryErrorText = validationErrorText(showValidation, errors.country)
    val validFromErrorText = validationErrorText(showValidation, errors.validFrom)
    val validUntilErrorText = validationErrorText(showValidation, errors.validUntil)
    val countryIsSchengen = countryCode in SCHENGEN_COUNTRIES
    val effectiveScope = if (countryIsSchengen) scope else VisaScope.SINGLE
    val countryFieldLabel = if (effectiveScope == VisaScope.SCHENGEN) {
        stringResource(R.string.visadetail_issuing_country)
    } else {
        stringResource(R.string.visadetail_country)
    }

    ScreenScaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = editorTitle(isEditing),
                onNavigationClick = onBack,
                navigation = ScreenHeaderNavigation.Close,
            )
        },
        bottomBar = {
            EditorSaveBar(
                saving = saving,
                saveLabel = stringResource(R.string.visadetail_save),
                onClick = {
                    showValidation = true
                    if (errors.isEmpty) {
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
                    }
                },
                testTag = "visa_save_button",
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
        ) {
            if (showValidation && errorCount > 0) {
                EditorErrorSummary(
                    title = pluralStringResource(
                        R.plurals.visadetail_errors_title,
                        errorCount,
                        errorCount,
                    ),
                    body = pluralStringResource(
                        R.plurals.visadetail_errors_body,
                        errorCount,
                        errorCount,
                    ),
                )
                Spacer(Modifier.height(16.dp))
            }
            errorMessage?.let {
                EditorErrorMessage(message = stringResource(it))
                Spacer(Modifier.height(16.dp))
            }
            FormSection(title = stringResource(R.string.visadetail_section_about)) {
                PickerField(
                    label = countryFieldLabel,
                    value = countryCode.takeIf { it.isNotBlank() }
                        ?.let { CountryCatalog.nameFor(it) },
                    placeholder = stringResource(R.string.visadetail_pick_country_placeholder),
                    onClick = { showCountryPicker = true },
                    leading = if (countryCode.isNotBlank()) {
                        { CountryBadge(countryCode = countryCode, size = 40.dp) }
                    } else {
                        null
                    },
                    trailingIcon = NomadIcons.ChevronDown,
                    error = countryErrorText,
                )
                Spacer(Modifier.height(12.dp))
                PickerField(
                    label = stringResource(R.string.visadetail_type),
                    value = type.displayLabel(),
                    placeholder = stringResource(R.string.visadetail_pick_type),
                    onClick = { typeSheetOpen = true },
                    trailingIcon = NomadIcons.ChevronDown,
                )
                if (countryIsSchengen) {
                    Spacer(Modifier.height(12.dp))
                    NomadSegmentedField(
                        label = stringResource(R.string.visadetail_coverage),
                        options = listOf(VisaScope.SINGLE, VisaScope.SCHENGEN),
                        selected = effectiveScope,
                        onSelect = { scope = it },
                        optionLabel = { option -> coverageLabel(option) },
                    )
                }
                Spacer(Modifier.height(12.dp))
                NomadTextField(
                    label = stringResource(R.string.visadetail_document_number_optional),
                    value = documentNumber,
                    onValueChange = { documentNumber = it },
                    placeholder = stringResource(R.string.visadetail_document_number_placeholder),
                )
            }
            Spacer(Modifier.height(20.dp))
            FormSection(title = stringResource(R.string.visadetail_section_validity)) {
                PickerField(
                    label = stringResource(R.string.visadetail_valid_from),
                    value = validFrom?.let { formatFullDate(it) },
                    placeholder = stringResource(R.string.visadetail_pick_date),
                    onClick = { dateField = DateField.VALID_FROM },
                    trailingIcon = NomadIcons.CalendarDays,
                    error = validFromErrorText,
                )
                Spacer(Modifier.height(12.dp))
                PickerField(
                    label = stringResource(R.string.visadetail_valid_until),
                    value = validUntil?.let { formatFullDate(it) },
                    placeholder = stringResource(R.string.visadetail_pick_date),
                    onClick = { dateField = DateField.VALID_UNTIL },
                    trailingIcon = NomadIcons.CalendarDays,
                    error = validUntilErrorText,
                )
                Spacer(Modifier.height(12.dp))
                PickerField(
                    label = stringResource(R.string.visadetail_issued_optional),
                    value = issuedAt?.let { formatFullDate(it) },
                    placeholder = stringResource(R.string.visadetail_pick_date),
                    onClick = { dateField = DateField.ISSUED_AT },
                    trailingIcon = NomadIcons.CalendarDays,
                )
            }
            Spacer(Modifier.height(20.dp))
            FormSection(title = stringResource(R.string.visadetail_section_limits)) {
                NomadTextField(
                    label = stringResource(R.string.visadetail_max_stay_optional),
                    value = maxStayDays,
                    onValueChange = { input -> maxStayDays = input.filter { it.isDigit() } },
                    placeholder = stringResource(R.string.visadetail_max_stay_placeholder),
                )
                Spacer(Modifier.height(12.dp))
                KitCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)) {
                    NomadSwitchRow(
                        title = stringResource(R.string.visadetail_multi_entry),
                        subtitle = stringResource(R.string.visadetail_multi_entry_caption),
                        checked = multiEntry,
                        onCheckedChange = { multiEntry = it },
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            FormSection(title = stringResource(R.string.visadetail_notes)) {
                NomadTextField(
                    label = stringResource(R.string.visadetail_notes),
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = stringResource(R.string.visadetail_notes_placeholder),
                    minLines = 4,
                )
            }
        }
    }

    VisaEditorOverlays(
        state = VisaEditorOverlayState(
            countryCode = countryCode,
            type = type,
            showCountryPicker = showCountryPicker,
            typeSheetOpen = typeSheetOpen,
            dateField = dateField,
            issuedAt = issuedAt,
            validFrom = validFrom,
            validUntil = validUntil,
        ),
        actions = VisaEditorOverlayActions(
            onCountryPicked = { picked -> picked?.let { countryCode = it } },
            onCountryPickerDismiss = { showCountryPicker = false },
            onTypePicked = { type = it },
            onTypeSheetDismiss = { typeSheetOpen = false },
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

private data class VisaFieldErrors(
    @StringRes val country: Int? = null,
    @StringRes val validFrom: Int? = null,
    @StringRes val validUntil: Int? = null,
) {
    val count: Int get() = listOfNotNull(country, validFrom, validUntil).size
    val isEmpty: Boolean get() = count == 0
}

private fun visaFieldErrors(
    countryCode: String,
    validFrom: Long?,
    validUntil: Long?,
): VisaFieldErrors = VisaFieldErrors(
    country = if (countryCode.isBlank()) R.string.visadetail_country_required else null,
    validFrom = if (validFrom == null) R.string.visadetail_valid_from_required else null,
    validUntil = when {
        validUntil == null -> R.string.visadetail_valid_until_required
        validFrom != null && validUntil < validFrom -> R.string.visadetail_valid_until_before_valid_from
        else -> null
    },
)

@Composable
private fun validationErrorText(show: Boolean, @StringRes message: Int?): String? =
    if (show && message != null) stringResource(message) else null

@Composable
private fun coverageLabel(scope: VisaScope): String = stringResource(
    when (scope) {
        VisaScope.SINGLE -> R.string.visadetail_coverage_single
        VisaScope.SCHENGEN -> R.string.visadetail_coverage_schengen
    },
)

private data class VisaEditorOverlayState(
    val countryCode: String,
    val type: VisaType,
    val showCountryPicker: Boolean,
    val typeSheetOpen: Boolean,
    val dateField: DateField?,
    val issuedAt: Long?,
    val validFrom: Long?,
    val validUntil: Long?,
)

private data class VisaEditorOverlayActions(
    val onCountryPicked: (String?) -> Unit,
    val onCountryPickerDismiss: () -> Unit,
    val onTypePicked: (VisaType) -> Unit,
    val onTypeSheetDismiss: () -> Unit,
    val onDateFieldDismiss: () -> Unit,
    val onDatePicked: (DateField, Long) -> Unit,
)

@Composable
private fun VisaEditorOverlays(
    state: VisaEditorOverlayState,
    actions: VisaEditorOverlayActions,
) {
    if (state.typeSheetOpen) {
        OptionsBottomSheet(
            title = stringResource(R.string.visadetail_type_sheet_title),
            options = VisaType.entries,
            selected = state.type,
            labelOf = { stringResource(it.labelRes()) },
            onDismiss = actions.onTypeSheetDismiss,
            onSelect = actions.onTypePicked,
        )
    }
    if (state.showCountryPicker) {
        CountrySearchSheet(
            currentSelection = state.countryCode.takeIf { it.isNotBlank() },
            title = stringResource(R.string.visadetail_country_sheet_title),
            onDismiss = actions.onCountryPickerDismiss,
            onSelect = actions.onCountryPicked,
        )
    }
    state.dateField?.let { field ->
        val current = when (field) {
            DateField.VALID_FROM -> state.validFrom
            DateField.VALID_UNTIL -> state.validUntil
            DateField.ISSUED_AT -> state.issuedAt
        }
        AppDatePickerDialog(
            initialDate = current?.let(::pickerMillisToLocalDate),
            onDismiss = actions.onDateFieldDismiss,
            onPicked = { pickedDate -> actions.onDatePicked(field, pickedDate.toPickerUtcMillis()) },
        )
    }
}

private enum class DateField { VALID_FROM, VALID_UNTIL, ISSUED_AT }
