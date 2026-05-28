package com.fahrnerlabs.nomadtrack.domain.model

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

data class Evidence(
    val id: Long,
    /** Soft-reference to a derived stay's id (= entry crossing id). Nullable
     *  because the Plan 7 anchor is moving to (`countryCode`, `startDate`,
     *  `endDate`) + `crossingId`; new evidence may be anchored that way
     *  without setting `stayId` at all. */
    val stayId: Long?,
    val type: EvidenceType,
    val filePath: String,
    val createdAt: Instant,
    /** EXIF latitude when the photo carried geotag metadata. */
    val latitude: Double? = null,
    val longitude: Double? = null,
    /** ISO 3166-1 alpha-2 country resolved from [latitude]/[longitude] via the offline geocoder
     *  at insert time. Used by the day-confidence scorer to boost photos that match the stay. */
    val geotagCountryCode: String? = null,
    /** The first day this evidence pertains to. NULL for legacy rows; the scorer falls back to
     *  "uniform across the stay" when null. For single-date evidence (a receipt, stamp), only
     *  [startDate] is set and [endDate] stays NULL. For ranges (hotel, mobile-bill period),
     *  both fields are set with start <= end. */
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    /** The country this evidence pertains to. Plan 7's new anchor: with [countryCode] +
     *  [startDate]/[endDate] set, the scorer can attribute the evidence to any derived stay
     *  whose date range and country overlap — independent of which stay row currently exists.
     *  Today's evidence still uses [stayId] as the primary anchor; this field is populated
     *  alongside as a forward-looking secondary anchor. */
    val countryCode: String? = null,
    /** Plan 7's other new anchor: for evidence that documents a [BorderCrossing] event
     *  itself (a passport-stamp photo, a boarding-pass PDF), the [crossingId] points at the
     *  owning crossing row. Mutually exclusive with the date+country anchor in practice. */
    val crossingId: Long? = null,
)

/**
 * Evidence categorised by *what it proves*. The previous flat enum (photo /
 * passport stamp / hotel booking / …) lived in the DB as the same `type`
 * column; pre-Plan-6-Phase-2 strings still parse via [fromDbValue], mapping
 * onto the closest new category. No DB migration was needed — the scorer
 * now keys off these seven values and treats date metadata (when present)
 * as the source of *when* a piece of evidence applies, while the category
 * determines *how strongly* it counts on those days.
 */
enum class EvidenceType {
    /** Stamps, boarding passes, flight bookings — anything that documents
     *  a border crossing. With a date set, applies to that day; without,
     *  applies most strongly on entry / exit days of the stay. */
    BORDER_CROSSING,

    /** Hotel reservations, Airbnb stays, rental contracts — proves "I had
     *  a roof in country X" over a date range. Defaults to uniform across
     *  the stay when undated. */
    LODGING,

    /** Restaurant receipts, taxi rides, ATM withdrawals, shop purchases,
     *  bus/train tickets — point-in-time activity. Compounds when many
     *  receipts span many days of a stay. */
    DAILY_ACTIVITY,

    /** SIM card purchase, mobile bill, internet contract — proves continuous
     *  presence over a billing period. Range-typed evidence in the UI. */
    COMMUNICATION,

    /** Visa, residence permit, work permit, travel insurance, medical
     *  records, timesheets — not direct presence but legitimacy / right-to-
     *  be / employment tie. Range-typed in the UI. */
    IDENTITY,

    /** Geotagged photos / videos. The scorer's geotag-vs-stay-country check
     *  applies here for the strongest contribution. */
    VISUAL,

    /** Catch-all weak evidence for anything that doesn't fit elsewhere. */
    OTHER;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): EvidenceType = when (value.lowercase()) {
            // Pre-Plan-6-Phase-2 strings — kept here so existing rows continue
            // to deserialise. New rows write the new strings; old rows get
            // remapped to the closest category at read time.
            "passport_stamp",
            "boarding_pass",
            "flight_booking" -> BORDER_CROSSING
            "hotel_booking" -> LODGING
            "transport_ticket",
            "receipt" -> DAILY_ACTIVITY
            "photo" -> VISUAL

            // Current category strings
            "border_crossing" -> BORDER_CROSSING
            "lodging" -> LODGING
            "daily_activity" -> DAILY_ACTIVITY
            "communication" -> COMMUNICATION
            "identity" -> IDENTITY
            "visual" -> VISUAL

            else -> OTHER
        }
    }
}
