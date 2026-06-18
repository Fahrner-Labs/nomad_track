package com.fahrnerlabs.nomadtrack.domain.model

import kotlin.time.Instant

/**
 * A personal identification or travel document — passport, national ID, driver's
 * licence, residence permit. Distinct from [Visa] (a country's permission to enter)
 * and from per-stay [Evidence] (a stamp or boarding pass).
 *
 * [validUntil] is nullable because not every document expires (e.g. some permanent
 * residence permits). For expiry-aware screens, use the helpers in `PersonalDocumentExpiry.kt`
 * which fall back gracefully on null.
 */
data class PersonalDocument(
    val id: Long,
    val type: PersonalDocumentType,
    val countryCode: String,
    val documentNumber: String?,
    val fullName: String?,
    val nationality: String?,
    val issuedAt: Instant?,
    val validUntil: Instant?,
    val notes: String?,
    val createdAt: Instant,
)

enum class PersonalDocumentType {
    PASSPORT,
    ID_CARD,
    DRIVERS_LICENSE,
    RESIDENCE_PERMIT,
    OTHER;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): PersonalDocumentType = when (value.lowercase()) {
            "passport" -> PASSPORT
            "id_card" -> ID_CARD
            "drivers_license" -> DRIVERS_LICENSE
            "residence_permit" -> RESIDENCE_PERMIT
            else -> OTHER
        }
    }
}
