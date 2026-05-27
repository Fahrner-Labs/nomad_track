package com.fahrnerlabs.nomadtrack.domain.model

import kotlin.time.Instant

data class Visa(
    val id: Long,
    val countryCode: String,
    val type: VisaType,
    val scope: VisaScope,
    val documentNumber: String?,
    val issuedAt: Instant?,
    val validFrom: Instant,
    val validUntil: Instant,
    val maxStayDays: Int?,
    val multiEntry: Boolean,
    val notes: String?,
    val createdAt: Instant,
)

enum class VisaType {
    TOURIST,
    BUSINESS,
    STUDENT,
    WORK,
    RESIDENCE,
    TRANSIT,
    /** "I confirmed I don't need a visa here" — silences future prompts for this country. */
    NO_VISA_REQUIRED,
    OTHER;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): VisaType = when (value.lowercase()) {
            "tourist" -> TOURIST
            "business" -> BUSINESS
            "student" -> STUDENT
            "work" -> WORK
            "residence" -> RESIDENCE
            "transit" -> TRANSIT
            "no_visa_required" -> NO_VISA_REQUIRED
            else -> OTHER
        }
    }
}

enum class VisaScope {
    /** Valid only in [Visa.countryCode]. */
    SINGLE,
    /** Reserved: valid across the Schengen area. Not yet enforced by lookup queries. */
    SCHENGEN;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): VisaScope = when (value.lowercase()) {
            "schengen" -> SCHENGEN
            else -> SINGLE
        }
    }
}
