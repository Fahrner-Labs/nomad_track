package com.fahrnerlabs.nomadtrack.domain.model

import kotlin.time.Instant

data class LocationPing(
    val id: Long,
    val timestamp: Instant,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double?,
    val countryCode: String?,
    val source: PingSource,
    val isMock: Boolean = false,
)

enum class PingSource {
    GPS, GEOFENCE, MANUAL;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): PingSource = when (value.lowercase()) {
            "gps" -> GPS
            "geofence" -> GEOFENCE
            "manual" -> MANUAL
            else -> GPS
        }
    }
}
