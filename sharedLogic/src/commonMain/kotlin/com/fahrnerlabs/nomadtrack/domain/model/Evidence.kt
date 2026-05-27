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
    RECEIPT,
    PHOTO;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): EvidenceType = when (value.lowercase()) {
            "passport_stamp" -> PASSPORT_STAMP
            "boarding_pass" -> BOARDING_PASS
            "receipt" -> RECEIPT
            else -> PHOTO
        }
    }
}
