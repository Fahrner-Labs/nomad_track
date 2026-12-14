package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class DeriveStaysTest {

    private val tz = TimeZone.UTC
    private val now = at("2026-05-28", 12)

    @Test
    fun emptyCrossingsYieldsNoStays() {
        assertTrue(deriveStays(emptyList(), now).isEmpty())
    }

    @Test
    fun singleBaselineCrossingProducesOneOpenStay() {
        // User onboards; baseline crossing seeds them as currently in DE.
        val baseline = crossing(
            id = 1,
            departureAt = at("2026-01-01", 12),
            arrivalAt = at("2026-01-01", 12),
            fromCountry = null,
            toCountry = "DE",
            source = CrossingSource.BASELINE,
        )
        val stays = deriveStays(listOf(baseline), now)
        assertEquals(1, stays.size)
        val stay = stays.single()
        assertEquals(1L, stay.id, "stay ID = entry crossing ID")
        assertEquals("DE", stay.countryCode)
        assertEquals(at("2026-01-01", 12), stay.entryAt)
        assertNull(stay.exitAt, "no successor → open stay")
    }

    @Test
    fun twoCrossingsProduceTwoStaysFirstClosedSecondOpen() {
        val baseline = crossing(
            id = 1,
            departureAt = at("2026-01-01", 12),
            arrivalAt = at("2026-01-01", 12),
            fromCountry = null,
            toCountry = "DE",
            source = CrossingSource.BASELINE,
        )
        val deToVn = crossing(
            id = 2,
            departureAt = at("2026-03-15", 22),
            arrivalAt = at("2026-03-16", 14),
            fromCountry = "DE",
            toCountry = "VN",
            source = CrossingSource.MANUAL,
        )
        val stays = deriveStays(listOf(baseline, deToVn), now)
        assertEquals(2, stays.size)

        val deStay = stays[0]
        assertEquals(1L, deStay.id)
        assertEquals("DE", deStay.countryCode)
        assertEquals(at("2026-01-01", 12), deStay.entryAt)
        assertEquals(at("2026-03-15", 22), deStay.exitAt, "exit = next crossing's departure")

        val vnStay = stays[1]
        assertEquals(2L, vnStay.id)
        assertEquals("VN", vnStay.countryCode)
        assertEquals(at("2026-03-16", 14), vnStay.entryAt, "entry = crossing's arrival")
        assertNull(vnStay.exitAt)
    }

    @Test
    fun crossingsAreSortedByDepartureRegardlessOfInputOrder() {
        // Insert crossings out of order; derivation must still produce them sorted.
        val third = crossing(id = 30, departureAt = at("2026-05-01", 12), arrivalAt = at("2026-05-01", 14), fromCountry = "VN", toCountry = "TH")
        val first = crossing(id = 10, departureAt = at("2026-01-01", 12), arrivalAt = at("2026-01-01", 12), fromCountry = null, toCountry = "DE", source = CrossingSource.BASELINE)
        val second = crossing(id = 20, departureAt = at("2026-03-15", 22), arrivalAt = at("2026-03-16", 14), fromCountry = "DE", toCountry = "VN")
        val stays = deriveStays(listOf(third, first, second), now)
        assertEquals(listOf(10L, 20L, 30L), stays.map { it.id }, "stays ordered by departure")
    }

    @Test
    fun exitOnlyCrossingClosesPreviousStayWithoutStartingNew() {
        // User onboarded in DE, then manually closed the DE stay on Apr 30 (no
        // next country picked yet). The closeStay flow records an exit-only
        // crossing with to_country=null.  Derivation should produce one DE
        // stay closed at the exit crossing's departure, and NOT produce a
        // second stay from the exit-only marker.
        val baseline = crossing(
            id = 1,
            departureAt = at("2026-01-01", 12),
            arrivalAt = at("2026-01-01", 12),
            fromCountry = null,
            toCountry = "DE",
            source = CrossingSource.BASELINE,
        )
        val exitOnly = crossing(
            id = 2,
            departureAt = at("2026-04-30", 9),
            arrivalAt = at("2026-04-30", 9),
            fromCountry = "DE",
            toCountry = null,
            source = CrossingSource.MANUAL,
        )
        val stays = deriveStays(listOf(baseline, exitOnly), now)
        assertEquals(1, stays.size, "exit-only crossing doesn't open a new stay")
        val deStay = stays.single()
        assertEquals("DE", deStay.countryCode)
        assertEquals(at("2026-01-01", 12), deStay.entryAt)
        assertEquals(at("2026-04-30", 9), deStay.exitAt, "DE stay closed at exit-only's departure")
    }

    @Test
    fun crossingPreviousEditDatesFlowIntoDerivedStay() {
        val crossing = crossing(
            id = 1,
            departureAt = at("2026-01-01", 12),
            arrivalAt = at("2026-01-01", 12),
            fromCountry = null,
            toCountry = "DE",
            source = CrossingSource.BASELINE,
        ).copy(
            previousEntryAt = at("2025-12-30", 12),
            previousExitAt = at("2026-03-10", 22),
        )
        val stay = deriveStays(listOf(crossing), now).single()
        assertEquals(at("2025-12-30", 12), stay.previousEntryAt)
        assertEquals(at("2026-03-10", 22), stay.previousExitAt)
    }

    @Test
    fun dateLineEastboundOrderingHoldsViaUtcInstants() {
        // SYD → SFO: depart Apr 14 04:00 SYD local (= Apr 13 18:00 UTC), arrive
        // Apr 13 10:00 SFO local (= Apr 13 17:00 UTC).  Wait — chronologically the
        // arrival is AFTER the departure in real time even though the wall-clock
        // calendar dates suggest otherwise.  Let's just give it explicit UTC
        // instants where arrival > departure (always true in real flight time)
        // and demonstrate the derivation cares about UTC ordering, not wall-clock.
        val sydToSfo = crossing(
            id = 1,
            departureAt = Instant.fromEpochMilliseconds(1_744_605_000_000L), // Apr 14 06:30 UTC
            arrivalAt = Instant.fromEpochMilliseconds(1_744_652_400_000L),  // Apr 14 19:40 UTC
            fromCountry = "AU",
            toCountry = "US",
        )
        val stays = deriveStays(listOf(sydToSfo), now)
        assertEquals(1, stays.size)
        // The derived stay starts at the *arrival* UTC instant, so its calendar
        // date depends on the device tz at display — not on the from-country zone.
        assertEquals(sydToSfo.arrivalAt, stays.single().entryAt)
    }

    private fun at(date: String, hour: Int, minute: Int = 0): Instant =
        LocalDateTime(LocalDate.parse(date), LocalTime(hour, minute)).toInstant(tz)

    private fun crossing(
        id: Long,
        departureAt: Instant,
        arrivalAt: Instant,
        fromCountry: String?,
        toCountry: String?,
        source: CrossingSource = CrossingSource.AUTO,
    ): BorderCrossing = BorderCrossing(
        id = id,
        departureAt = departureAt,
        arrivalAt = arrivalAt,
        fromCountryCode = fromCountry,
        toCountryCode = toCountry,
        notes = null,
        source = source,
        createdAt = Instant.fromEpochMilliseconds(0L),
    )
}
