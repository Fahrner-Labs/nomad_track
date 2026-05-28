package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.IncomingShareItem
import com.fahrnerlabs.nomadtrack.domain.model.ShareSuggestion
import com.fahrnerlabs.nomadtrack.domain.model.SuggestionConfidence
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Ranks stays as candidate parents for an incoming shared file. The top result
 * is the "magic" suggestion the screen displays prominently; the rest are
 * alternatives the user can pick from if the top is wrong.
 *
 * Ranking rules, in priority order:
 *  - **HIGH** — EXIF timestamp inside the stay window AND EXIF country matches
 *    the stay's country (true "this shot is from this trip")
 *  - **HIGH** — no EXIF country/time AND the stay is currently open (most
 *    common share path: user is forwarding today's boarding pass / receipt)
 *  - **HIGH** — EXIF country matches the *open* stay (snapped a photo just
 *    now and EXIF wrote location but date stripping is common in some apps)
 *  - **MEDIUM** — EXIF timestamp inside the window but no country match
 *  - **MEDIUM** — EXIF country matches a closed stay (you visited there)
 *  - **MEDIUM** — open stay, some EXIF present but nothing matches (probably
 *    not from this trip but the user might still want to attach it here)
 *  - **LOW** — neither matches, just a recent stay in case the user is
 *    retroactively backfilling
 *
 * Lower-confidence rows are still emitted so the user can override; the
 * suggestor is wrong sometimes and we don't want a dead-end picker.
 */
fun suggestStaysForShare(
    item: IncomingShareItem,
    stays: List<CountryStay>,
    now: Instant,
    tz: TimeZone,
    maxResults: Int = 5,
): List<ShareSuggestion> {
    if (stays.isEmpty()) return emptyList()
    val byRecency = stays.sortedByDescending { it.entryAt }
    val hasAnyMetadata = item.exifTimestamp != null || item.exifCountryCode != null

    val ranked = byRecency.map { stay ->
        val effectiveExit = stay.exitAt ?: now
        val isOpen = stay.exitAt == null
        val exifTs = item.exifTimestamp
        val timeMatch = exifTs != null && exifTs in stay.entryAt..effectiveExit
        val countryMatch = item.exifCountryCode != null && item.exifCountryCode == stay.countryCode

        val (confidence, reason) = when {
            timeMatch && countryMatch ->
                SuggestionConfidence.HIGH to
                    "Taken ${formatDate(exifTs!!, tz)} in ${stay.countryCode}"
            countryMatch && isOpen ->
                SuggestionConfidence.HIGH to "You're here now · ${stay.countryCode}"
            isOpen && !hasAnyMetadata ->
                SuggestionConfidence.HIGH to "You're here now"
            timeMatch ->
                SuggestionConfidence.MEDIUM to "Taken on a day in this stay"
            countryMatch ->
                SuggestionConfidence.MEDIUM to "Visited ${stay.countryCode}"
            isOpen ->
                SuggestionConfidence.MEDIUM to "Currently open stay"
            else ->
                SuggestionConfidence.LOW to "Recent stay"
        }

        ShareSuggestion(
            stayId = stay.id,
            countryCode = stay.countryCode,
            confidence = confidence,
            reason = reason,
        )
    }

    val confidenceRank: (SuggestionConfidence) -> Int = {
        when (it) {
            SuggestionConfidence.HIGH -> 0
            SuggestionConfidence.MEDIUM -> 1
            SuggestionConfidence.LOW -> 2
        }
    }
    return ranked
        .sortedWith(compareBy { confidenceRank(it.confidence) })
        .take(maxResults)
}

private fun formatDate(instant: Instant, tz: TimeZone): String =
    instant.toLocalDateTime(tz).date.toString()
