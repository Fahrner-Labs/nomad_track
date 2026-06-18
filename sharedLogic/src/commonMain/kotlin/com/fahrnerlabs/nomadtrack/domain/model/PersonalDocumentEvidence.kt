package com.fahrnerlabs.nomadtrack.domain.model

import kotlin.time.Instant

/** A scan/photo/PDF attached to a [PersonalDocument]. Mirrors [VisaEvidence]. */
data class PersonalDocumentEvidence(
    val id: Long,
    val documentId: Long,
    val type: PersonalDocumentEvidenceType,
    val filePath: String,
    val createdAt: Instant,
)

enum class PersonalDocumentEvidenceType {
    /** Page with the holder's photo / machine-readable zone. */
    PHOTO_PAGE,
    /** Full passport/card scan (front side). */
    FRONT,
    /** Back side of an ID card / driver's licence / permit. */
    BACK,
    /** PDF of an e-document or official letter. */
    E_DOCUMENT,
    OTHER;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): PersonalDocumentEvidenceType = when (value.lowercase()) {
            "photo_page" -> PHOTO_PAGE
            "front" -> FRONT
            "back" -> BACK
            "e_document" -> E_DOCUMENT
            else -> OTHER
        }
    }
}
