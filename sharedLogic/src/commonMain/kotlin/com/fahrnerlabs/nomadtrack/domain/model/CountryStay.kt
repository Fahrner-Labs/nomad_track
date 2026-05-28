package com.fahrnerlabs.nomadtrack.domain.model

import kotlin.time.Instant

data class CountryStay(
    val id: Long,
    val countryCode: String,
    val entryAt: Instant,
    val exitAt: Instant?,
    val entryLat: Double?,
    val entryLng: Double?,
    val exitLat: Double?,
    val exitLng: Double?,
    val confidence: StayConfidence,
    val notes: String?,
    val source: StaySource = StaySource.AUTO,
)

enum class StayConfidence {
    VERIFIED, HIGH, MEDIUM, LOW;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): StayConfidence = when (value.lowercase()) {
            "verified" -> VERIFIED
            "high" -> HIGH
            "medium" -> MEDIUM
            "low" -> LOW
            else -> LOW
        }
    }
}

enum class StaySource {
    AUTO, MANUAL, EDITED;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): StaySource = when (value.lowercase()) {
            "auto" -> AUTO
            "manual" -> MANUAL
            "edited" -> EDITED
            else -> AUTO
        }
    }
}
