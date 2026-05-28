package com.fahrnerlabs.nomadtrack.domain.model

import kotlin.time.Instant

/**
 * Carries everything the share-suggester needs to know about an incoming file
 * from the platform share sheet. EXIF fields are filled in by the Android side
 * via ExifReader + ReverseGeocoder before construction; the suggester itself
 * is pure and reasons only about what's in this record + the stay list.
 */
data class IncomingShareItem(
    val mimeType: String,
    val exifTimestamp: Instant? = null,
    val exifLatitude: Double? = null,
    val exifLongitude: Double? = null,
    val exifCountryCode: String? = null,
)

/**
 * A single suggested stay to attach incoming evidence to. [reason] is a short
 * user-facing string the screen renders under the option so the user knows
 * *why* this stay was suggested. The list is ranked best-first by
 * `suggestStaysForShare`.
 */
data class ShareSuggestion(
    val stayId: Long,
    val countryCode: String,
    val confidence: SuggestionConfidence,
    val reason: String,
)

enum class SuggestionConfidence { HIGH, MEDIUM, LOW }
