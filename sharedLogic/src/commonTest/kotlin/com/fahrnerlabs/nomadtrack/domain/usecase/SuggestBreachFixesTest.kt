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

class SuggestBreachFixesTest {

    private val today = LocalDate(2026, 1, 1)
    private val now = today.atStartOfDayIn(TimeZone.UTC)

    private fun trip(id: Long, country: String, start: LocalDate, end: LocalDate) =
        PlannedTrip(id, country, start, end, PlannedTripStatus.BOOKED, null, now)

    private fun fixes(trips: List<PlannedTrip>, citizenships: Set<String> = setOf("US")) =
        suggestBreachFixes(
            realStays = emptyList(),
            plannedTrips = trips,
            visas = emptyList(),
            citizenships = citizenships,
            today = today,
            taxYearStartMonth = 1,
            now = now,
        )

    @Test
    fun noBreachYieldsNoFixes() {
        val trips = listOf(trip(1, "IT", LocalDate(2026, 3, 1), LocalDate(2026, 3, 20)))
        assertTrue(fixes(trips).isEmpty())
    }

    @Test
    fun schengenBreachSuggestsShorteningThatClearsIt() {
        // 100 Schengen days in one window: FR 60d + ES 40d → over 90.
        val trips = listOf(
            trip(1, "FR", LocalDate(2026, 2, 1), LocalDate(2026, 3, 31)),
            trip(2, "ES", LocalDate(2026, 5, 1), LocalDate(2026, 6, 9)),
        )
        val result = fixes(trips)
        assertTrue(result.isNotEmpty(), "expected at least one fix")
        assertTrue(result.all { it.rule == BreachRule.SCHENGEN })
        // Applying the cheapest fix must actually clear the breach.
        val cheapest = result.first() as BreachFix.Shorten
        val patched = trips.map {
            if (it.id == cheapest.tripId) it.copy(endDate = cheapest.newEndDate) else it
        }
        val after = simulateTrips(emptyList(), patched, emptyList(), setOf("US"), today, 1, now)
        assertEquals(false, after.schengen?.breaches, "cheapest fix should clear the Schengen breach")
    }

    @Test
    fun residencyBreachSuggestsShorteningTheOffendingCountry() {
        // 200 days TH in the tax year → over 183.
        val trips = listOf(trip(1, "TH", LocalDate(2026, 1, 1), LocalDate(2026, 7, 19)))
        val result = fixes(trips)
        assertTrue(result.any { it.rule == BreachRule.RESIDENCY && it.countryCode == "TH" })
        val fix = result.first { it.rule == BreachRule.RESIDENCY }
        val shorten = fix as BreachFix.Shorten
        val patched = trips.map {
            if (it.id == shorten.tripId) it.copy(endDate = shorten.newEndDate) else it
        }
        val after = simulateTrips(emptyList(), patched, emptyList(), setOf("US"), today, 1, now)
        assertEquals(false, after.residency.first { it.countryCode == "TH" }.crosses)
    }

    @Test
    fun schengenExemptTravellerGetsNoSchengenFix() {
        val trips = listOf(trip(1, "FR", LocalDate(2026, 2, 1), LocalDate(2026, 6, 30)))
        assertTrue(fixes(trips, citizenships = setOf("DE")).none { it.rule == BreachRule.SCHENGEN })
    }
}
