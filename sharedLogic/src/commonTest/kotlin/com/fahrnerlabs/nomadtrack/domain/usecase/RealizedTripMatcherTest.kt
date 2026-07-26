package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class RealizedTripMatcherTest {

    private val today = LocalDate(2026, 6, 1)
    private val now = today.atStartOfDayIn(TimeZone.UTC)

    private fun trip(id: Long, country: String, start: LocalDate, end: LocalDate) =
        PlannedTrip(id, country, start, end, PlannedTripStatus.BOOKED, null, now)

    private fun stay(id: Long, country: String, entry: LocalDate, exit: LocalDate?) = CountryStay(
        id = id,
        countryCode = country,
        entryAt = entry.atStartOfDayIn(TimeZone.UTC),
        exitAt = exit?.atStartOfDayIn(TimeZone.UTC),
        entryLat = null, entryLng = null, exitLat = null, exitLng = null,
        confidence = StayConfidence.HIGH, notes = null,
        source = StaySource.MANUAL, tz = null,
    )

    @Test
    fun pastTripWithOverlappingStayMatches() {
        val trips = listOf(trip(1, "ES", LocalDate(2026, 3, 1), LocalDate(2026, 3, 20)))
        val stays = listOf(stay(10, "ES", LocalDate(2026, 3, 2), LocalDate(2026, 3, 22)))
        val matches = matchRealizedTrips(trips, stays, today, now)
        assertEquals(listOf(TripStayMatch(tripId = 1, stayId = 10)), matches)
    }

    @Test
    fun futureTripDoesNotMatch() {
        val trips = listOf(trip(1, "ES", LocalDate(2026, 9, 1), LocalDate(2026, 9, 20)))
        val stays = listOf(stay(10, "ES", LocalDate(2026, 3, 2), LocalDate(2026, 3, 22)))
        assertTrue(matchRealizedTrips(trips, stays, today, now).isEmpty())
    }

    @Test
    fun startedTripWithOpenStayMatches() {
        // Trip began, still ongoing, and the recorded stay is open (exitAt null).
        val trips = listOf(trip(1, "PT", LocalDate(2026, 5, 25), LocalDate(2026, 6, 10)))
        val stays = listOf(stay(10, "PT", LocalDate(2026, 5, 26), exit = null))
        val matches = matchRealizedTrips(trips, stays, today, now)
        assertEquals(1, matches.size)
        assertEquals(10, matches.first().stayId)
    }

    @Test
    fun pastTripWithNoRecordedPresenceDoesNotMatch() {
        // The trip happened per the plan, but tracking recorded no stay there
        // (cancelled? missed?). Booking stays intent-only — no graduation.
        val trips = listOf(trip(1, "ES", LocalDate(2026, 3, 1), LocalDate(2026, 3, 20)))
        val stays = listOf(stay(10, "FR", LocalDate(2026, 3, 2), LocalDate(2026, 3, 22)))
        assertTrue(matchRealizedTrips(trips, stays, today, now).isEmpty())
    }

    @Test
    fun nonOverlappingSameCountryStayDoesNotMatch() {
        val trips = listOf(trip(1, "ES", LocalDate(2026, 3, 1), LocalDate(2026, 3, 20)))
        val stays = listOf(stay(10, "ES", LocalDate(2026, 1, 1), LocalDate(2026, 1, 15)))
        assertTrue(matchRealizedTrips(trips, stays, today, now).isEmpty())
    }
}
