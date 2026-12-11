package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.comp_cancel
import com.fahrnerlabs.nomadtrack.ui.resources.comp_save
import com.fahrnerlabs.nomadtrack.ui.resources.comp_saving
import com.fahrnerlabs.nomadtrack.ui.resources.comp_stayform_country
import com.fahrnerlabs.nomadtrack.ui.resources.comp_stayform_country_locked
import com.fahrnerlabs.nomadtrack.ui.resources.comp_stayform_select_country
import com.fahrnerlabs.nomadtrack.ui.resources.comp_stayform_entry
import com.fahrnerlabs.nomadtrack.ui.resources.comp_stayform_exit
import com.fahrnerlabs.nomadtrack.ui.resources.comp_stayform_pick_date
import com.fahrnerlabs.nomadtrack.ui.resources.comp_stayform_still_here
import com.fahrnerlabs.nomadtrack.ui.resources.comp_stayform_still_here_caption
import com.fahrnerlabs.nomadtrack.ui.resources.comp_stayform_notes
import com.fahrnerlabs.nomadtrack.ui.resources.comp_stayform_notes_placeholder
import com.fahrnerlabs.nomadtrack.ui.resources.comp_stayform_exit_before_entry
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The stay form — country, entry date, "Still here" toggle, exit date, notes,
 * and the Cancel/Save row with validation. Shared by [AddStaySheet] and the
 * stay-detail edit card, which previously carried a full copy each (and the
 * edit copy had silently lost the covered-day exclusion, review §4.2).
 *
 * When "Still here" is toggled on and [currentOpenStayCountry] is set, the
 * country locks to the open stay's country (a second open stay elsewhere is
 * refused downstream by AddManualStayUseCase); the user's own selection is
 * restored when toggled back off.
 *
 * The default exit shares the entry's noon anchor — the old midnight default
 * made an untouched form fail "exit before entry" validation (review §6.1.3).
 */
@Composable
@Suppress("LongParameterList", "LongMethod", "CyclomaticComplexMethod")
// TODO(FAH-613): remove this suppression
fun StayForm(
    busy: Boolean,
    onCancel: () -> Unit,
    onSubmit: (countryCode: String, entryAt: Instant, exitAt: Instant?, notes: String?) -> Unit,
    modifier: Modifier = Modifier,
    stateKey: Any? = Unit,
    initialCountryCode: String? = null,
    initialEntryAt: Instant? = null,
    initialExitAt: Instant? = null,
    initialStillHere: Boolean = false,
    initialNotes: String? = null,
    currentOpenStayCountry: String? = null,
    excludeDayMillisUtc: Set<Long> = emptySet(),
    // Failure from the actual save (repository/use case), owned by the caller.
    // Shown in the same slot as local validation errors — a failed submit must
    // never leave the form open with no explanation (review §6.1.2).
    submitError: String? = null,
) {
    val tz = TimeZone.currentSystemDefault()
    val todayAtNoon = remember {
        val today = Clock.System.now().toLocalDateTime(tz).date
        LocalDateTime(today, LocalTime(12, 0)).toInstant(tz)
    }

    var country by remember(stateKey) { mutableStateOf(initialCountryCode.orEmpty()) }
    var entryAt by remember(stateKey) { mutableStateOf(initialEntryAt ?: todayAtNoon) }
    var exitAt by remember(stateKey) {
        mutableStateOf<Instant?>(initialExitAt ?: initialEntryAt ?: todayAtNoon)
    }
    var stillHere by remember(stateKey) { mutableStateOf(initialStillHere) }
    var notes by remember(stateKey) { mutableStateOf(initialNotes.orEmpty()) }
    var errorText by remember(stateKey) { mutableStateOf<String?>(null) }
    // Auto-open the country picker when no country was provided (gap-fill flows
    // still need one picked); pre-filled forms open with everything set.
    var showCountryPicker by remember(stateKey) { mutableStateOf(country.isBlank()) }
    var showEntryPicker by remember { mutableStateOf(false) }
    var showExitPicker by remember { mutableStateOf(false) }
    // Remember the user's country selection before "Still here" forced it to the
    // current open stay's country, so we can restore it on toggle off.
    var savedCountry by remember(stateKey) { mutableStateOf<String?>(null) }
    val countryLocked = stillHere && currentOpenStayCountry != null

    LaunchedEffect(stillHere, currentOpenStayCountry) {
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

    // Resolved at composition — the Save onClick below is a plain lambda.
    val exitBeforeEntryError = stringResource(Res.string.comp_stayform_exit_before_entry)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PickerField(
            label = if (countryLocked) {
                stringResource(Res.string.comp_stayform_country_locked)
            } else {
                stringResource(Res.string.comp_stayform_country)
            },
            value = country.takeIf { it.isNotBlank() }
                ?.let { "${countryCodeToFlag(it)}  ${CountryCatalog.nameFor(it)}" },
            placeholder = stringResource(Res.string.comp_stayform_select_country),
            onClick = { showCountryPicker = true },
            enabled = !countryLocked,
        )
        PickerField(
            label = stringResource(Res.string.comp_stayform_entry),
            value = entryAt.toLocalDateTime(tz).date.toString(),
            placeholder = stringResource(Res.string.comp_stayform_pick_date),
            onClick = { showEntryPicker = true },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.comp_stayform_still_here),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(Res.string.comp_stayform_still_here_caption),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Switch(checked = stillHere, onCheckedChange = { stillHere = it })
        }
        if (!stillHere) {
            PickerField(
                label = stringResource(Res.string.comp_stayform_exit),
                value = exitAt?.toLocalDateTime(tz)?.date?.toString(),
                placeholder = stringResource(Res.string.comp_stayform_pick_date),
                onClick = { showExitPicker = true },
            )
        }
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(stringResource(Res.string.comp_stayform_notes)) },
            placeholder = { Text(stringResource(Res.string.comp_stayform_notes_placeholder)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
        )
        (errorText ?: submitError)?.let { text ->
            Text(
                text = text,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            OutlinedButton(onClick = onCancel, enabled = !busy) { Text(stringResource(Res.string.comp_cancel)) }
            Button(
                enabled = !busy && country.isNotBlank(),
                onClick = {
                    val effectiveExit = if (stillHere) null else exitAt
                    if (effectiveExit != null && effectiveExit < entryAt) {
                        errorText = exitBeforeEntryError
                        return@Button
                    }
                    errorText = null
                    onSubmit(
                        country,
                        entryAt,
                        effectiveExit,
                        notes.trim().ifBlank { null },
                    )
                },
            ) {
                Text(
                    if (busy) {
                        stringResource(Res.string.comp_saving)
                    } else {
                        stringResource(Res.string.comp_save)
                    },
                )
            }
        }
    }

    if (showCountryPicker) {
        CountrySearchSheet(
            currentSelection = country.ifBlank { null },
            title = stringResource(Res.string.comp_stayform_country),
            onDismiss = { showCountryPicker = false },
            onSelect = { picked -> picked?.let { country = it } },
        )
    }
    if (showEntryPicker) {
        AppDateInstantPickerDialog(
            initial = entryAt,
            tz = tz,
            onDismiss = { showEntryPicker = false },
            onPicked = { entryAt = it; showEntryPicker = false },
            selectableDates = excludedDaysSelectable(excludeDayMillisUtc),
        )
    }
    if (showExitPicker) {
        AppDateInstantPickerDialog(
            initial = exitAt ?: entryAt,
            tz = tz,
            onDismiss = { showExitPicker = false },
            onPicked = { exitAt = it; showExitPicker = false },
            selectableDates = excludedDaysSelectable(excludeDayMillisUtc),
        )
    }
}
