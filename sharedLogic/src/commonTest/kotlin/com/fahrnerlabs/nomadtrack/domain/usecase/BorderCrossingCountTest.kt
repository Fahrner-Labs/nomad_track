package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class BorderCrossingCountTest {

    private val window = LocalDate(2026, 1, 1)..LocalDate(2026, 12, 31)

    @Test
    fun `counts non-baseline crossings by departure date inside the window inclusive`() {
        val crossings = listOf(
            crossing(1, "2026-01-01T00:30:00Z", toCountry = "DE"),
            crossing(2, "2026-12-31T23:00:00Z", toCountry = "PT"),
            crossing(3, "2025-12-31T22:00:00Z", toCountry = "FR"),
            crossing(4, "2027-01-01T00:00:00Z", toCountry = "ES"),
            crossing(5, "2026-06-01T10:00:00Z", toCountry = "DE", source = CrossingSource.BASELINE),
            crossing(6, "2026-08-15T10:00:00Z", toCountry = null, source = CrossingSource.MANUAL),
        )

        assertEquals(
            3,
            countBorderCrossings(crossings, window, TimeZone.UTC),
        )
    }

    @Test
    fun `uses the provided timezone to place a crossing on its departure date`() {
        val crossings = listOf(
            crossing(1, "2025-12-31T23:30:00Z", toCountry = "DE"),
        )

        assertEquals(0, countBorderCrossings(crossings, window, TimeZone.UTC))
        assertEquals(1, countBorderCrossings(crossings, window, TimeZone.of("Europe/Berlin")))
    }

    private fun crossing(
        id: Long,
        departure: String,
        toCountry: String?,
        source: CrossingSource = CrossingSource.AUTO,
    ): BorderCrossing = BorderCrossing(
        id = id,
        departureAt = Instant.parse(departure),
        arrivalAt = Instant.parse(departure),
        fromCountryCode = "XX",
        toCountryCode = toCountry,
        notes = null,
        source = source,
        createdAt = Instant.parse(departure),
    )
}
