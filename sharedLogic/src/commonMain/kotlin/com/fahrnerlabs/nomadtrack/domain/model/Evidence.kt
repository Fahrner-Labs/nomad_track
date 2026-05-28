package com.fahrnerlabs.nomadtrack.domain.model

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

data class Evidence(
    val id: Long,
    val stayId: Long,
    val type: EvidenceType,
    val filePath: String,
    val createdAt: Instant,
    /** EXIF latitude when [type] == [EvidenceType.PHOTO] and the photo carried geotag metadata. */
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
)

enum class EvidenceType {
    PASSPORT_STAMP,
    BOARDING_PASS,
    FLIGHT_BOOKING,
    HOTEL_BOOKING,
    TRANSPORT_TICKET,
    RECEIPT,
    PHOTO,
    OTHER;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): EvidenceType = when (value.lowercase()) {
            "passport_stamp" -> PASSPORT_STAMP
            "boarding_pass" -> BOARDING_PASS
            "flight_booking" -> FLIGHT_BOOKING
            "hotel_booking" -> HOTEL_BOOKING
            "transport_ticket" -> TRANSPORT_TICKET
            "receipt" -> RECEIPT
            "photo" -> PHOTO
            else -> OTHER
        }
    }
}
