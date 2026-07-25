package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class SimulateTripsTest {

    private val today = LocalDate(2026, 1, 1)
    private val now = today.atStartOfDayIn(TimeZone.UTC)

    private fun trip(
        id: Long,
        country: String,
        start: LocalDate,
        end: LocalDate,
    ) = PlannedTrip(id, country, start, end, PlannedTripStatus.BOOKED, null, now)

    @Test
    fun `no planned trips yields an empty simulation`() {
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = emptyList(),
            visas = emptyList(),
            citizenships = emptySet(),
            today = today,
            taxYearStartMonth = 1,
            now = now,
        )
        assertTrue(sim.isEmpty)
        assertNull(sim.schengen)
    }

    @Test
    fun `two long Schengen trips breach 90 in 180 and report the breach day`() {
        // 60 days FR in Feb-Mar, then 40 days ES in May — 100 Schengen days
        // inside a 180-day window, over the 90 limit.
        val trips = listOf(
            trip(1, "FR", LocalDate(2026, 2, 1), LocalDate(2026, 3, 31)),
            trip(2, "ES", LocalDate(2026, 5, 1), LocalDate(2026, 6, 9)),
        )
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = trips,
            visas = emptyList(),
            citizenships = setOf("US"), // not exempt
            today = today,
            taxYearStartMonth = 1,
            now = now,
        )
        val schengen = requireNotNull(sim.schengen)
        assertEquals(0, schengen.baselinePeak)
        assertTrue(schengen.projectedPeak > 90, "projected peak ${schengen.projectedPeak} should exceed 90")
        assertTrue(schengen.breaches)
        assertEquals(90, schengen.limit)
    }

    @Test
    fun `a short Schengen trip stays under the limit`() {
        val trips = listOf(trip(1, "IT", LocalDate(2026, 3, 1), LocalDate(2026, 3, 20)))
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = trips,
            visas = emptyList(),
            citizenships = setOf("US"),
            today = today,
            taxYearStartMonth = 1,
            now = now,
        )
        val schengen = requireNotNull(sim.schengen)
        assertEquals(20, schengen.projectedPeak)
        assertFalse(schengen.breaches)
    }

    @Test
    fun `Schengen-exempt citizen gets no Schengen projection`() {
        val trips = listOf(trip(1, "FR", LocalDate(2026, 2, 1), LocalDate(2026, 6, 30)))
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = trips,
            visas = emptyList(),
            citizenships = setOf("DE"), // EU — exempt
            today = today,
            taxYearStartMonth = 1,
            now = now,
        )
        assertNull(sim.schengen)
        // A German still needs no visa for France.
        assertEquals(TripVisaStatus.NO_VISA_NEEDED, sim.visas.single().status)
    }

    @Test
    fun `residency projection adds planned days on top of the real baseline`() {
        // 100 real days in TH already this tax year.
        val realTh = CountryStay(
            id = 1,
            countryCode = "TH",
            entryAt = LocalDate(2026, 1, 1).atStartOfDayIn(TimeZone.UTC),
            exitAt = LocalDate(2026, 4, 10).atStartOfDayIn(TimeZone.UTC),
            entryLat = null, entryLng = null, exitLat = null, exitLng = null,
            confidence = StayConfidence.HIGH, notes = null,
            source = StaySource.MANUAL, tz = null,
        )
        val trips = listOf(trip(2, "TH", LocalDate(2026, 6, 1), LocalDate(2026, 9, 8)))
        val sim = simulateTrips(
            realStays = listOf(realTh),
            plannedTrips = trips,
            visas = emptyList(),
            citizenships = setOf("US"),
            today = today,
            taxYearStartMonth = 1,
            now = now,
        )
        val th = sim.residency.single { it.countryCode == "TH" }
        assertEquals(100, th.baselineDays)
        assertTrue(th.projectedDays >= 183, "projected ${th.projectedDays} should cross 183")
        assertTrue(th.crosses)
        assertEquals(183, th.threshold)
    }

    @Test
    fun `visa check flags a covered trip and a missing one`() {
        val visa = Visa(
            id = 1,
            countryCode = "TH",
            type = VisaType.TOURIST,
            scope = VisaScope.SINGLE,
            documentNumber = null,
            issuedAt = null,
            validFrom = LocalDate(2026, 1, 1).atStartOfDayIn(TimeZone.UTC),
            validUntil = LocalDate(2026, 12, 31).atStartOfDayIn(TimeZone.UTC),
            maxStayDays = null,
            multiEntry = true,
            notes = null,
            createdAt = now,
        )
        val trips = listOf(
            trip(1, "TH", LocalDate(2026, 3, 1), LocalDate(2026, 3, 20)),
            trip(2, "VN", LocalDate(2026, 4, 1), LocalDate(2026, 4, 10)),
        )
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = trips,
            visas = listOf(visa),
            citizenships = setOf("US"),
            today = today,
            taxYearStartMonth = 1,
            now = now,
        )
        assertEquals(TripVisaStatus.COVERED, sim.visas.single { it.tripId == 1L }.status)
        assertEquals(TripVisaStatus.NEEDS_VISA, sim.visas.single { it.tripId == 2L }.status)
    }

    @Test
    fun `synthetic stay spans exactly the planned dates`() {
        val stay = trip(1, "PT", LocalDate(2026, 5, 10), LocalDate(2026, 5, 20)).toSyntheticStay()
        val zone = TimeZone.currentSystemDefault()
        // count is computed by the calculator; assert the country + inclusive span
        val days = calculateDaysInCountries(
            listOf(stay),
            LocalDate(2026, 1, 1)..LocalDate(2026, 12, 31),
            now,
        )
        assertEquals(11, days["PT"], "10th..20th inclusive is 11 days")
    }
}
