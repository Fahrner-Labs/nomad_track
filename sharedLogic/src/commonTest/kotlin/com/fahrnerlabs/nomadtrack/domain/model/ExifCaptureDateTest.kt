package com.fahrnerlabs.nomadtrack.domain.model

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ExifCaptureDateTest {

    @Test
    fun dateTimeOriginalIsPreferredWhenPresent() {
        assertEquals(
            LocalDate(2026, 4, 12),
            parseExifCaptureDate(
                dateTimeOriginal = "2026:04:12 14:32:01",
                dateTime = "2026:04:20 08:00:00",
            ),
        )
    }

    @Test
    fun dateTimeIsUsedWhenDateTimeOriginalIsMissing() {
        assertEquals(
            LocalDate(2026, 4, 20),
            parseExifCaptureDate(
                dateTimeOriginal = null,
                dateTime = "2026:04:20 08:00:00",
            ),
        )
    }

    @Test
    fun returnsNullWhenNeitherTagIsPresent() {
        assertNull(parseExifCaptureDate(dateTimeOriginal = null, dateTime = null))
    }

    @Test
    fun lateEveningTimeKeepsTheDateAsWritten() {
        // A photo at 23:30 must stay on the day the camera's clock named, never
        // roll over to the next day via a timezone conversion.
        assertEquals(
            LocalDate(2026, 4, 12),
            parseExifCaptureDate(
                dateTimeOriginal = "2026:04:12 23:30:00",
                dateTime = null,
            ),
        )
    }

    @Test
    fun malformedDateReturnsNull() {
        assertNull(
            parseExifCaptureDate(
                dateTimeOriginal = "not-a-date",
                dateTime = null,
            ),
        )
    }

    @Test
    fun zeroDateReturnsNull() {
        assertNull(
            parseExifCaptureDate(
                dateTimeOriginal = "0000:00:00 00:00:00",
                dateTime = null,
            ),
        )
    }
}
