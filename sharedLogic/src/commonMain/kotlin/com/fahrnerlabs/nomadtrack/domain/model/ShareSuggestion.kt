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
 * A single suggested stay to attach incoming evidence to. [reason] tells the
 * screen *why* this stay was suggested; the screen localises it into a short
 * sentence under the option. The list is ranked best-first by
 * `suggestStaysForShare`.
 */
data class ShareSuggestion(
    val stayId: Long,
    val countryCode: String,
    val confidence: SuggestionConfidence,
    val reason: ShareSuggestionReason,
)

/**
 * Why a stay was suggested — structured so the UI can localise the sentence
 * at composition. Mirrors the ranking arms in `suggestStaysForShare`.
 */
sealed interface ShareSuggestionReason {
    /** EXIF timestamp inside the stay window AND EXIF country matches. */
    data class TakenInCountry(val takenAt: Instant, val countryCode: String) : ShareSuggestionReason

    /** EXIF country matches the currently open stay. */
    data class HereNowIn(val countryCode: String) : ShareSuggestionReason

    /** No EXIF metadata at all and the stay is currently open. */
    data object HereNow : ShareSuggestionReason

    /** EXIF timestamp falls inside the stay window, but no country match. */
    data object TakenDuringStay : ShareSuggestionReason

    /** EXIF country matches this (closed) stay. */
    data class Visited(val countryCode: String) : ShareSuggestionReason

    /** Open stay; some EXIF present but nothing matches. */
    data object CurrentlyOpenStay : ShareSuggestionReason

    /** Fallback: just a recent stay. */
    data object RecentStay : ShareSuggestionReason
}

enum class SuggestionConfidence { HIGH, MEDIUM, LOW }
