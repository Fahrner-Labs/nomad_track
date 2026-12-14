package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.model.attributionZone
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Instant

const val STATS_CHARTS_MIN_RECORDED_DAYS = 14

/**
 * Days recorded in one calendar month of the statistics period. [isElapsed]
 * is true once the month has started by today; future months are charted as
 * zero but left out of the average.
 */
data class MonthDays(
    val monthNumber: Int,
    val days: Int,
    val isElapsed: Boolean,
) {
    init {
        require(monthNumber in 1..12) { "monthNumber must be 1..12, was $monthNumber" }
    }
}

/** Charts appear once 14 recorded days exist (glossary: Recorded Day). */
fun chartsAvailable(recordedDays: Int): Boolean =
    recordedDays >= STATS_CHARTS_MIN_RECORDED_DAYS

/**
 * Recorded days per calendar month inside [window], in the period's month order
 * (a tax year starting in April yields April..March). A day covered by stays
 * in more than one country counts once, matching the glossary's Recorded Day.
 */
fun calculateDaysByMonth(
    stays: List<CountryStay>,
    window: ClosedRange<LocalDate>,
    today: LocalDate,
    now: Instant,
): List<MonthDays> {
    val days = mutableSetOf<LocalDate>()
    for (stay in stays) {
        val zone = stay.attributionZone()
        val entryDate = stay.entryAt.toLocalDateTime(zone).date
        val exitDate = (stay.exitAt ?: now).toLocalDateTime(zone).date
        val start = maxOf(entryDate, window.start)
        val end = minOf(exitDate, window.endInclusive, today)
        if (start > end) continue
        var date = start
        while (date <= end) {
            days.add(date)
            date = date.plus(1, DateTimeUnit.DAY)
        }
    }
    val months = mutableListOf<MonthDays>()
    var year = window.start.year
    var month = window.start.month.ordinal + 1
    while (true) {
        val firstOfMonth = LocalDate(year, month, 1)
        if (firstOfMonth > window.endInclusive) break
        val count = days.count { it.year == year && it.month.ordinal + 1 == month }
        months.add(MonthDays(month, count, isElapsed = firstOfMonth <= today))
        if (month == 12) {
            year += 1
            month = 1
        } else {
            month += 1
        }
    }
    return months
}

/** Mean recorded days over the elapsed months, rounded to the nearest day. */
fun averageDaysByMonth(months: List<MonthDays>): Int {
    val elapsed = months.filter { it.isElapsed }
    if (elapsed.isEmpty()) return 0
    return (elapsed.sumOf { it.days }.toFloat() / elapsed.size).roundToInt()
}

/**
 * Border Crossing events that departed inside [window]. The Baseline Crossing
 * is the onboarding seed, not a border crossing between two countries, so it
 * is excluded. The event's date is read in [timeZone].
 */
fun countBorderCrossings(
    crossings: List<BorderCrossing>,
    window: ClosedRange<LocalDate>,
    timeZone: TimeZone,
): Int = crossings.count { crossing ->
    crossing.source != CrossingSource.BASELINE &&
        crossing.departureAt.toLocalDateTime(timeZone).date in window
}

/** Longest single stay's inclusive days inside [window], clipped at today. */
fun longestStayDays(
    stays: List<CountryStay>,
    window: ClosedRange<LocalDate>,
    today: LocalDate,
    now: Instant,
): Int = stays.maxOfOrNull { stay ->
    val zone = stay.attributionZone()
    val entryDate = stay.entryAt.toLocalDateTime(zone).date
    val exitDate = (stay.exitAt ?: now).toLocalDateTime(zone).date
    val start = maxOf(entryDate, window.start)
    val end = minOf(exitDate, window.endInclusive, today)
    if (start > end) 0 else start.daysUntil(end) + 1
} ?: 0

/**
 * The one figure allowed to turn Warning on Statistics. Tax-type limits are
 * capped at Warning, so only Warning candidates exist; the country closest to
 * its threshold wins (an already reached limit is closest), and the ISO code
 * breaks ties so the selection is deterministic.
 */
fun selectWarningCountry(
    daysByCountry: Map<String, Int>,
    thresholdDays: Int = RESIDENCY_THRESHOLD_DAYS,
    thresholds: StatusThresholds = StatusThresholds.Default,
): String? {
    data class Candidate(val code: String, val level: StatusLevel, val daysLeft: Int)

    return daysByCountry.mapNotNull { (code, days) ->
        val level = taxLimitStatusLevel(days, thresholdDays, thresholds)
        if (!level.isLoud) return@mapNotNull null
        Candidate(code = code, level = level, daysLeft = thresholdDays - days)
    }.minWithOrNull(
        compareBy(
            { -it.level.ordinal },
            { it.daysLeft },
            { it.code },
        ),
    )?.code
}
