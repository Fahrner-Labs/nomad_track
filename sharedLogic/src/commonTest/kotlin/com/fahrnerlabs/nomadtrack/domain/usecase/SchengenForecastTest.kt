package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.usecase.NoSchengenForecastReason.LIMIT_ALREADY_REACHED
import com.fahrnerlabs.nomadtrack.domain.usecase.NoSchengenForecastReason.NOT_APPLICABLE
import com.fahrnerlabs.nomadtrack.domain.usecase.NoSchengenForecastReason.NOT_WITHIN_HORIZON
import com.fahrnerlabs.nomadtrack.domain.usecase.NoSchengenForecastReason.NO_CURRENT_STAY
import com.fahrnerlabs.nomadtrack.domain.usecase.NoSchengenForecastReason.OUTSIDE_AREA
import com.fahrnerlabs.nomadtrack.domain.usecase.NoSchengenForecastReason.TOO_FEW_RECORDED_DAYS
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

/**
 * Spec tests for the Schengen forecast, docs/spec/schengen-forecast.md (FAH-662). The case ids (F1 ...) match the
 * spec's test table. Written first against a stub: FAH-671 implements [forecastSchengenLimit] and removes the
 * `@Ignore`, which is the only change these tests may need.
 *
 * Today is 2026-12-14 and "now" is 12:00 UTC that day, so open stays reach today in every European zone.
 */
@Ignore // Spec written first (FAH-662); FAH-671 makes it pass and removes this line.
class SchengenForecastTest {

    private val today = LocalDate(2026, 12, 14)
    private val now = Instant.parse("2026-12-14T12:00:00Z")

    /** The DESIGN.md sample: 16 old days leave the window from 24 Dec; a current stay since 14 Oct. */
    private val sample = listOf(
        stay("DE", "2026-06-27", "2026-07-12"),
        stay("FR", "2026-10-14", null),
    )

    // --- Estimates ---

    @Test
    fun f1_designSample_windowSays11JanWhereAStraightLineSays26Dec() {
        val f = estimate(sample)
        assertEquals(78, f.usedToday)
        assertEquals(LocalDate(2026, 12, 26), f.straightLineDate)
        assertEquals(LocalDate(2027, 1, 11), f.limitDate)
    }

    @Test
    fun f1_designSample_projectionRunsFromTodayToTheLimitDateOnePointPerDay() {
        val f = estimate(sample)
        assertEquals(29, f.projection.size)
        assertEquals(SchengenForecastPoint(today, 78), f.projection.first())
        assertEquals(SchengenForecastPoint(LocalDate(2027, 1, 11), 90), f.projection.last())
        // Rises to 87 on 23 Dec, stays flat while the old days leave (24 Dec to 8 Jan), then rises again.
        assertEquals(87, f.countOn(LocalDate(2026, 12, 23)))
        assertEquals(87, f.countOn(LocalDate(2026, 12, 24)))
        assertEquals(87, f.countOn(LocalDate(2027, 1, 8)))
        assertEquals(88, f.countOn(LocalDate(2027, 1, 9)))
    }

    @Test
    fun f1_usedTodayEqualsTheRecordedCountShownOnTheCard() {
        assertEquals(calculateSchengenDays(sample, today, now), estimate(sample).usedToday)
    }

    @Test
    fun f2_nothingLeavesTheWindow_limitDateEqualsTheStraightLine() {
        val f = estimate(listOf(stay("DE", "2026-10-26", null)))
        assertEquals(50, f.usedToday)
        assertEquals(LocalDate(2027, 1, 23), f.limitDate)
        assertEquals(f.straightLineDate, f.limitDate)
    }

    @Test
    fun f3_oneDayLeft_limitIsTomorrow() {
        val f = estimate(listOf(stay("DE", "2026-09-17", null)))
        assertEquals(89, f.usedToday)
        assertEquals(LocalDate(2026, 12, 15), f.limitDate)
    }

    @Test
    fun f4_limitExactlyAtTheHorizon_isShown() {
        // 30 used, 60 more days in the area: 90 on today + 60 = 12 Feb.
        val f = estimate(listOf(stay("DE", "2026-11-15", null)))
        assertEquals(LocalDate(2027, 2, 12), f.limitDate)
    }

    @Test
    fun f5_dayOnTheWindowStartCountsTodayAndLeavesTomorrow() {
        // 18 Jun is today - 179: inside today's window, outside tomorrow's.
        val stays = listOf(stay("IT", "2026-06-18", "2026-06-27"), stay("DE", "2026-10-11", null))
        val f = estimate(stays)
        assertEquals(75, f.usedToday)
        assertEquals(75, f.countOn(LocalDate(2026, 12, 15)))
        assertEquals(76, f.countOn(LocalDate(2026, 12, 25)))
        assertEquals(LocalDate(2026, 12, 29), f.straightLineDate)
        assertEquals(LocalDate(2027, 1, 8), f.limitDate)
    }

    @Test
    fun f6_staysWithGaps_onlyPresenceDaysLeaveTheWindow() {
        val stays = listOf(
            stay("ES", "2026-07-01", "2026-07-05"),
            stay("ES", "2026-07-20", "2026-07-24"),
            stay("DE", "2026-10-11", null),
        )
        val f = estimate(stays)
        assertEquals(75, f.usedToday)
        assertEquals(88, f.countOn(LocalDate(2026, 12, 27)))
        assertEquals(88, f.countOn(LocalDate(2027, 1, 1)))
        assertEquals(LocalDate(2027, 1, 3), f.limitDate)
    }

    @Test
    fun f7_timeOutsideTheAreaInBetweenDoesNotCount_crossingDaysDo() {
        // The sample with a UK stay between: the crossing days 12 Jul and 14 Oct already count; nothing changes.
        val stays = listOf(
            stay("DE", "2026-06-27", "2026-07-12"),
            stay("GB", "2026-07-12", "2026-10-14"),
            stay("FR", "2026-10-14", null),
        )
        assertEquals(LocalDate(2027, 1, 11), estimate(stays).limitDate)
    }

    @Test
    fun f8_weakDaysCountLikeAnyOtherDay() {
        val weak = sample.map { it.copy(confidence = StayConfidence.LOW) }
        assertEquals(LocalDate(2027, 1, 11), estimate(weak).limitDate)
    }

    @Test
    fun f9_retroactiveEdit_addedPastStayMovesTheDateEarlier() {
        val edited = sample + stay("IT", "2026-08-01", "2026-08-10", source = StaySource.MANUAL)
        val f = estimate(edited)
        assertEquals(88, f.usedToday)
        assertEquals(LocalDate(2026, 12, 16), f.limitDate)
    }

    @Test
    fun f10_zoneOfRecordBehindTheDevice_todayStillCounts() {
        // Device in Berlin just after midnight (15 Dec); the Canary Islands stay's zone is still on 14 Dec.
        val canary = stay("ES", "2026-12-01", null, zone = "Atlantic/Canary")
        val f = forecastSchengenLimit(
            stays = listOf(canary),
            today = LocalDate(2026, 12, 15),
            schengenApplies = true,
            now = Instant.parse("2026-12-14T23:30:00Z"),
            horizonDays = 90,
        )
        assertIs<SchengenForecast.Estimate>(f)
        assertEquals(15, f.usedToday)
        assertEquals(LocalDate(2027, 2, 28), f.limitDate)
    }

    @Test
    fun f11_minimumRecordedDaysReached_horizonParameterIsHonoured() {
        // 14 recorded days (1 to 14 Dec): enough for a forecast. 76 more days are needed, beyond the default horizon.
        val stays = listOf(stay("DE", "2026-12-01", null))
        assertEquals(NOT_WITHIN_HORIZON, unavailable(stays).reason)
        val f = forecastSchengenLimit(stays, today, schengenApplies = true, now = now, horizonDays = 90)
        assertIs<SchengenForecast.Estimate>(f)
        assertEquals(LocalDate(2027, 2, 28), f.limitDate)
    }

    // --- No forecast ---

    @Test
    fun n1_schengenDoesNotApply() {
        assertEquals(NOT_APPLICABLE, unavailable(sample, schengenApplies = false).reason)
    }

    @Test
    fun n1_notApplicableWinsOverEveryOtherReason() {
        val oneDay = listOf(stay("GB", "2026-12-14", null))
        assertEquals(NOT_APPLICABLE, unavailable(oneDay, schengenApplies = false).reason)
    }

    @Test
    fun n2_thirteenRecordedDays_tooFew() {
        val f = unavailable(listOf(stay("DE", "2026-12-02", null)))
        assertEquals(TOO_FEW_RECORDED_DAYS, f.reason)
        assertEquals(13, f.recordedDays)
    }

    @Test
    fun n2_gapDaysAreNotRecordedDays() {
        // 10 UK days, a 10-day gap, 3 German days: 13 recorded days, not 23.
        val stays = listOf(stay("GB", "2026-11-22", "2026-12-01"), stay("DE", "2026-12-12", null))
        val f = unavailable(stays)
        assertEquals(TOO_FEW_RECORDED_DAYS, f.reason)
        assertEquals(13, f.recordedDays)
    }

    @Test
    fun n2_recordedDaysOutsideTheAreaCount() {
        // 40 UK days and 5 German days, sharing the crossing day 10 Dec: 44 recorded days, only 5 of them in the area.
        val stays = listOf(stay("GB", "2026-11-01", "2026-12-10"), stay("DE", "2026-12-10", null))
        val f = unavailable(stays)
        assertEquals(NOT_WITHIN_HORIZON, f.reason)
        assertEquals(44, f.recordedDays)
    }

    @Test
    fun n3_noCurrentStay() {
        assertEquals(NO_CURRENT_STAY, unavailable(listOf(stay("DE", "2026-10-01", "2026-12-10"))).reason)
    }

    @Test
    fun n4_currentStayOutsideTheArea() {
        val stays = listOf(stay("DE", "2026-10-01", "2026-12-10"), stay("GB", "2026-12-10", null))
        assertEquals(OUTSIDE_AREA, unavailable(stays).reason)
    }

    @Test
    fun n4_andorraAndCyprusAreOutsideTheArea() {
        assertEquals(OUTSIDE_AREA, unavailable(listOf(stay("AD", "2026-10-01", null))).reason)
        assertEquals(OUTSIDE_AREA, unavailable(listOf(stay("CY", "2026-10-01", null))).reason)
    }

    @Test
    fun n5_ninetyUsedToday_limitAlreadyReached() {
        assertEquals(LIMIT_ALREADY_REACHED, unavailable(listOf(stay("DE", "2026-09-16", null))).reason)
    }

    @Test
    fun n6_oneDayBeyondTheHorizon_notWithinHorizon() {
        // 29 used, 61 more days needed: today + 61 is one day past the 60-day horizon.
        assertEquals(NOT_WITHIN_HORIZON, unavailable(listOf(stay("DE", "2026-11-16", null))).reason)
    }

    // --- Helpers ---

    private fun estimate(stays: List<CountryStay>): SchengenForecast.Estimate {
        val f = forecastSchengenLimit(stays, today, schengenApplies = true, now = now)
        assertIs<SchengenForecast.Estimate>(f)
        return f
    }

    private fun unavailable(stays: List<CountryStay>, schengenApplies: Boolean = true): SchengenForecast.Unavailable {
        val f = forecastSchengenLimit(stays, today, schengenApplies = schengenApplies, now = now)
        assertIs<SchengenForecast.Unavailable>(f)
        return f
    }

    private fun SchengenForecast.Estimate.countOn(date: LocalDate): Int =
        projection.single { it.date == date }.count

    /** Entry and exit at midnight UTC; AUTO stays without a captured zone count in the country's capital zone. */
    private fun stay(
        country: String,
        entry: String,
        exit: String?,
        source: StaySource = StaySource.AUTO,
        zone: String? = null,
    ): CountryStay = CountryStay(
        id = 0,
        countryCode = country,
        entryAt = LocalDate.parse(entry).atStartOfDayIn(TimeZone.UTC),
        exitAt = exit?.let { LocalDate.parse(it).atStartOfDayIn(TimeZone.UTC) },
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.HIGH,
        notes = null,
        source = source,
        tz = zone,
    )
}
