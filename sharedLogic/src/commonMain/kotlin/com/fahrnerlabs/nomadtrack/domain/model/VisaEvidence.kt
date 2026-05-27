package com.fahrnerlabs.nomadtrack.domain.model

import kotlin.time.Instant

data class VisaEvidence(
    val id: Long,
    val visaId: Long,
    val type: VisaEvidenceType,
    val filePath: String,
    val createdAt: Instant,
)

enum class VisaEvidenceType {
    VISA_PAGE,
    E_VISA,
    APPROVAL_LETTER,
    PERMIT,
    ENTRY_STAMP,
    EXIT_STAMP,
    PHOTO,
    OTHER;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): VisaEvidenceType = when (value.lowercase()) {
            "visa_page" -> VISA_PAGE
            "e_visa" -> E_VISA
            "approval_letter" -> APPROVAL_LETTER
            "permit" -> PERMIT
            "entry_stamp" -> ENTRY_STAMP
            "exit_stamp" -> EXIT_STAMP
            "photo" -> PHOTO
            else -> OTHER
        }
    }
}
