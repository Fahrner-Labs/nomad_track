package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/** Everything [StayForm] renders, including the caller-owned save failure. */
data class StayFormState(
    val busy: Boolean,
    val stateKey: Any? = Unit,
    val initialCountryCode: String? = null,
    val initialEntryAt: Instant? = null,
    val initialExitAt: Instant? = null,
    val initialStillHere: Boolean = false,
    val initialNotes: String? = null,
    val currentOpenStayCountry: String? = null,
    val excludeDayMillisUtc: Set<Long> = emptySet(),
    // Failure from the actual save (repository/use case), owned by the caller.
    // Shown in the same slot as local validation errors — a failed submit must
    // never leave the form open with no explanation (review §6.1.2).
    val submitError: String? = null,
)

/** The callbacks a [StayForm] needs. */
data class StayFormActions(
    val onCancel: () -> Unit,
    val onSubmit: (countryCode: String, entryAt: Instant, exitAt: Instant?, notes: String?) -> Unit,
)

/**
 * The stay form — country, entry date, "Still here" toggle, exit date, notes,
 * and the Cancel/Save row with validation. Shared by [AddStaySheet] and the
 * stay-detail edit card, which previously carried a full copy each (and the
 * edit copy had silently lost the covered-day exclusion, review §4.2).
 *
 * When "Still here" is toggled on and [StayFormState.currentOpenStayCountry] is
 * set, the country locks to the open stay's country (a second open stay
 * elsewhere is refused downstream by AddManualStayUseCase); the user's own
 * selection is restored when toggled back off.
 *
 * The default exit shares the entry's noon anchor — the old midnight default
 * made an untouched form fail "exit before entry" validation (review §6.1.3).
 *
 * A supplied [controller] is a snapshot of the stay values it was created with;
 * [StayFormState] fields other than `currentOpenStayCountry`, `busy`,
 * `submitError` and `excludeDayMillisUtc` are read only on creation. Callers
 * whose stay values can change externally (the stay editor) key the controller
 * on those values, or omit `controller` and let the form create it from
 * `stateKey`.
 */
@Composable
fun StayForm(
    state: StayFormState,
    actions: StayFormActions,
    modifier: Modifier = Modifier,
    stackedActions: Boolean = false,
    controller: StayFormController? = null,
    showActions: Boolean = true,
    onDirtyChange: ((Boolean) -> Unit)? = null,
) {
    val tz = TimeZone.currentSystemDefault()
    val form = controller ?: remember(state.stateKey) { StayFormController(state, tz) }
    LaunchedEffect(form.stillHere, state.currentOpenStayCountry) {
        form.syncStillHere(state.currentOpenStayCountry)
    }
    LaunchedEffect(form.isDirty) {
        onDirtyChange?.invoke(form.isDirty)
    }
    // Resolved at composition — the Save onClick below is a plain lambda.
    val exitBeforeEntryError = stringResource(R.string.comp_stayform_exit_before_entry)

    StayFormContent(
        form = form,
        state = state,
        actions = actions,
        tz = tz,
        exitBeforeEntryError = exitBeforeEntryError,
        stackedActions = stackedActions,
        showActions = showActions,
        modifier = modifier,
    )
    StayFormDialogs(form = form, tz = tz, excludeDayMillisUtc = state.excludeDayMillisUtc)
}

@Composable
@Suppress("LongParameterList")
private fun StayFormContent(
    form: StayFormController,
    state: StayFormState,
    actions: StayFormActions,
    tz: TimeZone,
    exitBeforeEntryError: String,
    stackedActions: Boolean,
    showActions: Boolean,
    modifier: Modifier,
) {
    val countryLocked = form.isCountryLocked(state.currentOpenStayCountry)
    val error = form.errorText ?: state.submitError
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PickerField(
            label = if (countryLocked) {
                stringResource(R.string.comp_stayform_country_locked)
            } else {
                stringResource(R.string.comp_stayform_country)
            },
            value = form.country.takeIf { it.isNotBlank() }?.let { CountryCatalog.nameFor(it) },
            placeholder = stringResource(R.string.comp_stayform_select_country),
            onClick = { form.showCountryPicker = true },
            enabled = !countryLocked && !state.busy,
        )
        PickerField(
            label = stringResource(R.string.comp_stayform_entry),
            value = formatFullDate(form.entryAt.toEpochMilliseconds(), tz),
            placeholder = stringResource(R.string.comp_stayform_pick_date),
            onClick = { form.showEntryPicker = true },
            enabled = !state.busy,
            trailingIcon = NomadIcons.CalendarDays,
        )
        PickerField(
            label = stringResource(R.string.comp_stayform_exit),
            value = if (form.stillHere) {
                stringResource(R.string.comp_stayform_no_exit)
            } else {
                form.exitAt?.let { formatFullDate(it.toEpochMilliseconds(), tz) }
            },
            placeholder = stringResource(R.string.comp_stayform_pick_date),
            onClick = { form.showExitPicker = true },
            enabled = !form.stillHere && !state.busy,
            trailingIcon = NomadIcons.CalendarDays,
            error = if (!form.stillHere && form.errorText == exitBeforeEntryError) exitBeforeEntryError else null,
        )
        NomadSwitchRow(
            title = stringResource(R.string.comp_stayform_still_here),
            subtitle = stringResource(R.string.comp_stayform_still_here_caption),
            checked = form.stillHere,
            onCheckedChange = { form.stillHere = it },
            modifier = Modifier.fillMaxWidth(),
        )
        NomadTextField(
            label = stringResource(R.string.comp_stayform_notes),
            value = form.notes,
            onValueChange = { form.notes = it },
            placeholder = stringResource(R.string.comp_stayform_notes_placeholder),
            minLines = 2,
            enabled = !state.busy,
        )
        if (form.errorText == null && state.submitError != null && error != null) {
            FormError(error)
        }
        if (showActions) {
            if (stackedActions) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    NomadButton(
                        text = if (state.busy) {
                            stringResource(R.string.comp_saving)
                        } else {
                            stringResource(R.string.comp_save_stay)
                        },
                        enabled = !state.busy && form.country.isNotBlank(),
                        loading = state.busy,
                        block = true,
                        onClick = { form.submit(actions, exitBeforeEntryError) },
                    )
                    NomadButton(
                        text = stringResource(R.string.comp_cancel),
                        onClick = actions.onCancel,
                        enabled = !state.busy,
                        style = NomadButtonStyle.Quiet,
                        block = true,
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    NomadButton(
                        text = stringResource(R.string.comp_cancel),
                        onClick = actions.onCancel,
                        enabled = !state.busy,
                        style = NomadButtonStyle.Secondary,
                    )
                    NomadButton(
                        text = if (state.busy) {
                            stringResource(R.string.comp_saving)
                        } else {
                            stringResource(R.string.comp_save)
                        },
                        enabled = !state.busy && form.country.isNotBlank(),
                        loading = state.busy,
                        onClick = { form.submit(actions, exitBeforeEntryError) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FormError(text: String) {
    val colors = MaterialTheme.nomadColors
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        NomadIcon(
            icon = NomadIcons.StatusDanger,
            contentDescription = null,
            tint = colors.danger,
            size = 16.dp,
        )
        Text(
            text = text,
            color = colors.danger,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StayFormDialogs(
    form: StayFormController,
    tz: TimeZone,
    excludeDayMillisUtc: Set<Long>,
) {
    if (form.showCountryPicker) {
        CountrySearchSheet(
            currentSelection = form.country.ifBlank { null },
            title = stringResource(R.string.comp_stayform_country),
            onDismiss = { form.showCountryPicker = false },
            onSelect = { picked -> picked?.let { form.country = it } },
        )
    }
    if (form.showEntryPicker) {
        AppDateInstantPickerDialog(
            initial = form.entryAt,
            tz = tz,
            onDismiss = { form.showEntryPicker = false },
            onPicked = { form.entryAt = it; form.showEntryPicker = false },
            selectableDates = excludedDaysSelectable(excludeDayMillisUtc),
        )
    }
    if (form.showExitPicker) {
        AppDateInstantPickerDialog(
            initial = form.exitAt ?: form.entryAt,
            tz = tz,
            onDismiss = { form.showExitPicker = false },
            onPicked = { form.exitAt = it; form.showExitPicker = false },
            selectableDates = excludedDaysSelectable(excludeDayMillisUtc),
        )
    }
}

@Stable
class StayFormController(
    state: StayFormState,
    private val tz: TimeZone,
) {
    private val todayAtNoon = Clock.System.now().toLocalDateTime(tz).date
        .let { LocalDateTime(it, LocalTime(12, 0)).toInstant(tz) }
    private val initialCountry = state.initialCountryCode.orEmpty()
    private val initialEntryAt = state.initialEntryAt ?: todayAtNoon
    private val initialExitAt: Instant? = state.initialExitAt ?: state.initialEntryAt ?: todayAtNoon
    private val initialStillHere = state.initialStillHere
    private val initialNotes = state.initialNotes.orEmpty()

    var country by mutableStateOf(initialCountry)
    var entryAt by mutableStateOf(initialEntryAt)
    var exitAt by mutableStateOf(initialExitAt)
    var stillHere by mutableStateOf(initialStillHere)
    var notes by mutableStateOf(initialNotes)
    var errorText by mutableStateOf<String?>(null)
    // Auto-open the country picker when no country was provided (gap-fill flows
    // still need one picked); pre-filled forms open with everything set.
    var showCountryPicker by mutableStateOf(state.initialCountryCode.isNullOrBlank())
    var showEntryPicker by mutableStateOf(false)
    var showExitPicker by mutableStateOf(false)

    // Remember the user's country selection before "Still here" forced it to the
    // current open stay's country, so we can restore it on toggle off.
    private var savedCountry by mutableStateOf<String?>(null)

    val isDirty: Boolean
        get() = country != initialCountry ||
            entryAt != initialEntryAt ||
            exitAt != initialExitAt ||
            stillHere != initialStillHere ||
            notes != initialNotes

    fun isCountryLocked(currentOpenStayCountry: String?): Boolean =
        stillHere && currentOpenStayCountry != null

    fun syncStillHere(currentOpenStayCountry: String?) {
        if (stillHere) {
            exitAt = null
            if (currentOpenStayCountry != null && country != currentOpenStayCountry) {
                savedCountry = country
                country = currentOpenStayCountry
                showCountryPicker = false
            }
        } else {
            savedCountry?.let { country = it }
            savedCountry = null
        }
    }

    fun submit(actions: StayFormActions, exitBeforeEntryError: String) {
        val effectiveExit = if (stillHere) null else exitAt
        if (effectiveExit != null && effectiveExit < entryAt) {
            errorText = exitBeforeEntryError
            return
        }
        errorText = null
        actions.onSubmit(
            country,
            entryAt,
            effectiveExit,
            notes.trim().ifBlank { null },
        )
    }
}
