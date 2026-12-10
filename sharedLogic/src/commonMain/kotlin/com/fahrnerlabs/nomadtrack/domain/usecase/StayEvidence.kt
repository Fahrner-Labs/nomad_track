package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.attributionZone
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.time.Instant

/**
 * True when this evidence belongs to [stay]'s window: it is not
 * crossing-anchored, its country matches the stay, and its date range
 * overlaps the stay. Null-dated evidence is uniform across the stay.
 *
 * Day scoring, weak-day detection and Stay Confidence all share this filter,
 * so a stay's band is computed from the same evidence everywhere.
 */
fun Evidence.appliesToStay(stay: CountryStay, now: Instant): Boolean {
    val country = countryCode ?: return false
    if (crossingId != null || country != stay.countryCode) return false
    if (startDate == null) return true
    // §1.8 + §1.10: dated evidence covers its WHOLE calendar day in the stay's
    // attribution zone. Comparing the day's START against an intra-day entry
    // instant used to drop receipts dated on the entry day.
    val zone = stay.attributionZone()
    val stayEnd = stay.exitAt ?: now
    val startInstant = startDate.atStartOfDayIn(zone)
    val endInstant = (endDate ?: startDate).plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone)
    return startInstant <= stayEnd && endInstant > stay.entryAt
}
