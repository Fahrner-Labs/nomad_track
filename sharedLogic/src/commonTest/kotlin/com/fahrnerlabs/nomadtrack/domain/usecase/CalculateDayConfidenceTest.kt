package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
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

class CalculateDayConfidenceTest {

    private val tz = TimeZone.UTC

    @Test
    fun emptyStayJustEntryDay() {
        val entry = at("2026-05-01", 8)
        val exit = at("2026-05-01", 20)
        val stay = stay("DE", entry, exit)
        val result = calculateDayConfidence(stay, emptyList(), emptyList(), tz, now = entry)
        assertEquals(1, result.size, "single-day stay yields one day score")
        assertEquals(StayConfidence.LOW, result.single().band)
        assertEquals(0.0, result.single().score, "no evidence at all → score 0")
    }

    @Test
    fun fourEvenlySpacedPingsScoresHigh() {
        // 4 buckets covered, no docs → score = 0.8 * 1.0 + 0.2 * 0.0 = 0.80 → VERIFIED edge.
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-01", 23, 59)
        val stay = stay("DE", entry, exit)
        val pings = listOf(
            ping("DE", "2026-05-01", 2),
            ping("DE", "2026-05-01", 8),
            ping("DE", "2026-05-01", 14),
            ping("DE", "2026-05-01", 20),
        )
        val day = calculateDayConfidence(stay, pings, emptyList(), tz, now = exit).single()
        assertEquals(4, day.coverageBuckets)
        assertEquals(1.0, day.pingFactor)
        // 0.80 lands on the VERIFIED edge — band threshold is inclusive on the low side.
        assertEquals(StayConfidence.VERIFIED, day.band)
    }

    @Test
    fun clusteredPingsScoreLower() {
        // All 4 pings within the same 6h bucket → coverage 1/4 → pingFactor 0.25 → LOW
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-01", 23, 59)
        val stay = stay("DE", entry, exit)
        val pings = listOf(
            ping("DE", "2026-05-01", 8),
            ping("DE", "2026-05-01", 9),
            ping("DE", "2026-05-01", 10),
            ping("DE", "2026-05-01", 11),
        )
        val day = calculateDayConfidence(stay, pings, emptyList(), tz, now = exit).single()
        assertEquals(1, day.coverageBuckets, "all 4 pings landed in the 06-12 bucket")
        assertEquals(StayConfidence.LOW, day.band)
    }

    @Test
    fun passportStampLiftsEntryAndExit() {
        // Stay: 2026-05-01 to 2026-05-03 (3 days). Passport stamp attached.
        // Day 1 (entry) and day 3 (exit) get 1.0 doc contribution → VERIFIED.
        // Day 2 (interior) gets 0.30 doc contribution → LOW.
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-03", 23, 59)
        val stay = stay("DE", entry, exit)
        val evidence = listOf(evidence(EvidenceType.PASSPORT_STAMP))
        val days = calculateDayConfidence(stay, emptyList(), evidence, tz, now = exit)
        assertEquals(3, days.size)
        assertEquals(StayConfidence.VERIFIED, days[0].band, "entry day with stamp")
        assertTrue(days[1].band == StayConfidence.LOW, "interior day with weak signal only")
        assertEquals(StayConfidence.VERIFIED, days[2].band, "exit day with stamp")
    }

    @Test
    fun bothStrongPingsAndStampReachVerified() {
        // 4-bucket pings + passport stamp on entry day → pingFactor 1.0, docFactor 1.0
        // score = 0.8 + 0.2 = 1.0 → VERIFIED.
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-01", 23, 59)
        val stay = stay("DE", entry, exit)
        val pings = listOf(
            ping("DE", "2026-05-01", 2),
            ping("DE", "2026-05-01", 8),
            ping("DE", "2026-05-01", 14),
            ping("DE", "2026-05-01", 20),
        )
        val evidence = listOf(evidence(EvidenceType.PASSPORT_STAMP))
        val day = calculateDayConfidence(stay, pings, evidence, tz, now = exit).single()
        assertEquals(1.0, day.score)
        assertEquals(StayConfidence.VERIFIED, day.band)
    }

    @Test
    fun pingsFromWrongCountryDontContribute() {
        // 4 pings on the day but in a different country (e.g. a brief border crossing
        // that didn't qualify as its own stay) — must not count toward this stay's
        // ping coverage.
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-01", 23, 59)
        val stay = stay("DE", entry, exit)
        val pings = listOf(
            ping("AT", "2026-05-01", 2),
            ping("AT", "2026-05-01", 8),
            ping("AT", "2026-05-01", 14),
            ping("AT", "2026-05-01", 20),
        )
        val day = calculateDayConfidence(stay, pings, emptyList(), tz, now = exit).single()
        assertEquals(0, day.coverageBuckets)
        assertEquals(StayConfidence.LOW, day.band)
    }

    @Test
    fun openStayUsesNowAsExit() {
        // Stay opens 2026-05-01, no exit. now = 2026-05-03 23:00. Expect 3 days emitted.
        val entry = at("2026-05-01", 0)
        val now = at("2026-05-03", 23)
        val stay = stay("DE", entry, exitAt = null)
        val days = calculateDayConfidence(stay, emptyList(), emptyList(), tz, now = now)
        assertEquals(3, days.size)
        assertEquals(LocalDate.parse("2026-05-01"), days.first().date)
        assertEquals(LocalDate.parse("2026-05-03"), days.last().date)
    }

    @Test
    fun hotelBookingLiftsAllDaysUniformly() {
        // 3-day stay with a hotel booking and no pings. Hotel contributes 0.80 to every day.
        // score = 0.8 * 0.80 + 0.2 * 0.0 = 0.64 → HIGH for every day.
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-03", 23, 59)
        val stay = stay("VN", entry, exit)
        val evidence = listOf(evidence(EvidenceType.HOTEL_BOOKING))
        val days = calculateDayConfidence(stay, emptyList(), evidence, tz, now = exit)
        assertEquals(3, days.size)
        for (d in days) {
            assertEquals(StayConfidence.HIGH, d.band, "day ${d.date} should be HIGH from hotel booking")
        }
    }

    private fun at(date: String, hour: Int, minute: Int = 0): Instant =
        LocalDateTime(LocalDate.parse(date), LocalTime(hour, minute)).toInstant(tz)

    private fun stay(country: String, entryAt: Instant, exitAt: Instant?): CountryStay = CountryStay(
        id = 1,
        countryCode = country,
        entryAt = entryAt,
        exitAt = exitAt,
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.LOW,
        notes = null,
        source = StaySource.AUTO,
    )

    private fun ping(country: String, date: String, hour: Int): LocationPing = LocationPing(
        id = 0,
        timestamp = LocalDateTime(LocalDate.parse(date), LocalTime(hour, 0)).toInstant(tz),
        latitude = 0.0,
        longitude = 0.0,
        accuracyMeters = 15.0,
        countryCode = country,
        source = PingSource.GPS,
        isMock = false,
    )

    private fun evidence(type: EvidenceType): Evidence = Evidence(
        id = 0,
        stayId = 1,
        type = type,
        filePath = "test/$type",
        createdAt = Instant.fromEpochMilliseconds(0L),
    )
}
