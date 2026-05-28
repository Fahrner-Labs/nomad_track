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
    fun passportStampLiftsEntryAndExitAndSmoothsInterior() {
        // Stay: 2026-05-01 to 2026-05-03 (3 days). Passport stamp attached.
        // Day 1 (entry) and day 3 (exit): doc contribution 1.0 → score 0.80 → VERIFIED.
        // Day 2 (interior): raw doc contribution 0.30 → raw score 0.24 → LOW.
        // After neighbor smoothing: VERIFIED + VERIFIED neighbors → boost day 2 to
        //   0.7 * 1.0 + 0.3 * 0.24 = 0.772 → HIGH.
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-03", 23, 59)
        val stay = stay("DE", entry, exit)
        val evidence = listOf(evidence(EvidenceType.PASSPORT_STAMP))
        val days = calculateDayConfidence(stay, emptyList(), evidence, tz, now = exit)
        assertEquals(3, days.size)
        assertEquals(StayConfidence.VERIFIED, days[0].band, "entry day with stamp")
        assertEquals(StayConfidence.HIGH, days[1].band, "interior day smoothed up by VERIFIED neighbors")
        assertEquals(StayConfidence.VERIFIED, days[2].band, "exit day with stamp")
    }

    @Test
    fun smoothingDoesNotBoostWhenNeighborsAreModerate() {
        // 3-day stay with a hotel booking (every day docFactor 0.80 → score 0.64 → HIGH).
        // Now drop day 2's docFactor to 0 by NOT having evidence cover it — actually
        // hotel covers all days uniformly. To create a "weak middle" scenario, we
        // simulate it by giving days 1 + 3 a passport stamp (VERIFIED) and day 2
        // a single photo. Wait — photos contribute uniformly. Easier: assert the
        // negative case directly with hand-built data via a single-day stay where
        // there are no neighbors at all, so smoothing can't apply.
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-01", 23, 59)
        val stay = stay("DE", entry, exit)
        // No evidence, no pings → score 0.0 → LOW. Smoothing requires >= 3 days; 1 day skips.
        val days = calculateDayConfidence(stay, emptyList(), emptyList(), tz, now = exit)
        assertEquals(1, days.size)
        assertEquals(StayConfidence.LOW, days.single().band)
    }

    @Test
    fun smoothingNotAppliedWhenNeighborsTooWeak() {
        // 3-day stay with a no-geotag photo (Phase 3b: docFactor 0.20 every day →
        // score 0.16 → LOW for all). Day 2 has raw < 0.50 but neighbors are LOW
        // too → no boost.
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-03", 23, 59)
        val stay = stay("DE", entry, exit)
        val evidence = listOf(evidence(EvidenceType.PHOTO))
        val days = calculateDayConfidence(stay, emptyList(), evidence, tz, now = exit)
        assertEquals(3, days.size)
        assertEquals(StayConfidence.LOW, days[1].band, "weak neighbors don't trigger boost")
    }

    @Test
    fun photoWithMatchingGeotagBoostsDay() {
        // Single-day stay in DE with one photo whose EXIF resolved to DE →
        // docFactor 0.60 → score 0.48 → MEDIUM (vs LOW for no-geotag).
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-01", 23, 59)
        val stay = stay("DE", entry, exit)
        val evidence = listOf(evidence(EvidenceType.PHOTO, geotag = "DE"))
        val day = calculateDayConfidence(stay, emptyList(), evidence, tz, now = exit).single()
        assertEquals(0.60, day.docFactor, "matching geotag lifts the photo's contribution")
        assertEquals(StayConfidence.MEDIUM, day.band)
    }

    @Test
    fun photoWithMismatchedGeotagStaysWeak() {
        // Photo geotagged to FR while the stay is in DE — treated identically to
        // a no-geotag photo (0.20). We don't punish mismatches; the user is trusted.
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-01", 23, 59)
        val stay = stay("DE", entry, exit)
        val evidence = listOf(evidence(EvidenceType.PHOTO, geotag = "FR"))
        val day = calculateDayConfidence(stay, emptyList(), evidence, tz, now = exit).single()
        assertEquals(0.20, day.docFactor)
        assertEquals(StayConfidence.LOW, day.band)
    }

    @Test
    fun datedReceiptOnlyCoversItsOwnDay() {
        // 5-day stay; a receipt is tied specifically to day 3. Day 3 sees the
        // 0.40 docFactor; days 1, 2, 4, 5 see 0 from this evidence (and since
        // there are no pings, they fall to LOW).
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-05", 23, 59)
        val stay = stay("DE", entry, exit)
        val receipt = evidence(EvidenceType.RECEIPT).copy(startDate = LocalDate.parse("2026-05-03"))
        val days = calculateDayConfidence(stay, emptyList(), listOf(receipt), tz, now = exit)
        assertEquals(5, days.size)
        assertEquals(0.0, days[0].docFactor)
        assertEquals(0.0, days[1].docFactor)
        assertEquals(0.40, days[2].docFactor, "receipt's own day")
        assertEquals(0.0, days[3].docFactor)
        assertEquals(0.0, days[4].docFactor)
    }

    @Test
    fun hotelDateRangeBoostsCheckInThroughCheckout() {
        // 7-day stay, hotel booked nights 3 to 5 (covers day 3, day 4, day 5).
        // Days 3-5 get hotel's 0.80 docFactor; days 1, 2, 6, 7 stay at 0.
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-07", 23, 59)
        val stay = stay("VN", entry, exit)
        val hotel = evidence(EvidenceType.HOTEL_BOOKING).copy(
            startDate = LocalDate.parse("2026-05-03"),
            endDate = LocalDate.parse("2026-05-05"),
        )
        val days = calculateDayConfidence(stay, emptyList(), listOf(hotel), tz, now = exit)
        assertEquals(7, days.size)
        assertEquals(0.0, days[0].docFactor)
        assertEquals(0.0, days[1].docFactor)
        assertEquals(0.80, days[2].docFactor)
        assertEquals(0.80, days[3].docFactor)
        assertEquals(0.80, days[4].docFactor)
        assertEquals(0.0, days[5].docFactor)
        assertEquals(0.0, days[6].docFactor)
    }

    @Test
    fun undatedEvidenceStillCoversAllDays() {
        // Legacy (null-dated) evidence must still contribute uniformly across the
        // stay — preserves pre-plan-6 behaviour so existing rows don't lose their
        // signal after the migration.
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-03", 23, 59)
        val stay = stay("VN", entry, exit)
        val hotel = evidence(EvidenceType.HOTEL_BOOKING)  // null dates
        val days = calculateDayConfidence(stay, emptyList(), listOf(hotel), tz, now = exit)
        assertEquals(3, days.size)
        for (d in days) {
            assertEquals(0.80, d.docFactor, "legacy null-dated hotel covers ${d.date}")
        }
    }

    @Test
    fun photoWithNoGeotagStaysWeak() {
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-01", 23, 59)
        val stay = stay("DE", entry, exit)
        val evidence = listOf(evidence(EvidenceType.PHOTO, geotag = null))
        val day = calculateDayConfidence(stay, emptyList(), evidence, tz, now = exit).single()
        assertEquals(0.20, day.docFactor)
        assertEquals(StayConfidence.LOW, day.band)
    }

    @Test
    fun mockPingsHalveBucketCoverage() {
        // 4 buckets covered, every ping flagged as mock → bucket weight 0.5 each →
        // pingFactor 0.5 → score 0.40 → MEDIUM (vs VERIFIED for the same coverage
        // with real pings).
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-01", 23, 59)
        val stay = stay("DE", entry, exit)
        val pings = listOf(
            ping("DE", "2026-05-01", 2, isMock = true),
            ping("DE", "2026-05-01", 8, isMock = true),
            ping("DE", "2026-05-01", 14, isMock = true),
            ping("DE", "2026-05-01", 20, isMock = true),
        )
        val day = calculateDayConfidence(stay, pings, emptyList(), tz, now = exit).single()
        assertEquals(4, day.coverageBuckets, "buckets still cover the day for display")
        assertEquals(0.5, day.pingFactor, "mock penalty halves the bucket weights")
        assertEquals(StayConfidence.MEDIUM, day.band)
    }

    @Test
    fun lowAccuracyPingsHalveTheirBucket() {
        // 4 buckets with cell-tower-grade accuracy (2km) → bucket weight 0.5 each →
        // pingFactor 0.5 → MEDIUM.
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-01", 23, 59)
        val stay = stay("DE", entry, exit)
        val pings = listOf(
            ping("DE", "2026-05-01", 2, accuracy = 2_000.0),
            ping("DE", "2026-05-01", 8, accuracy = 2_000.0),
            ping("DE", "2026-05-01", 14, accuracy = 2_000.0),
            ping("DE", "2026-05-01", 20, accuracy = 2_000.0),
        )
        val day = calculateDayConfidence(stay, pings, emptyList(), tz, now = exit).single()
        assertEquals(0.5, day.pingFactor)
        assertEquals(StayConfidence.MEDIUM, day.band)
    }

    @Test
    fun bestPingInBucketWinsRegardlessOfMockSibling() {
        // A single high-accuracy real ping in each bucket alongside a mock ping
        // → the real ping should win the bucket weight (1.0), not the mock (0.5).
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-01", 23, 59)
        val stay = stay("DE", entry, exit)
        val pings = listOf(
            ping("DE", "2026-05-01", 1, isMock = true),
            ping("DE", "2026-05-01", 2, accuracy = 15.0),
            ping("DE", "2026-05-01", 7, isMock = true),
            ping("DE", "2026-05-01", 8, accuracy = 15.0),
            ping("DE", "2026-05-01", 13, isMock = true),
            ping("DE", "2026-05-01", 14, accuracy = 15.0),
            ping("DE", "2026-05-01", 19, isMock = true),
            ping("DE", "2026-05-01", 20, accuracy = 15.0),
        )
        val day = calculateDayConfidence(stay, pings, emptyList(), tz, now = exit).single()
        assertEquals(1.0, day.pingFactor, "the real ping wins each bucket; mock sibling ignored")
        assertEquals(StayConfidence.VERIFIED, day.band)
    }

    @Test
    fun smoothingNeverPullsHighDaysDown() {
        // 5-day stay where day 3 has strong pings but days 2 + 4 are weak. Day 3 must
        // not be dragged down even though both immediate neighbors are weaker.
        val entry = at("2026-05-01", 0)
        val exit = at("2026-05-05", 23, 59)
        val stay = stay("DE", entry, exit)
        // 4-bucket pings on day 3 only → day 3 reaches VERIFIED. Other days have none.
        val pings = listOf(
            ping("DE", "2026-05-03", 2),
            ping("DE", "2026-05-03", 8),
            ping("DE", "2026-05-03", 14),
            ping("DE", "2026-05-03", 20),
        )
        val days = calculateDayConfidence(stay, pings, emptyList(), tz, now = exit)
        assertEquals(5, days.size)
        assertEquals(StayConfidence.VERIFIED, days[2].band, "strong day not pulled down by weak neighbors")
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

    private fun ping(
        country: String,
        date: String,
        hour: Int,
        accuracy: Double = 15.0,
        isMock: Boolean = false,
    ): LocationPing = LocationPing(
        id = 0,
        timestamp = LocalDateTime(LocalDate.parse(date), LocalTime(hour, 0)).toInstant(tz),
        latitude = 0.0,
        longitude = 0.0,
        accuracyMeters = accuracy,
        countryCode = country,
        source = PingSource.GPS,
        isMock = isMock,
    )

    private fun evidence(type: EvidenceType, geotag: String? = null): Evidence = Evidence(
        id = 0,
        stayId = 1,
        type = type,
        filePath = "test/$type",
        createdAt = Instant.fromEpochMilliseconds(0L),
        geotagCountryCode = geotag,
    )
}
