package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.attributionZone
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/** Charts and forecasts appear only after this many Recorded Days (DESIGN.md, "Little data"). App rule, not law. */
const val SCHENGEN_FORECAST_MIN_RECORDED_DAYS = 14

/**
 * How far ahead of today the forecast looks, today included. App rule, not law: a limit further away than this is
 * "not near" and gets no forecast. Continuous presence always reaches 90 within 90 days, so the horizon must stay
 * below 90 for the "not near" case to exist. Decided by the owner, 2026-12-14 (spec, owner decision 1).
 */
const val SCHENGEN_FORECAST_HORIZON_DAYS = 60

/**
 * The Schengen forecast: the first day the 90/180 count reaches 90 if the user stays in the area every day from
 * today. Specified in docs/spec/schengen-forecast.md; a projection, never part of the recorded history.
 */
sealed interface SchengenForecast {

    /**
     * The limit is reached within the horizon.
     *
     * @property limitDate the first day on or after today whose 180-day window holds 90 presence days.
     * @property usedToday the count today, today being a presence day. Equals [calculateSchengenDays] for today unless
     *   the current Stay's zone of record is still on yesterday (spec, "Time zones").
     * @property straightLineDate today + (90 - usedToday) days: where a straight line at one day per day reaches 90,
     *   ignoring the days that leave the window. Never later than [limitDate]; the copy names it only when earlier.
     * @property projection one point per day from today to [limitDate], both included: the dashed line on the chart.
     */
    data class Estimate(
        val limitDate: LocalDate,
        val usedToday: Int,
        val straightLineDate: LocalDate,
        val projection: List<SchengenForecastPoint>,
    ) : SchengenForecast

    /** No forecast; the UI says why in one sentence (spec, "When no forecast is shown"). */
    data class Unavailable(val reason: NoSchengenForecastReason, val recordedDays: Int) : SchengenForecast
}

data class SchengenForecastPoint(val date: LocalDate, val count: Int)

/** Why no forecast is shown, in the order the checks run (the first that applies wins). */
enum class NoSchengenForecastReason {
    /** Schengen 90/180 does not apply to the user (EU, EEA or Swiss citizen). */
    NOT_APPLICABLE,

    /** Fewer than [SCHENGEN_FORECAST_MIN_RECORDED_DAYS] Recorded Days. */
    TOO_FEW_RECORDED_DAYS,

    /** No current Stay: nothing is recorded as open today. */
    NO_CURRENT_STAY,

    /** The current Stay is outside the Schengen area. */
    OUTSIDE_AREA,

    /** The count today is already 90 or more: the card shows the limit itself, not an estimate. */
    LIMIT_ALREADY_REACHED,

    /** Staying every day would not reach 90 within the horizon. */
    NOT_WITHIN_HORIZON,
}

/**
 * Projects the first day the 90/180 count reaches 90 assuming presence in the area every day from [today].
 * The parameters mirror [calculateSchengenDays]. Pure function of the current Stays; never stored.
 */
fun forecastSchengenLimit(
    stays: List<CountryStay>,
    today: LocalDate,
    schengenApplies: Boolean,
    now: Instant = Clock.System.now(),
    horizonDays: Int = SCHENGEN_FORECAST_HORIZON_DAYS,
    schengenCountries: Set<String> = SCHENGEN_COUNTRIES,
): SchengenForecast {
    val recordedDays = countRecordedDays(stays, today, now)
    val current = stays.filter { it.exitAt == null }.maxByOrNull { it.entryAt }
    val reason = unavailableReason(schengenApplies, recordedDays, current, schengenCountries)
    if (reason != null) return SchengenForecast.Unavailable(reason, recordedDays)

    val recordedSchengenDays = recordedSchengenDays(stays, today, now, schengenCountries)
    val usedToday = recordedSchengenDays.size + if (today in recordedSchengenDays) 0 else 1
    if (usedToday >= SCHENGEN_THRESHOLD_DAYS) {
        return SchengenForecast.Unavailable(NoSchengenForecastReason.LIMIT_ALREADY_REACHED, recordedDays)
    }
    return walkForecast(today, usedToday, horizonDays, recordedSchengenDays)
        ?: SchengenForecast.Unavailable(NoSchengenForecastReason.NOT_WITHIN_HORIZON, recordedDays)
}

private fun unavailableReason(
    schengenApplies: Boolean,
    recordedDays: Int,
    current: CountryStay?,
    schengenCountries: Set<String>,
): NoSchengenForecastReason? = when {
    !schengenApplies -> NoSchengenForecastReason.NOT_APPLICABLE
    recordedDays < SCHENGEN_FORECAST_MIN_RECORDED_DAYS -> NoSchengenForecastReason.TOO_FEW_RECORDED_DAYS
    current == null -> NoSchengenForecastReason.NO_CURRENT_STAY
    current.countryCode !in schengenCountries -> NoSchengenForecastReason.OUTSIDE_AREA
    else -> null
}

private fun recordedSchengenDays(
    stays: List<CountryStay>,
    today: LocalDate,
    now: Instant,
    schengenCountries: Set<String>,
): Set<LocalDate> {
    val windowStart = today.minus(SCHENGEN_WINDOW_DAYS - 1, DateTimeUnit.DAY)
    return buildSet {
        for (stay in stays) {
            if (stay.countryCode in schengenCountries) {
                val zone = stay.attributionZone()
                val entryDate = stay.entryAt.toLocalDateTime(zone).date
                val exitDate = (stay.exitAt ?: now).toLocalDateTime(zone).date
                val start = maxOf(entryDate, windowStart)
                val end = minOf(exitDate, today)
                if (start <= end) {
                    var date = start
                    while (date <= end) {
                        add(date)
                        date = date.plus(1, DateTimeUnit.DAY)
                    }
                }
            }
        }
    }
}

private fun walkForecast(
    today: LocalDate,
    usedToday: Int,
    horizonDays: Int,
    recordedSchengenDays: Set<LocalDate>,
): SchengenForecast.Estimate? {
    val straightLineDate = today.plus(SCHENGEN_THRESHOLD_DAYS - usedToday, DateTimeUnit.DAY)
    val projection = mutableListOf(SchengenForecastPoint(today, usedToday))
    var count = usedToday
    var date = today
    val horizonEnd = today.plus(horizonDays, DateTimeUnit.DAY)
    while (date < horizonEnd) {
        date = date.plus(1, DateTimeUnit.DAY)
        count += 1
        val leaving = date.minus(SCHENGEN_WINDOW_DAYS, DateTimeUnit.DAY)
        if (leaving >= today || leaving in recordedSchengenDays) count -= 1
        projection += SchengenForecastPoint(date, count)
        if (count >= SCHENGEN_THRESHOLD_DAYS) {
            return SchengenForecast.Estimate(date, usedToday, straightLineDate, projection)
        }
    }
    return null
}
