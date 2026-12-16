package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.util.pickerMillisToLocalDate
import com.fahrnerlabs.nomadtrack.ui.util.toPickerUtcMillis
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * The single Material 3 date-picker dialog for the app — this exact recipe used
 * to exist as eight private near-copies across both modules.
 *
 * [onSkip] non-null switches to the evidence flavour: the dismiss button reads
 * "Skip" and confirming with nothing selected skips instead of dismissing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
    initialDate: LocalDate?,
    onDismiss: () -> Unit,
    onPicked: (LocalDate) -> Unit,
    selectableDates: SelectableDates = DatePickerDefaults.AllDates,
    title: String? = null,
    confirmLabel: String? = null,
    onSkip: (() -> Unit)? = null,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialDate?.toPickerUtcMillis(),
        selectableDates = selectableDates,
    )
    val confirmText = confirmLabel ?: stringResource(R.string.comp_done)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            NomadButton(
                text = confirmText,
                onClick = {
                    state.selectedDateMillis?.let { onPicked(pickerMillisToLocalDate(it)) }
                        ?: (onSkip ?: onDismiss)()
                },
                style = NomadButtonStyle.Quiet,
            )
        },
        dismissButton = {
            if (onSkip != null) {
                NomadButton(
                    text = stringResource(R.string.comp_skip),
                    onClick = onSkip,
                    style = NomadButtonStyle.Quiet,
                )
            } else {
                NomadButton(
                    text = stringResource(R.string.comp_cancel),
                    onClick = onDismiss,
                    style = NomadButtonStyle.Quiet,
                )
            }
        },
    ) {
        PickerContent(title) { DatePicker(state = state) }
    }
}

/** Range flavour of [AppDatePickerDialog]; confirm stays disabled until both ends are set. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDateRangePickerDialog(
    initialStart: LocalDate?,
    initialEnd: LocalDate?,
    onDismiss: () -> Unit,
    onPicked: (start: LocalDate, end: LocalDate) -> Unit,
    title: String? = null,
    confirmLabel: String? = null,
    onSkip: (() -> Unit)? = null,
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStart?.toPickerUtcMillis(),
        initialSelectedEndDateMillis = initialEnd?.toPickerUtcMillis(),
    )
    val confirmText = confirmLabel ?: stringResource(R.string.comp_done)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            NomadButton(
                text = confirmText,
                enabled = state.selectedStartDateMillis != null && state.selectedEndDateMillis != null,
                onClick = {
                    val s = state.selectedStartDateMillis
                    val e = state.selectedEndDateMillis
                    if (s != null && e != null) {
                        onPicked(pickerMillisToLocalDate(s), pickerMillisToLocalDate(e))
                    } else {
                        (onSkip ?: onDismiss)()
                    }
                },
                style = NomadButtonStyle.Quiet,
            )
        },
        dismissButton = {
            if (onSkip != null) {
                NomadButton(
                    text = stringResource(R.string.comp_skip),
                    onClick = onSkip,
                    style = NomadButtonStyle.Quiet,
                )
            } else {
                NomadButton(
                    text = stringResource(R.string.comp_cancel),
                    onClick = onDismiss,
                    style = NomadButtonStyle.Quiet,
                )
            }
        },
    ) {
        PickerContent(title) { DateRangePicker(state = state) }
    }
}

/**
 * Date-only edit of an [Instant]: the picked calendar day replaces the date
 * while the instant's original time-of-day in [tz] is preserved. Used by the
 * stay entry/exit editors, where the underlying value is a timestamp but the
 * user only ever edits the day.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDateInstantPickerDialog(
    initial: Instant,
    tz: TimeZone,
    onDismiss: () -> Unit,
    onPicked: (Instant) -> Unit,
    selectableDates: SelectableDates = DatePickerDefaults.AllDates,
) {
    val initialLocal = initial.toLocalDateTime(tz)
    AppDatePickerDialog(
        initialDate = initialLocal.date,
        onDismiss = onDismiss,
        onPicked = { pickedDate ->
            onPicked(LocalDateTime(pickedDate, initialLocal.time).toInstant(tz))
        },
        selectableDates = selectableDates,
    )
}

@Composable
private fun PickerContent(title: String?, picker: @Composable () -> Unit) {
    if (title == null) {
        picker()
    } else {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
            picker()
        }
    }
}

/** Days in [excludeUtcMillis] (picker-midnight UTC millis) can't be selected. */
@OptIn(ExperimentalMaterial3Api::class)
fun excludedDaysSelectable(excludeUtcMillis: Set<Long>): SelectableDates =
    object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long): Boolean =
            utcTimeMillis !in excludeUtcMillis
    }

/** Only days strictly between the two bounds (either may be null = unbounded). */
@OptIn(ExperimentalMaterial3Api::class)
fun exclusiveBoundsSelectable(minExclusiveUtcMs: Long?, maxExclusiveUtcMs: Long?): SelectableDates =
    object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long): Boolean {
            val afterMin = minExclusiveUtcMs?.let { utcTimeMillis > it } ?: true
            val beforeMax = maxExclusiveUtcMs?.let { utcTimeMillis < it } ?: true
            return afterMin && beforeMax
        }
    }
