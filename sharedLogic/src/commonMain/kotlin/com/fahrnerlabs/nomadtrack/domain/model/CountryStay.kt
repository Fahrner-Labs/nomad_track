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
    /** IANA zone id captured when the entry crossing was recorded, or null for
     *  legacy rows. Day attribution goes through [attributionZone], which only
     *  trusts this for AUTO stays (manual entries may be typed from anywhere). */
    val tz: String? = null,
    /** Entry date before the last user edit (only that value is kept, not the
     *  original date), held in memory by the repository; null when the stay has
     *  not been edited in this process. */
    val previousEntryAt: Instant? = null,
    /** Exit date before the last user edit (only that value is kept), same
     *  lifetime as [previousEntryAt]. */
    val previousExitAt: Instant? = null,
)

/** Previous values of a stay captured before [CountryStayRepository.updateStay]. */
data class StayEditDates(
    val entryAt: Instant? = null,
    val exitAt: Instant? = null,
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
