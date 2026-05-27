package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

private const val MS_PER_DAY = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStaySheet(
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        notes: String?,
    ) -> Unit,
    initialCountryCode: String? = null,
    initialEntryAt: Instant? = null,
    initialExitAt: Instant? = null,
    currentOpenStayCountry: String? = null,
    excludeDayMillisUtc: Set<Long> = emptySet(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tz = TimeZone.currentSystemDefault()
    val today = remember { Clock.System.now().toLocalDateTime(tz).date }
    val todayAtNoon = remember {
        LocalDateTime(today, LocalTime(12, 0)).toInstant(tz)
    }

    var country by remember { mutableStateOf(initialCountryCode.orEmpty()) }
    var entryAt by remember { mutableStateOf(initialEntryAt ?: todayAtNoon) }
    var exitAt by remember {
        mutableStateOf<Instant?>(initialExitAt ?: today.atStartOfDayIn(tz))
    }
    var stillHere by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    // Auto-open country picker when a country hasn't been provided yet, regardless
    // of how the sheet was opened — gap-fill flows still need the country picked.
    var showCountryPicker by remember { mutableStateOf(country.isBlank()) }
    var showEntryPicker by remember { mutableStateOf(false) }
    var showExitPicker by remember { mutableStateOf(false) }
    // Remember the user's country selection before "Still here" forced it to the
    // current open stay's country, so we can restore it on toggle off.
    var savedCountry by remember { mutableStateOf<String?>(null) }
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 360.dp)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Add stay",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            FieldRow(
                label = if (countryLocked) "Country (matches current open stay)" else "Country",
                value = if (country.isBlank()) "Select country"
                else "${countryCodeToFlag(country)}  ${CountryCatalog.nameFor(country)}",
                onClick = { showCountryPicker = true },
                enabled = !countryLocked,
            )
            FieldRow(
                label = "Entry",
                value = entryAt.toLocalDateTime(tz).date.toString(),
                onClick = { showEntryPicker = true },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Still here", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "No exit date — open stay",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Switch(checked = stillHere, onCheckedChange = { stillHere = it })
            }
            if (!stillHere) {
                FieldRow(
                    label = "Exit",
                    value = exitAt?.toLocalDateTime(tz)?.date?.toString() ?: "Pick a date",
                    onClick = { showExitPicker = true },
                )
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                placeholder = { Text("Optional context — purpose of trip, accommodation, etc.") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )
            errorText?.let { text ->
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
                OutlinedButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") }
                Button(
                    enabled = !busy && country.isNotBlank(),
                    onClick = {
                        val effectiveExit = if (stillHere) null else exitAt
                        if (effectiveExit != null && effectiveExit < entryAt) {
                            errorText = "Exit must be on or after entry"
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
                ) { Text(if (busy) "Saving…" else "Save") }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showCountryPicker) {
        CountrySearchSheet(
            currentSelection = country.ifBlank { null },
            title = "Country",
            onDismiss = { showCountryPicker = false },
            onSelect = { picked -> picked?.let { country = it } },
        )
    }
    if (showEntryPicker) {
        DateOnlyPickerDialog(
            initial = entryAt,
            tz = tz,
            onDismiss = { showEntryPicker = false },
            onPicked = { entryAt = it; showEntryPicker = false },
            excludeUtcMillis = excludeDayMillisUtc,
        )
    }
    if (showExitPicker) {
        DateOnlyPickerDialog(
            initial = exitAt ?: entryAt,
            tz = tz,
            onDismiss = { showExitPicker = false },
            onPicked = { exitAt = it; showExitPicker = false },
            excludeUtcMillis = excludeDayMillisUtc,
        )
    }
}

@Composable
private fun FieldRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val rowModifier = Modifier
        .fillMaxWidth()
        .let { if (enabled) it.clickable(onClick = onClick) else it }
        .padding(vertical = 4.dp)
    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(modifier = rowModifier) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = contentColor)
        Spacer(Modifier.height(2.dp))
        Text(text = value, style = MaterialTheme.typography.bodyLarge, color = contentColor)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateOnlyPickerDialog(
    initial: Instant,
    tz: TimeZone,
    onDismiss: () -> Unit,
    onPicked: (Instant) -> Unit,
    excludeUtcMillis: Set<Long> = emptySet(),
) {
    val initialLocal = initial.toLocalDateTime(tz)
    val selectable = remember(excludeUtcMillis) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis !in excludeUtcMillis
        }
    }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialLocal.date.toEpochDays() * MS_PER_DAY,
        selectableDates = selectable,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { utcMs ->
                    val pickedDate = LocalDate.fromEpochDays((utcMs / MS_PER_DAY).toInt())
                    val combined = LocalDateTime(pickedDate, initialLocal.time)
                    onPicked(combined.toInstant(tz))
                } ?: onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state = state)
    }
}
