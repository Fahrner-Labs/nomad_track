package com.fahrnerlabs.nomadtrack.domain.model

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * A single border-crossing event. Each crossing carries a `departureAt` and
 * `arrivalAt` *instant* — both in UTC — so chronological ordering survives
 * timezone weirdness (a SYD→SFO flight that crosses the date line eastbound
 * can have `arrivalAt`'s local date *earlier* than `departureAt`'s local
 * date in their respective countries, but the UTC instants stay ordered).
 *
 * `fromCountryCode` is NULL for the [CrossingSource.BASELINE] crossing the
 * onboarding flow creates (no preceding country to declare). Every other
 * crossing has both endpoints populated; the from-country is either set by
 * the user or inferred from the most recent prior crossing's `toCountryCode`
 * by the detector / manual-add flow.
 *
 * For same-day crossings (a road border, a short flight), `departureAt` and
 * `arrivalAt` will typically be equal (or near-equal). For long-haul or
 * date-line crossings they differ by hours or days. Days strictly between
 * `departureAt` and `arrivalAt` (in the user's current device timezone) are
 * *transit* days — they belong to neither the from- nor the to-country and
 * don't count toward residency math.
 */
data class BorderCrossing(
    val id: Long,
    val departureAt: Instant,
    val arrivalAt: Instant,
    val fromCountryCode: String?,
    /** ISO 3166-1 alpha-2 destination country, or NULL for "exit-only" marker
     *  crossings recorded when the user closes a stay manually without yet
     *  knowing where they're going next. The derivation engine treats these
     *  as terminating the previous stay without opening a new one. */
    val toCountryCode: String?,
    val notes: String?,
    val source: CrossingSource,
    val createdAt: Instant,
    /** IANA zone id of the device when this crossing was recorded (null for
     *  rows that predate capture-time zones). Feeds day attribution for
     *  auto-detected stays — see CountryTimeZones. */
    val tz: String? = null,
    /** Entry instant before the last user edit of the stay this crossing
     *  opens (only that value is kept, not the original date). */
    val previousEntryAt: Instant? = null,
    /** Exit instant before the last user edit of the stay this crossing
     *  opens (only that value is kept, not the original date). */
    val previousExitAt: Instant? = null,
)

enum class CrossingSource {
    /** Created by the stay/crossing detector from a country transition in the ping stream. */
    AUTO,

    /** Created directly by the user. */
    MANUAL,

    /** Started as AUTO or BASELINE but has since been edited by the user. */
    EDITED,

    /** The seed crossing created by onboarding when the user confirms which
     *  country they're starting in. `fromCountryCode` is NULL for this. */
    BASELINE;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): CrossingSource = when (value.lowercase()) {
            "auto" -> AUTO
            "manual" -> MANUAL
            "edited" -> EDITED
            "baseline" -> BASELINE
            else -> AUTO
        }
    }
}

/**
 * "2026-07-10" or "2026-07-10 → 2026-07-12" for a crossing's date(s) — one
 * definition for the UI and the PDF export, which must agree (review §4.16).
 * [transitSuffix] appends " (transit)" on multi-day spans for UI contexts.
 */
fun BorderCrossing.dateLabel(zone: TimeZone, transitSuffix: Boolean = false): String {
    val dep = departureAt.toLocalDateTime(zone).date
    val arr = arrivalAt.toLocalDateTime(zone).date
    return when {
        dep == arr -> dep.toString()
        transitSuffix -> "$dep → $arr (transit)"
        else -> "$dep → $arr"
    }
}
