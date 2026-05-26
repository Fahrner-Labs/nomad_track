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
)

enum class StayConfidence {
    HIGH, MEDIUM, LOW;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): StayConfidence = when (value.lowercase()) {
            "high" -> HIGH
            "medium" -> MEDIUM
            "low" -> LOW
            else -> LOW
        }
    }
}
