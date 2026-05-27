package com.fahrnerlabs.nomadtrack.domain.model

import kotlin.time.Instant

data class Evidence(
    val id: Long,
    val stayId: Long,
    val type: EvidenceType,
    val filePath: String,
    val createdAt: Instant,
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
