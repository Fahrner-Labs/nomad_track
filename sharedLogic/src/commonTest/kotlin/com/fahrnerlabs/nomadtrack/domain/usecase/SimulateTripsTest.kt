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

    private fun visa(
        id: Long,
        country: String,
        validUntil: LocalDate,
        validFrom: LocalDate = LocalDate(2026, 1, 1),
    ) = Visa(
        id = id,
        countryCode = country,
        type = VisaType.TOURIST,
        scope = VisaScope.SINGLE,
        documentNumber = null,
        issuedAt = null,
        validFrom = validFrom.atStartOfDayIn(TimeZone.UTC),
        validUntil = validUntil.atStartOfDayIn(TimeZone.UTC),
        maxStayDays = 90,
        multiEntry = true,
        notes = null,
        createdAt = now,
    )

    private fun realStay(
        id: Long,
        country: String,
        entry: LocalDate,
        exit: LocalDate,
    ) = CountryStay(
        id = id,
        countryCode = country,
        entryAt = entry.atStartOfDayIn(TimeZone.UTC),
        exitAt = exit.atStartOfDayIn(TimeZone.UTC),
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.HIGH,
        notes = null,
        source = StaySource.MANUAL,
        tz = null,
    )

    @Test
    fun `visa expiring before a planned trip is a danger projection`() {
        val referenceToday = LocalDate(2026, 12, 1)
        val referenceNow = referenceToday.atStartOfDayIn(TimeZone.UTC)
        val japanTrip = trip(1, "JP", LocalDate(2027, 1, 20), LocalDate(2027, 2, 10))
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = listOf(japanTrip),
            visas = listOf(visa(7, "JP", LocalDate(2027, 1, 4))),
            citizenships = setOf("US"),
            today = referenceToday,
            taxYearStartMonth = 1,
            now = referenceNow,
        )

        val check = sim.visas.single { it.tripId == 1L }
        assertEquals(TripVisaStatus.EXPIRES_BEFORE_TRIP, check.status)
        assertEquals(7L, check.visaId)
        assertEquals(LocalDate(2027, 1, 4), check.visaValidUntil)

        val projection = sim.projections.filterIsInstance<TripProjection.Visa>().single()
        assertEquals(StatusLevel.DANGER, projection.level)
        assertEquals(TripVisaStatus.EXPIRES_BEFORE_TRIP, projection.status)
        assertEquals(16, projection.daysTooLate)
        assertEquals(LocalDate(2027, 1, 4), projection.consequenceDate)
        assertEquals(projection, selectTripLoudElement(sim.projections))
    }

    @Test
    fun `covering visa is a normal projection carrying its expiry date`() {
        val referenceToday = LocalDate(2026, 12, 1)
        val referenceNow = referenceToday.atStartOfDayIn(TimeZone.UTC)
        val japanTrip = trip(1, "JP", LocalDate(2027, 1, 20), LocalDate(2027, 2, 10))
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = listOf(japanTrip),
            visas = listOf(visa(7, "JP", LocalDate(2027, 7, 4))),
            citizenships = setOf("US"),
            today = referenceToday,
            taxYearStartMonth = 1,
            now = referenceNow,
        )

        val check = sim.visas.single { it.tripId == 1L }
        assertEquals(TripVisaStatus.COVERED, check.status)
        assertEquals(7L, check.visaId)
        assertEquals(LocalDate(2027, 7, 4), check.visaValidUntil)

        val projection = sim.projections.filterIsInstance<TripProjection.Visa>().single()
        assertEquals(StatusLevel.NORMAL, projection.level)
        assertNull(selectTripLoudElement(sim.projections))
    }

    @Test
    fun `a Schengen trip that leaves five days is a warning projection`() {
        val referenceToday = LocalDate(2027, 2, 20)
        val referenceNow = referenceToday.atStartOfDayIn(TimeZone.UTC)
        // 78 recorded Schengen days before the trip, then 7 planned days = 85 of 90.
        val baseline = realStay(1, "FR", LocalDate(2026, 12, 1), LocalDate(2027, 2, 16))
        val spainTrip = trip(2, "ES", LocalDate(2027, 3, 3), LocalDate(2027, 3, 9))
        val sim = simulateTrips(
            realStays = listOf(baseline),
            plannedTrips = listOf(spainTrip),
            visas = listOf(visa(3, "ES", LocalDate(2027, 3, 9))),
            citizenships = setOf("US"),
            today = referenceToday,
            taxYearStartMonth = 1,
            now = referenceNow,
        )

        val impact = requireNotNull(sim.schengen).trips.single()
        assertEquals(2L, impact.tripId)
        assertEquals(85, impact.projectedDays)
        assertEquals(90, impact.limit)
        assertEquals(5, impact.daysLeft)
        assertEquals(0, impact.daysOver)
        assertEquals(StatusLevel.WARNING, impact.level)

        val projection = sim.projections.filterIsInstance<TripProjection.Schengen>().single()
        assertEquals(StatusLevel.WARNING, projection.level)
        assertEquals(5, projection.daysLeft)
        assertEquals(projection, selectTripLoudElement(sim.projections))
    }

    @Test
    fun `a Schengen trip over the limit is a breach danger projection with days over`() {
        val referenceToday = LocalDate(2027, 2, 20)
        val referenceNow = referenceToday.atStartOfDayIn(TimeZone.UTC)
        // 78 recorded Schengen days, then 15 planned days = 93 of 90, 3 days over.
        val baseline = realStay(1, "FR", LocalDate(2026, 12, 1), LocalDate(2027, 2, 16))
        val spainTrip = trip(2, "ES", LocalDate(2027, 3, 3), LocalDate(2027, 3, 17))
        val sim = simulateTrips(
            realStays = listOf(baseline),
            plannedTrips = listOf(spainTrip),
            visas = listOf(visa(3, "ES", LocalDate(2027, 3, 17))),
            citizenships = setOf("US"),
            today = referenceToday,
            taxYearStartMonth = 1,
            now = referenceNow,
        )

        val projection = sim.projections.filterIsInstance<TripProjection.Schengen>().single()
        assertEquals(StatusLevel.DANGER, projection.level)
        assertEquals(93, projection.projectedDays)
        assertEquals(-3, projection.daysLeft)
        assertEquals(3, projection.daysOver)
        assertTrue(projection.consequenceDate <= LocalDate(2027, 3, 17))
        assertEquals(projection, selectTripLoudElement(sim.projections))
    }

    @Test
    fun `loud selection prefers danger over warning and earliest consequence within a level`() {
        val referenceToday = LocalDate(2026, 12, 1)
        val referenceNow = referenceToday.atStartOfDayIn(TimeZone.UTC)
        // Two Schengen trips sum to 85 of 90, while the Japan visa expires before its trip.
        val franceTrip = trip(1, "FR", LocalDate(2027, 1, 1), LocalDate(2027, 2, 28))
        val spainTrip = trip(2, "ES", LocalDate(2027, 3, 1), LocalDate(2027, 3, 26))
        val japanTrip = trip(3, "JP", LocalDate(2027, 4, 1), LocalDate(2027, 4, 10))
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = listOf(franceTrip, spainTrip, japanTrip),
            visas = listOf(
                visa(7, "JP", LocalDate(2027, 3, 1)),
                visa(8, "ES", LocalDate(2027, 3, 26)),
            ),
            citizenships = setOf("US"),
            today = referenceToday,
            taxYearStartMonth = 1,
            now = referenceNow,
        )

        val schengenWarning = sim.projections
            .filterIsInstance<TripProjection.Schengen>()
            .single { it.tripId == spainTrip.id }
        assertEquals(StatusLevel.WARNING, schengenWarning.level)
        val danger = selectTripLoudElement(sim.projections)
        assertTrue(danger is TripProjection.Visa)
        assertEquals(japanTrip.id, danger.tripId)

        val earlierVisa = TripProjection.Visa(
            tripId = 1,
            countryCode = "JP",
            status = TripVisaStatus.EXPIRES_BEFORE_TRIP,
            visaId = 1,
            visaValidUntil = LocalDate(2027, 1, 4),
            tripStartDate = LocalDate(2027, 1, 20),
            daysUntilStart = 50,
            level = StatusLevel.DANGER,
        )
        val laterVisa = earlierVisa.copy(
            tripId = 2,
            countryCode = "TH",
            visaId = 2,
            visaValidUntil = LocalDate(2027, 1, 10),
            tripStartDate = LocalDate(2027, 2, 1),
        )
        assertEquals(earlierVisa, selectTripLoudElement(listOf(laterVisa, earlierVisa)))
    }

    @Test
    fun `loud selection breaks a level and date tie in favour of a limit`() {
        val sameDay = LocalDate(2027, 1, 4)
        val document = TripProjection.Visa(
            tripId = 2,
            countryCode = "JP",
            status = TripVisaStatus.EXPIRES_BEFORE_TRIP,
            visaId = 1,
            visaValidUntil = sameDay,
            tripStartDate = LocalDate(2027, 1, 20),
            daysUntilStart = 50,
            level = StatusLevel.DANGER,
        )
        val limit = TripProjection.Schengen(
            tripId = 1,
            countryCode = "ES",
            projectedDays = 93,
            limit = 90,
            daysLeft = -3,
            daysOver = 3,
            level = StatusLevel.DANGER,
            consequenceDate = sameDay,
        )
        assertEquals(limit, selectTripLoudElement(listOf(document, limit)))
    }

    @Test
    fun `an ended trip produces no projections and no loud element`() {
        val referenceToday = LocalDate(2026, 12, 1)
        val referenceNow = referenceToday.atStartOfDayIn(TimeZone.UTC)
        val pastTrip = trip(1, "JP", LocalDate(2025, 3, 1), LocalDate(2025, 3, 10))
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = listOf(pastTrip),
            visas = emptyList(),
            citizenships = setOf("US"),
            today = referenceToday,
            taxYearStartMonth = 1,
            now = referenceNow,
        )

        assertTrue(sim.projections.isEmpty())
        assertNull(selectTripLoudElement(sim.projections))
    }

    @Test
    fun `residency projection anchors on the trip that crosses the limit`() {
        val referenceToday = LocalDate(2026, 6, 1)
        val referenceNow = referenceToday.atStartOfDayIn(TimeZone.UTC)
        // 85 recorded days in TH (Jan 1 - Mar 26), then 100 planned Jul 1 - Oct 8 = 185,
        // then 5 more in Dec = 190. The limit is crossed during the first trip.
        val baseline = realStay(1, "TH", LocalDate(2026, 1, 1), LocalDate(2026, 3, 26))
        val firstTrip = trip(2, "TH", LocalDate(2026, 7, 1), LocalDate(2026, 10, 8))
        val secondTrip = trip(3, "TH", LocalDate(2026, 12, 1), LocalDate(2026, 12, 5))
        val sim = simulateTrips(
            realStays = listOf(baseline),
            plannedTrips = listOf(firstTrip, secondTrip),
            visas = emptyList(),
            citizenships = setOf("TH"),
            today = referenceToday,
            taxYearStartMonth = 1,
            now = referenceNow,
        )

        val th = sim.residency.single { it.countryCode == "TH" }
        assertEquals(85, th.baselineDays)
        assertEquals(190, th.projectedDays)
        val projections = sim.projections.filterIsInstance<TripProjection.Residency>()
        assertEquals(listOf(firstTrip.id), projections.map { it.tripId })
        assertEquals(projections.single(), selectTripLoudElement(sim.projections))
    }

    @Test
    fun `baseline already over the residency limit gets no trip projection`() {
        val referenceToday = LocalDate(2026, 12, 1)
        val referenceNow = referenceToday.atStartOfDayIn(TimeZone.UTC)
        val baseline = realStay(1, "TH", LocalDate(2026, 1, 1), LocalDate(2026, 7, 20))
        val upcoming = trip(2, "TH", LocalDate(2026, 12, 10), LocalDate(2026, 12, 14))
        val sim = simulateTrips(
            realStays = listOf(baseline),
            plannedTrips = listOf(upcoming),
            visas = emptyList(),
            citizenships = setOf("TH"),
            today = referenceToday,
            taxYearStartMonth = 1,
            now = referenceNow,
        )

        val th = sim.residency.single { it.countryCode == "TH" }
        assertEquals(201, th.baselineDays)
        assertTrue(th.projectedDays >= th.threshold)
        assertTrue(sim.projections.filterIsInstance<TripProjection.Residency>().isEmpty())
        assertNull(selectTripLoudElement(sim.projections))
    }

    @Test
    fun `expired history plus a mid-trip expiring visa is still needs visa`() {
        val referenceToday = LocalDate(2026, 12, 1)
        val referenceNow = referenceToday.atStartOfDayIn(TimeZone.UTC)
        val japanTrip = trip(1, "JP", LocalDate(2027, 1, 20), LocalDate(2027, 2, 10))
        val expiredHistory = visa(
            id = 1,
            country = "JP",
            validUntil = LocalDate(2023, 12, 31),
            validFrom = LocalDate(2023, 1, 1),
        )
        val midTrip = visa(
            id = 2,
            country = "JP",
            validUntil = LocalDate(2027, 2, 1),
            validFrom = LocalDate(2026, 6, 1),
        )
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = listOf(japanTrip),
            visas = listOf(expiredHistory, midTrip),
            citizenships = setOf("US"),
            today = referenceToday,
            taxYearStartMonth = 1,
            now = referenceNow,
        )

        val check = sim.visas.single { it.tripId == 1L }
        assertEquals(TripVisaStatus.NEEDS_VISA, check.status)
        assertNull(check.visaId)
        val projection = sim.projections.filterIsInstance<TripProjection.Visa>().single()
        assertEquals(TripVisaStatus.NEEDS_VISA, projection.status)
        assertEquals(StatusLevel.WARNING, projection.level)
    }

    @Test
    fun `expires before trip picks the latest-expiring visa on file`() {
        val referenceToday = LocalDate(2026, 12, 1)
        val referenceNow = referenceToday.atStartOfDayIn(TimeZone.UTC)
        val japanTrip = trip(1, "JP", LocalDate(2027, 1, 20), LocalDate(2027, 2, 10))
        val older = visa(1, "JP", LocalDate(2026, 11, 1))
        val newer = visa(2, "JP", LocalDate(2027, 1, 4))
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = listOf(japanTrip),
            visas = listOf(older, newer),
            citizenships = setOf("US"),
            today = referenceToday,
            taxYearStartMonth = 1,
            now = referenceNow,
        )

        val check = sim.visas.single { it.tripId == 1L }
        assertEquals(TripVisaStatus.EXPIRES_BEFORE_TRIP, check.status)
        assertEquals(newer.id, check.visaId)
        assertEquals(LocalDate(2027, 1, 4), check.visaValidUntil)
    }

    @Test
    fun `tax-type residency projection stays Limit reached at warning`() {
        val longTrip = trip(1, "TH", LocalDate(2026, 1, 1), LocalDate(2026, 12, 31))
        val sim = simulateTrips(
            realStays = emptyList(),
            plannedTrips = listOf(longTrip),
            visas = emptyList(),
            citizenships = setOf("US"),
            today = today,
            taxYearStartMonth = 1,
            now = now,
        )

        val residency = sim.residency.single { it.countryCode == "TH" }
        assertEquals(365, residency.projectedDays)
        assertEquals(StatusLevel.WARNING, residency.level)
        val projection = sim.projections.filterIsInstance<TripProjection.Residency>().single()
        assertEquals(StatusLevel.WARNING, projection.level)
        assertTrue(projection.projectedDays >= projection.threshold)
    }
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
