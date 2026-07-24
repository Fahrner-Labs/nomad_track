package com.fahrnerlabs.nomadtrack.domain.model

import com.fahrnerlabs.nomadtrack.domain.usecase.calculateDaysInCountries
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class CountryTimeZonesTest {

    @Test
    fun autoStayWithCaptureZoneUsesIt() {
        val stay = stay(country = "US", source = StaySource.AUTO, tz = "America/Los_Angeles")
        assertEquals(TimeZone.of("America/Los_Angeles"), stay.attributionZone())
    }

    @Test
    fun manualStayIgnoresCaptureZone() {
        // A manual entry may have been typed from anywhere — the recorded device
        // zone says where the USER'S PHONE was at typing time, not where the stay
        // happened. Country zone wins.
        val stay = stay(country = "JP", source = StaySource.MANUAL, tz = "Europe/Lisbon")
        assertEquals(TimeZone.of("Asia/Tokyo"), stay.attributionZone())
    }

    @Test
    fun legacyAutoStayFallsBackToCountryZone() {
        val stay = stay(country = "TH", source = StaySource.AUTO, tz = null)
        assertEquals(TimeZone.of("Asia/Bangkok"), stay.attributionZone())
    }

    @Test
    fun invalidCaptureZoneFallsBackToCountryZone() {
        val stay = stay(country = "DE", source = StaySource.AUTO, tz = "Not/A_Zone")
        assertEquals(TimeZone.of("Europe/Berlin"), stay.attributionZone())
    }

    @Test
    fun unknownCountryFallsBackToUtc() {
        assertEquals(TimeZone.UTC, CountryTimeZones.zoneFor("ZZ"))
    }

    @Test
    fun dayCountingBucketsInTheCountryZoneNotUtc() {
        // Entry at 2026-03-02T01:00Z. In New York (UTC-5) that is still Mar 1,
        // 20:00 — the §1.10 property: the day bucket comes from where the user
        // WAS, not from UTC or from wherever the report is generated.
        val stay = stay(
            country = "US",
            source = StaySource.MANUAL,
            tz = null,
            entryAt = Instant.parse("2026-03-02T01:00:00Z"),
            exitAt = Instant.parse("2026-03-02T01:00:00Z"),
        )
        val days = calculateDaysInCountries(
            stays = listOf(stay),
            window = LocalDate(2026, 1, 1)..LocalDate(2026, 12, 31),
            now = Instant.parse("2026-06-15T00:00:00Z"),
        )
        // One presence day, and it must be Mar 1 (New York), not Mar 2 (UTC):
        // count for a window ending Mar 1 proves which date was bucketed.
        assertEquals(1, days["US"])
        val onlyMar1 = calculateDaysInCountries(
            stays = listOf(stay),
            window = LocalDate(2026, 1, 1)..LocalDate(2026, 3, 1),
            now = Instant.parse("2026-06-15T00:00:00Z"),
        )
        assertEquals(1, onlyMar1["US"], "the presence day is Mar 1 in America/New_York")
    }

    private fun stay(
        country: String,
        source: StaySource,
        tz: String?,
        entryAt: Instant = Instant.parse("2026-03-01T12:00:00Z"),
        exitAt: Instant? = Instant.parse("2026-03-05T12:00:00Z"),
    ): CountryStay = CountryStay(
        id = 1,
        countryCode = country,
        entryAt = entryAt,
        exitAt = exitAt,
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.HIGH,
        notes = null,
        source = source,
        tz = tz,
    )
}
