package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.export.StayCsvExporter
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.DayConfidence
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

class CalculateStayConfidenceTest {

    private val tz = TimeZone.UTC

    @Test
    fun emptyStayScoresLow() {
        assertEquals(StayConfidence.LOW, calculateStayConfidence(emptyList()))
    }

    @Test
    fun allDaysVerifiedScoresVerified() {
        val days = List(3) { day(score = 0.9) }
        assertEquals(StayConfidence.VERIFIED, calculateStayConfidence(days))
    }

    @Test
    fun mixedBandsAverageToHigh() {
        // 0.9 and 0.3 average to 0.6 → HIGH (threshold inclusive).
        assertEquals(
            StayConfidence.HIGH,
            calculateStayConfidence(listOf(day(0.9), day(0.3))),
        )
    }

    @Test
    fun mixedBandsAverageToMedium() {
        // 0.9 and 0.1 average to 0.5 → MEDIUM.
        assertEquals(
            StayConfidence.MEDIUM,
            calculateStayConfidence(listOf(day(0.9), day(0.1))),
        )
    }

    @Test
    fun mixedBandsAverageToLow() {
        // 0.5 and 0.1 average to 0.3 → LOW.
        assertEquals(
            StayConfidence.LOW,
            calculateStayConfidence(listOf(day(0.5), day(0.1))),
        )
    }

    @Test
    fun stayWithEveryDayVerifiedScoresVerified() {
        val stay = stay("DE", "2026-05-01", "2026-05-02")
        val pings = listOf("2026-05-01", "2026-05-02").flatMap { date ->
            listOf(2, 8, 14, 20).map { hour -> ping(date, hour) }
        }
        assertEquals(
            StayConfidence.VERIFIED,
            calculateStayConfidence(stay, pings, emptyList(), now = at("2026-05-02", 23, 59)),
        )
    }

    @Test
    fun mixedDayBandsBandTheAverage() {
        // Day 1 is fully pinged (0.8, VERIFIED); day 2 has nothing (0.0, LOW).
        // The two-day average is 0.4 → MEDIUM (no neighbor smoothing under 3 days).
        val stay = stay("DE", "2026-05-01", "2026-05-02")
        val pings = listOf(2, 8, 14, 20).map { hour -> ping("2026-05-01", hour) }
        assertEquals(
            StayConfidence.MEDIUM,
            calculateStayConfidence(stay, pings, emptyList(), now = at("2026-05-02", 23, 59)),
        )
    }

    @Test
    fun eachStayBandsFromItsOwnWindowNotTheWholeList() {
        // Overview's recent stays and Country Detail enrich a *list*; each stay
        // must score only from its own country and dates. A list-wide average or
        // a shared ping window would wrongly lift the evidence-free stay.
        val verified = stay("DE", "2026-05-01", "2026-05-02", id = 1)
        val empty = stay("DE", "2026-06-01", "2026-06-02", id = 2)
        val other = stay("FR", "2026-05-01", "2026-05-02", id = 3)
        val pings =
            listOf("2026-05-01", "2026-05-02").flatMap { date ->
                listOf(2, 8, 14, 20).map { hour -> ping(date, hour, country = "DE") }
            } +
                listOf("2026-05-01", "2026-05-02").flatMap { date ->
                    listOf(2, 8, 14, 20).map { hour -> ping(date, hour, country = "FR") }
                }

        val enriched = listOf(verified, empty, other).withCalculatedConfidence(
            pings = pings,
            evidence = emptyList(),
            now = at("2026-06-02", 23, 59),
        )

        assertEquals(StayConfidence.VERIFIED, enriched[0].confidence)
        assertEquals(StayConfidence.LOW, enriched[1].confidence)
        assertEquals(StayConfidence.VERIFIED, enriched[2].confidence)
    }

    @Test
    fun listAndExportEnrichmentReplacesTheLowPlaceholder() {
        // Derivation writes LOW on every stay. The list/PDF/CSV enrichment
        // must overwrite it with the day-score average.
        val stays = listOf(stay("DE", "2026-05-01", "2026-05-02"))
        val evidence = listOf(
            Evidence(
                id = 1,
                type = EvidenceType.LODGING,
                filePath = "hotel.pdf",
                createdAt = at("2026-05-01", 0),
                countryCode = "DE",
            ),
        )
        val enriched = stays.withCalculatedConfidence(
            pings = emptyList(),
            evidence = evidence,
            now = at("2026-05-02", 23, 59),
        )
        // A lodging document lifts each day to 0.64 → HIGH, and the stored
        // placeholder was LOW, so this proves the value is recomputed.
        assertEquals(StayConfidence.HIGH, enriched.single().confidence)

        val csv = StringBuilder()
        StayCsvExporter.write(enriched, csv, nowForOpenStays = at("2026-05-02", 23, 59))
        val confidenceColumn = csv.toString().lines()[1].split(',')[8]
        assertEquals("HIGH", confidenceColumn)
    }

    private fun day(score: Double): DayConfidence = DayConfidence(
        date = LocalDate.parse("2026-05-01"),
        score = score,
        band = scoreToBand(score),
        pingFactor = 0.0,
        docFactor = 0.0,
        pingCount = 0,
        coverageBuckets = 0,
        evidenceTypes = emptySet(),
    )

    private fun at(date: String, hour: Int, minute: Int = 0): kotlin.time.Instant =
        LocalDateTime(LocalDate.parse(date), LocalTime(hour, minute)).toInstant(tz)

    private fun stay(country: String, entry: String, exit: String?, id: Long = 1): CountryStay = CountryStay(
        id = id,
        countryCode = country,
        entryAt = at(entry, 0),
        exitAt = exit?.let { at(it, 23, 59) },
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.LOW,
        notes = null,
        source = StaySource.AUTO,
        tz = "UTC",
    )

    private fun ping(date: String, hour: Int, country: String = "DE"): LocationPing = LocationPing(
        id = 0,
        timestamp = at(date, hour),
        latitude = 0.0,
        longitude = 0.0,
        accuracyMeters = 10.0,
        countryCode = country,
        source = PingSource.GPS,
        isMock = false,
        tz = "UTC",
    )
}
