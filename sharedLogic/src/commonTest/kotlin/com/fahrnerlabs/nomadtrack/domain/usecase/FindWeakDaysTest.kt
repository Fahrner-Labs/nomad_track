package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class FindWeakDaysTest {

    private val tz = TimeZone.UTC
    private val now = at("2026-05-28", 12)

    @Test
    fun emptyInputsReturnEmpty() {
        val result = findWeakDays(
            stays = emptyList(),
            pings = emptyList(),
            evidence = emptyList(),
            windowStart = LocalDate.parse("2026-02-27"),
            windowEnd = LocalDate.parse("2026-05-28"),
            now = now,
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun stayOutsideWindowIsSkipped() {
        // Stay ended 6 months ago — window is last 90 days. Even though the stay
        // has weak days, none fall inside the window.
        val stay = stay(id = 1, country = "DE", entry = at("2025-10-01", 0), exit = at("2025-10-05", 0))
        val result = findWeakDays(
            stays = listOf(stay),
            pings = emptyList(),
            evidence = emptyList(),
            windowStart = LocalDate.parse("2026-02-27"),
            windowEnd = LocalDate.parse("2026-05-28"),
            now = now,
        )
        assertTrue(result.isEmpty(), "stay entirely before window must not contribute")
    }

    @Test
    fun stayPartiallyOverlappingWindowYieldsOnlyInWindowDays() {
        // 10-day stay from Feb 23 to Mar 4. Window starts Feb 27. No evidence, no pings
        // → every day is LOW. Result should include Feb 27 .. Mar 4 = 6 entries.
        val stay = stay(
            id = 1,
            country = "DE",
            entry = at("2026-02-23", 0),
            exit = at("2026-03-04", 23),
        )
        val result = findWeakDays(
            stays = listOf(stay),
            pings = emptyList(),
            evidence = emptyList(),
            windowStart = LocalDate.parse("2026-02-27"),
            windowEnd = LocalDate.parse("2026-05-28"),
            now = now,
        )
        assertEquals(6, result.size)
        assertEquals(LocalDate.parse("2026-03-04"), result.first().date, "newest first")
        assertEquals(LocalDate.parse("2026-02-27"), result.last().date, "oldest last")
    }

    @Test
    fun strongDaysAreOmitted() {
        // 3-day stay with passport stamp + good pings on every day → no weak days.
        val stay = stay(
            id = 1,
            country = "DE",
            entry = at("2026-05-10", 0),
            exit = at("2026-05-12", 23),
        )
        val pings = listOf(
            ping("DE", "2026-05-10", 2), ping("DE", "2026-05-10", 8),
            ping("DE", "2026-05-10", 14), ping("DE", "2026-05-10", 20),
            ping("DE", "2026-05-11", 2), ping("DE", "2026-05-11", 8),
            ping("DE", "2026-05-11", 14), ping("DE", "2026-05-11", 20),
            ping("DE", "2026-05-12", 2), ping("DE", "2026-05-12", 8),
            ping("DE", "2026-05-12", 14), ping("DE", "2026-05-12", 20),
        )
        val result = findWeakDays(
            stays = listOf(stay),
            pings = pings,
            evidence = listOf(evidence(stayId = 1, type = EvidenceType.IDENTITY, country = "DE")),
            windowStart = LocalDate.parse("2026-02-27"),
            windowEnd = LocalDate.parse("2026-05-28"),
            now = now,
        )
        assertTrue(result.isEmpty(), "well-evidenced stay must not surface any weak days")
    }

    @Test
    fun newestFirstAcrossStays() {
        // Two separate weak stays. Result must interleave entries by date desc
        // regardless of stay order in the input.
        val stayOlder = stay(id = 1, country = "DE", entry = at("2026-03-01", 0), exit = at("2026-03-02", 23))
        val stayNewer = stay(id = 2, country = "FR", entry = at("2026-05-15", 0), exit = at("2026-05-16", 23))
        val result = findWeakDays(
            stays = listOf(stayOlder, stayNewer),
            pings = emptyList(),
            evidence = emptyList(),
            windowStart = LocalDate.parse("2026-02-27"),
            windowEnd = LocalDate.parse("2026-05-28"),
            now = now,
        )
        assertEquals(4, result.size)
        assertEquals(LocalDate.parse("2026-05-16"), result[0].date)
        assertEquals(2L, result[0].stayId)
        assertEquals(LocalDate.parse("2026-05-15"), result[1].date)
        assertEquals(LocalDate.parse("2026-03-02"), result[2].date)
        assertEquals(1L, result[2].stayId)
    }

    private fun at(date: String, hour: Int, minute: Int = 0): Instant =
        LocalDateTime(LocalDate.parse(date), LocalTime(hour, minute)).toInstant(tz)

    private fun stay(id: Long, country: String, entry: Instant, exit: Instant?): CountryStay = CountryStay(
        id = id,
        countryCode = country,
        entryAt = entry,
        exitAt = exit,
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.LOW,
        notes = null,
        source = StaySource.AUTO,
        // AUTO stays bucket in their capture zone (§1.10); pin UTC so the
        // test's UTC-built instants keep their literal dates and hours.
        tz = "UTC",
    )

    private fun ping(country: String, date: String, hour: Int): LocationPing = LocationPing(
        id = 0,
        timestamp = LocalDateTime(LocalDate.parse(date), LocalTime(hour, 0)).toInstant(tz),
        latitude = 0.0,
        longitude = 0.0,
        accuracyMeters = 15.0,
        countryCode = country,
        source = com.fahrnerlabs.nomadtrack.domain.model.PingSource.GPS,
        isMock = false,
    )

    private fun evidence(
        stayId: Long,
        type: EvidenceType,
        country: String? = null,
    ): Evidence {
        @Suppress("UNUSED_PARAMETER") val unusedStayId = stayId  // legacy test arg, no longer modeled
        return Evidence(
            id = 0,
            type = type,
            filePath = "test/$type",
            createdAt = Instant.fromEpochMilliseconds(0L),
            countryCode = country,
        )
    }
}
