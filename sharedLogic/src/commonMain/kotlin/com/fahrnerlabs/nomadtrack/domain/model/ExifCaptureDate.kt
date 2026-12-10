package com.fahrnerlabs.nomadtrack.domain.model

import kotlinx.datetime.LocalDate

/**
 * The calendar date an EXIF timestamp names, preferring the shutter time
 * (`DateTimeOriginal`) over the file's last-modified fallback (`DateTime`).
 *
 * EXIF stores these as timezone-naive wall-clock strings such as
 * `"2026:04:12 23:30:00"`. The date a photo is attributed to is the date as
 * written on that clock — the *local* day the user took it — so this applies no
 * timezone conversion, even when the file also carries a UTC offset tag. Returns
 * `null` when neither tag is present, or when the chosen value is not a valid
 * date (including all-zero EXIF placeholders like `"0000:00:00 00:00:00"`).
 */
fun parseExifCaptureDate(
    dateTimeOriginal: String?,
    dateTime: String?,
): LocalDate? {
    val raw = dateTimeOriginal ?: dateTime ?: return null
    return runCatching {
        LocalDate.parse(raw.substringBefore(' ').replace(':', '-'))
    }.getOrNull()
}
