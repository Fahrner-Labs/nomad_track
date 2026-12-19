package com.fahrnerlabs.nomadtrack.profile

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
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.ui.components.AppDatePickerDialog
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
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
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.ui.util.labelRes
import com.fahrnerlabs.nomadtrack.ui.util.pickerMillisToLocalDate
import com.fahrnerlabs.nomadtrack.ui.util.toPickerUtcMillis
import com.fahrnerlabs.nomadtrack.viewmodel.PersonalDocumentEditorViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.PersonalDocumentFormFields
import com.fahrnerlabs.nomadtrack.viewmodel.SaveResult
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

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
        PersonalDocumentEditorContent(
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
    stringResource(R.string.documents_editor_title_edit)
} else {
    stringResource(R.string.documents_editor_title_add)
}

@Suppress("LongParameterList", "LongMethod")
@Composable
internal fun PersonalDocumentEditorContent(
    initial: PersonalDocumentFormFields,
    isEditing: Boolean,
    saving: Boolean,
    @StringRes errorMessage: Int?,
    onBack: () -> Unit,
    onSave: (PersonalDocumentFormFields) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var type by remember { mutableStateOf(initial.type) }
    var countryCode by remember { mutableStateOf(initial.countryCode) }
    var documentNumber by remember { mutableStateOf(initial.documentNumber) }
    var fullName by remember { mutableStateOf(initial.fullName) }
    var nationalityCode by remember { mutableStateOf(initial.nationality) }
    var issuedAt by remember { mutableStateOf(initial.issuedAtEpochMs) }
    var validUntil by remember { mutableStateOf(initial.validUntilEpochMs) }
    var notes by remember { mutableStateOf(initial.notes) }
    var showValidation by remember { mutableStateOf(false) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var showNationalityPicker by remember { mutableStateOf(false) }
    var typeSheetOpen by remember { mutableStateOf(false) }
    var dateField by remember { mutableStateOf<DateField?>(null) }
    val haptic = LocalHapticFeedback.current

    val countryError = if (countryCode.isBlank()) R.string.documents_issuing_country_required else null
    val errorCount = if (countryError != null) 1 else 0
    val countryErrorText = if (showValidation && countryError != null) {
        stringResource(countryError)
    } else {
        null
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
                saveLabel = stringResource(R.string.documents_save),
                onClick = {
                    showValidation = true
                    if (errorCount == 0) {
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
                    }
                },
                testTag = "document_save_button",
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
                        R.plurals.documents_errors_title,
                        errorCount,
                        errorCount,
                    ),
                    body = pluralStringResource(
                        R.plurals.documents_errors_body,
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
            FormSection(title = stringResource(R.string.documents_section_document)) {
                PickerField(
                    label = stringResource(R.string.documents_type),
                    value = type.displayLabel(),
                    placeholder = stringResource(R.string.documents_pick_type),
                    onClick = { typeSheetOpen = true },
                    trailingIcon = NomadIcons.ChevronDown,
                )
                Spacer(Modifier.height(12.dp))
                PickerField(
                    label = stringResource(R.string.documents_issuing_country),
                    value = countryCode.takeIf { it.isNotBlank() }
                        ?.let { CountryCatalog.nameFor(it) },
                    placeholder = stringResource(R.string.documents_pick_country_placeholder),
                    onClick = { showCountryPicker = true },
                    leading = if (countryCode.isNotBlank()) {
                        {
                            CountryBadge(
                                countryCode = countryCode,
                                size = 40.dp,
                            )
                        }
                    } else {
                        null
                    },
                    trailingIcon = NomadIcons.ChevronDown,
                    error = countryErrorText,
                )
                Spacer(Modifier.height(12.dp))
                NomadTextField(
                    label = stringResource(R.string.documents_document_number_optional),
                    value = documentNumber,
                    onValueChange = { documentNumber = it },
                    placeholder = stringResource(R.string.documents_document_number_placeholder),
                )
            }
            Spacer(Modifier.height(20.dp))
            FormSection(title = stringResource(R.string.documents_section_holder)) {
                NomadTextField(
                    label = stringResource(R.string.documents_full_name_optional),
                    value = fullName,
                    onValueChange = { fullName = it },
                    placeholder = "",
                )
                Spacer(Modifier.height(12.dp))
                PickerField(
                    label = stringResource(R.string.documents_nationality_optional),
                    value = nationalityCode.takeIf { it.isNotBlank() }
                        ?.let { CountryCatalog.nameFor(it) },
                    placeholder = stringResource(R.string.documents_nationality_placeholder),
                    onClick = { showNationalityPicker = true },
                    leading = if (nationalityCode.isNotBlank()) {
                        {
                            CountryBadge(
                                countryCode = nationalityCode,
                                size = 40.dp,
                            )
                        }
                    } else {
                        null
                    },
                    trailingIcon = NomadIcons.ChevronDown,
                )
            }
            Spacer(Modifier.height(20.dp))
            FormSection(title = stringResource(R.string.documents_section_validity)) {
                PickerField(
                    label = stringResource(R.string.documents_issued_optional),
                    value = issuedAt?.let { formatFullDate(it) },
                    placeholder = stringResource(R.string.documents_pick_date),
                    onClick = { dateField = DateField.ISSUED_AT },
                    trailingIcon = NomadIcons.CalendarDays,
                )
                Spacer(Modifier.height(12.dp))
                PickerField(
                    label = stringResource(R.string.documents_valid_until_optional),
                    value = validUntil?.let { formatFullDate(it) },
                    placeholder = stringResource(R.string.documents_pick_date),
                    onClick = { dateField = DateField.VALID_UNTIL },
                    trailingIcon = NomadIcons.CalendarDays,
                )
            }
            Spacer(Modifier.height(20.dp))
            FormSection(title = stringResource(R.string.documents_notes)) {
                NomadTextField(
                    label = stringResource(R.string.documents_notes),
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = stringResource(R.string.documents_notes_placeholder),
                    minLines = 4,
                )
            }
        }
    }

    DocumentEditorOverlays(
        state = DocumentEditorOverlayState(
            type = type,
            countryCode = countryCode,
            nationalityCode = nationalityCode,
            typeSheetOpen = typeSheetOpen,
            showCountryPicker = showCountryPicker,
            showNationalityPicker = showNationalityPicker,
            dateField = dateField,
            issuedAt = issuedAt,
            validUntil = validUntil,
        ),
        actions = DocumentEditorOverlayActions(
            onTypePicked = { type = it },
            onTypeSheetDismiss = { typeSheetOpen = false },
            onCountryPicked = { picked -> picked?.let { countryCode = it } },
            onCountryPickerDismiss = { showCountryPicker = false },
            onNationalityPicked = { picked -> picked?.let { nationalityCode = it } },
            onNationalityPickerDismiss = { showNationalityPicker = false },
            onDateFieldDismiss = { dateField = null },
            onDatePicked = { field, picked ->
                when (field) {
                    DateField.ISSUED_AT -> issuedAt = picked
                    DateField.VALID_UNTIL -> validUntil = picked
                }
                dateField = null
            },
        ),
    )
}

private data class DocumentEditorOverlayState(
    val type: PersonalDocumentType,
    val countryCode: String,
    val nationalityCode: String,
    val typeSheetOpen: Boolean,
    val showCountryPicker: Boolean,
    val showNationalityPicker: Boolean,
    val dateField: DateField?,
    val issuedAt: Long?,
    val validUntil: Long?,
)

private data class DocumentEditorOverlayActions(
    val onTypePicked: (PersonalDocumentType) -> Unit,
    val onTypeSheetDismiss: () -> Unit,
    val onCountryPicked: (String?) -> Unit,
    val onCountryPickerDismiss: () -> Unit,
    val onNationalityPicked: (String?) -> Unit,
    val onNationalityPickerDismiss: () -> Unit,
    val onDateFieldDismiss: () -> Unit,
    val onDatePicked: (DateField, Long) -> Unit,
)

@Composable
private fun DocumentEditorOverlays(
    state: DocumentEditorOverlayState,
    actions: DocumentEditorOverlayActions,
) {
    if (state.typeSheetOpen) {
        OptionsBottomSheet(
            title = stringResource(R.string.documents_type_sheet_title),
            options = PersonalDocumentType.entries,
            selected = state.type,
            labelOf = { stringResource(it.labelRes()) },
            onDismiss = actions.onTypeSheetDismiss,
            onSelect = actions.onTypePicked,
        )
    }
    if (state.showCountryPicker) {
        CountrySearchSheet(
            currentSelection = state.countryCode.takeIf { it.isNotBlank() },
            title = stringResource(R.string.documents_issuing_country),
            onDismiss = actions.onCountryPickerDismiss,
            onSelect = actions.onCountryPicked,
        )
    }
    if (state.showNationalityPicker) {
        CountrySearchSheet(
            currentSelection = state.nationalityCode.takeIf { it.isNotBlank() },
            title = stringResource(R.string.documents_nationality),
            onDismiss = actions.onNationalityPickerDismiss,
            onSelect = actions.onNationalityPicked,
        )
    }
    state.dateField?.let { field ->
        val current = when (field) {
            DateField.ISSUED_AT -> state.issuedAt
            DateField.VALID_UNTIL -> state.validUntil
        }
        AppDatePickerDialog(
            initialDate = current?.let(::pickerMillisToLocalDate),
            onDismiss = actions.onDateFieldDismiss,
            onPicked = { pickedDate -> actions.onDatePicked(field, pickedDate.toPickerUtcMillis()) },
        )
    }
}

private enum class DateField { ISSUED_AT, VALID_UNTIL }
