package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.attributionZone
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime

/** Charts and forecasts on Country Detail appear only after this many Recorded Days (DESIGN.md, "Little data"). */
const val COUNTRY_DETAIL_CHARTS_MIN_RECORDED_DAYS = 14

fun countryDetailChartsAvailable(recordedDays: Int): Boolean =
    recordedDays >= COUNTRY_DETAIL_CHARTS_MIN_RECORDED_DAYS

/** The 183-day tax-type limit: capped at Warning (DESIGN.md, Limit thresholds). */
fun countryDetailLimitStatus(
    daysUsed: Int,
    thresholds: StatusThresholds = StatusThresholds.Default,
): StatusLevel = taxLimitStatusLevel(daysUsed, RESIDENCY_THRESHOLD_DAYS, thresholds)

enum class StayDateField { ENTRY, EXIT }

/** The new value next to the previous value of an edited stay's date (DESIGN.md rule 10). */
data class StayDateChange(
    val field: StayDateField,
    val current: LocalDate,
    val previous: LocalDate,
)

/** Compares calendar dates in the stay's timezone of record (ADR 0012). */
fun stayDateChanges(stay: CountryStay): List<StayDateChange> {
    val zone = stay.attributionZone()
    val changes = mutableListOf<StayDateChange>()
    stay.previousEntryAt?.let { previous ->
        val previousDate = previous.toLocalDateTime(zone).date
        val currentDate = stay.entryAt.toLocalDateTime(zone).date
        if (previousDate != currentDate) {
            changes += StayDateChange(StayDateField.ENTRY, currentDate, previousDate)
        }
    }
    val currentExit = stay.exitAt
    val previousExit = stay.previousExitAt
    if (currentExit != null && previousExit != null) {
        val previousDate = previousExit.toLocalDateTime(zone).date
        val currentDate = currentExit.toLocalDateTime(zone).date
        if (previousDate != currentDate) {
            changes += StayDateChange(StayDateField.EXIT, currentDate, previousDate)
        }
    }
    return changes
}
