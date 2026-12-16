package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class SimulateTripsOverlapTest {

    private fun trip(
        id: Long,
        country: String,
        start: LocalDate,
        end: LocalDate,
    ) = PlannedTrip(
        id = id,
        countryCode = country,
        startDate = start,
        endDate = end,
        status = PlannedTripStatus.BOOKED,
        notes = null,
        createdAt = Instant.parse("2026-01-01T00:00:00Z"),
    )

    @Test
    fun `overlapping trips count each day once for the trip that starts later`() {
        val referenceToday = LocalDate(2027, 1, 1)
        val referenceNow = referenceToday.atStartOfDayIn(TimeZone.UTC)
        val japan = trip(1, "JP", LocalDate(2027, 1, 20), LocalDate(2027, 2, 10))
        val spain = trip(2, "ES", LocalDate(2027, 2, 5), LocalDate(2027, 2, 12))
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = listOf(spain, japan),
            visas = emptyList(),
            citizenships = setOf("US"),
            today = referenceToday,
            taxYearStartMonth = 1,
            now = referenceNow,
        )

        val jp = sim.residency.single { it.countryCode == "JP" }
        val es = sim.residency.single { it.countryCode == "ES" }
        assertEquals(16, jp.projectedDays)
        assertEquals(8, es.projectedDays)

        val jpOverlap = sim.overlaps.single { it.tripId == japan.id && it.otherTripId == spain.id }
        assertEquals(LocalDate(2027, 2, 5), jpOverlap.overlapStart)
        assertEquals(LocalDate(2027, 2, 10), jpOverlap.overlapEnd)
        assertEquals(6, jpOverlap.overlapDays)
        assertFalse(jpOverlap.thisTripCountsOverlap)
        assertEquals(16, jpOverlap.thisTripDays)

        val esOverlap = sim.overlaps.single { it.tripId == spain.id && it.otherTripId == japan.id }
        assertEquals(6, esOverlap.overlapDays)
        assertTrue(esOverlap.thisTripCountsOverlap)
        assertEquals(8, esOverlap.thisTripDays)
    }

    @Test
    fun `a Schengen day overlapped by a later non-Schengen trip counts only for the later trip`() {
        val referenceToday = LocalDate(2027, 1, 1)
        val referenceNow = referenceToday.atStartOfDayIn(TimeZone.UTC)
        val france = trip(1, "FR", LocalDate(2027, 2, 1), LocalDate(2027, 2, 10))
        val japan = trip(2, "JP", LocalDate(2027, 2, 5), LocalDate(2027, 2, 12))
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = listOf(france, japan),
            visas = emptyList(),
            citizenships = setOf("US"),
            today = referenceToday,
            taxYearStartMonth = 1,
            now = referenceNow,
        )

        val franceProjection = sim.projections
            .filterIsInstance<TripProjection.Schengen>()
            .single { it.tripId == france.id }
        assertEquals(4, franceProjection.projectedDays)
        assertEquals(4, requireNotNull(sim.schengen).projectedPeak)
    }

    @Test
    fun `trips starting on the same day give shared days to the later-saved trip`() {
        val referenceToday = LocalDate(2027, 1, 1)
        val referenceNow = referenceToday.atStartOfDayIn(TimeZone.UTC)
        val first = trip(1, "JP", LocalDate(2027, 2, 1), LocalDate(2027, 2, 5))
        val second = trip(2, "ES", LocalDate(2027, 2, 1), LocalDate(2027, 2, 3))
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = listOf(first, second),
            visas = emptyList(),
            citizenships = setOf("US"),
            today = referenceToday,
            taxYearStartMonth = 1,
            now = referenceNow,
        )

        assertEquals(2, sim.residency.single { it.countryCode == "JP" }.projectedDays)
        assertEquals(3, sim.residency.single { it.countryCode == "ES" }.projectedDays)
        assertTrue(sim.overlaps.single { it.tripId == second.id }.thisTripCountsOverlap)
    }
}
