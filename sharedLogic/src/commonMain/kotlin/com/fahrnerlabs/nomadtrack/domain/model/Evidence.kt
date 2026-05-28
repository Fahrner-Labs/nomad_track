package com.fahrnerlabs.nomadtrack.domain.model

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * A single piece of supporting documentation attached to either a [CountryStay]
 * (via the date+country anchor) or to a [BorderCrossing] event itself (via
 * [crossingId]). Exactly one of `(countryCode, startDate)` or `crossingId`
 * should be set in practice — non-crossing evidence belongs to a stay's window;
 * crossing evidence documents the transition itself.
 */
data class Evidence(
    val id: Long,
    val type: EvidenceType,
    val filePath: String,
    val createdAt: Instant,
    /** EXIF latitude when the photo carried geotag metadata. */
    val latitude: Double? = null,
    val longitude: Double? = null,
    /** ISO 3166-1 alpha-2 country resolved from [latitude]/[longitude] via the offline geocoder
     *  at insert time. Used by the day-confidence scorer to boost photos that match the stay. */
    val geotagCountryCode: String? = null,
    /** The first day this evidence pertains to. NULL means "uniform across the
     *  stay" (legacy behaviour for receipts the user hasn't dated). For
     *  single-date evidence (a receipt, stamp), only [startDate] is set and
     *  [endDate] stays NULL. For ranges (hotel, mobile-bill period), both
     *  fields are set with start <= end. */
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    /** The country this evidence pertains to. Plan 7's anchor for non-
     *  crossing evidence: with [countryCode] + [startDate]/[endDate] set,
     *  the scorer attributes the evidence to any derived stay whose date
     *  range and country overlap — independent of which stay row currently
     *  exists. */
    val countryCode: String? = null,
    /** For evidence that documents a [BorderCrossing] event itself (a passport-
     *  stamp photo, a boarding-pass PDF), this points at the owning crossing
     *  row. Mutually exclusive with the date+country anchor. */
    val crossingId: Long? = null,
)

/**
 * Evidence categorised by *what it proves*. See plan 06 for the rationale.
 *
 * Plan 7 commit 7 dropped the old `BORDER_CROSSING` category: a border-crossing
 * event is now the parent of its own evidence (via [Evidence.crossingId]), and
 * the evidence file itself is typed by *what kind of file it is* (a photo of a
 * stamp → VISUAL, the boarding-pass PDF → OTHER, etc.).
 */
enum class EvidenceType {
    LODGING,
    DAILY_ACTIVITY,
    COMMUNICATION,
    IDENTITY,
    VISUAL,
    OTHER;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): EvidenceType = when (value.lowercase()) {
            // Pre-Plan-7-commit-7 categories (and pre-Plan-6 specific types) are
            // remapped onto the surviving enum at read time so old rows still
            // deserialise. "border_crossing" now lands on OTHER because the
            // category itself is gone — those rows are presumed to have a
            // matching [Evidence.crossingId] from a future re-attach.
            "border_crossing" -> OTHER
            // Pre-Plan-6 strings
            "passport_stamp",
            "boarding_pass",
            "flight_booking" -> OTHER
            "hotel_booking" -> LODGING
            "transport_ticket",
            "receipt" -> DAILY_ACTIVITY
            "photo" -> VISUAL

            // Current strings
            "lodging" -> LODGING
            "daily_activity" -> DAILY_ACTIVITY
            "communication" -> COMMUNICATION
            "identity" -> IDENTITY
            "visual" -> VISUAL

            else -> OTHER
        }
    }
}
