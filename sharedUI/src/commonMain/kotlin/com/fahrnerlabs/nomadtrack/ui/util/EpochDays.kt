package com.fahrnerlabs.nomadtrack.ui.util

import kotlinx.datetime.LocalDate

/**
 * Material 3 date pickers speak "UTC millis at midnight of the picked day".
 * These helpers are the single home for that conversion — previously
 * MS_PER_DAY was declared in seven files and one screen hardcoded an
 * EPOCH_TODAY_GUESS constant to fake a default selection.
 */
const val MS_PER_DAY: Long = 86_400_000L

fun LocalDate.toPickerUtcMillis(): Long = toEpochDays() * MS_PER_DAY

fun pickerMillisToLocalDate(utcTimeMillis: Long): LocalDate =
    LocalDate.fromEpochDays((utcTimeMillis / MS_PER_DAY).toInt())
