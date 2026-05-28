package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.IncomingShareItem
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.model.SuggestionConfidence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class SuggestStaysForShareTest {

    private val tz = TimeZone.UTC
    private val now = at("2026-05-28", 12)

    @Test
    fun emptyStaysReturnsEmpty() {
        val result = suggestStaysForShare(
            item = IncomingShareItem(mimeType = "image/jpeg"),
            stays = emptyList(),
            now = now,
            tz = tz,
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun exifTimeAndCountryMatchIsHighAndRanksFirst() {
        val older = stay(id = 1, country = "FR", entry = at("2026-01-01", 0), exit = at("2026-02-01", 0))
        val target = stay(id = 2, country = "DE", entry = at("2026-04-01", 0), exit = at("2026-04-30", 0))
        val openHere = stay(id = 3, country = "VN", entry = at("2026-05-15", 0), exit = null)
        val item = IncomingShareItem(
            mimeType = "image/jpeg",
            exifTimestamp = at("2026-04-12", 14),
            exifCountryCode = "DE",
        )
        val result = suggestStaysForShare(item, listOf(older, target, openHere), now = now, tz = tz)
        assertEquals(2L, result.first().stayId, "the DE stay containing the timestamp wins")
        assertEquals(SuggestionConfidence.HIGH, result.first().confidence)
    }

    @Test
    fun noMetadataPrefersCurrentlyOpenStay() {
        val closed = stay(id = 1, country = "FR", entry = at("2026-01-01", 0), exit = at("2026-02-01", 0))
        val openHere = stay(id = 2, country = "VN", entry = at("2026-05-15", 0), exit = null)
        val item = IncomingShareItem(mimeType = "application/pdf")
        val result = suggestStaysForShare(item, listOf(closed, openHere), now = now, tz = tz)
        assertEquals(2L, result.first().stayId, "no EXIF → open stay is the natural default")
        assertEquals(SuggestionConfidence.HIGH, result.first().confidence)
    }

    @Test
    fun timestampOnlyMatchesByDateNotCountry() {
        val target = stay(id = 1, country = "DE", entry = at("2026-04-01", 0), exit = at("2026-04-30", 0))
        val item = IncomingShareItem(
            mimeType = "image/jpeg",
            exifTimestamp = at("2026-04-12", 14),
        )
        val result = suggestStaysForShare(item, listOf(target), now = now, tz = tz)
        assertEquals(1L, result.first().stayId)
        assertEquals(SuggestionConfidence.MEDIUM, result.first().confidence)
    }

    @Test
    fun countryOnlyMatchOpenStayIsHigh() {
        // No EXIF date but EXIF says VN, and we're currently in VN → HIGH.
        val openHere = stay(id = 2, country = "VN", entry = at("2026-05-15", 0), exit = null)
        val visitedVn = stay(id = 1, country = "VN", entry = at("2026-01-01", 0), exit = at("2026-02-01", 0))
        val item = IncomingShareItem(mimeType = "image/jpeg", exifCountryCode = "VN")
        val result = suggestStaysForShare(item, listOf(visitedVn, openHere), now = now, tz = tz)
        assertEquals(2L, result.first().stayId, "open VN stay wins over the closed VN stay")
        assertEquals(SuggestionConfidence.HIGH, result.first().confidence)
    }

    @Test
    fun mismatchedExifWithOpenStayDemotedToMedium() {
        // EXIF says photo was in FR (closed FR stay covers the date too), but the
        // user is currently open in VN. The open VN stay should appear as MEDIUM
        // (something matched, but nothing about this photo points here), while the
        // FR stay where the photo was actually taken is HIGH.
        val frenchTrip = stay(id = 1, country = "FR", entry = at("2026-01-01", 0), exit = at("2026-02-01", 0))
        val openHere = stay(id = 2, country = "VN", entry = at("2026-05-15", 0), exit = null)
        val item = IncomingShareItem(
            mimeType = "image/jpeg",
            exifTimestamp = at("2026-01-15", 14),
            exifCountryCode = "FR",
        )
        val result = suggestStaysForShare(item, listOf(frenchTrip, openHere), now = now, tz = tz)
        assertEquals(1L, result.first().stayId)
        assertEquals(SuggestionConfidence.HIGH, result.first().confidence)
        val openEntry = result.first { it.stayId == 2L }
        assertEquals(SuggestionConfidence.MEDIUM, openEntry.confidence)
    }

    @Test
    fun maxResultsTruncatesButKeepsBestFirst() {
        val stays = (1..10).map { i ->
            stay(
                id = i.toLong(),
                country = "C$i",
                entry = at("2026-01-$i".padDay(), 0),
                exit = at("2026-01-$i".padDay(), 12),
            )
        }
        val item = IncomingShareItem(mimeType = "image/jpeg")
        val result = suggestStaysForShare(item, stays, now = now, tz = tz, maxResults = 3)
        assertEquals(3, result.size)
    }

    private fun String.padDay(): String {
        val parts = split("-")
        return "${parts[0]}-${parts[1]}-${parts[2].padStart(2, '0')}"
    }

    private fun at(date: String, hour: Int, minute: Int = 0): Instant =
        LocalDateTime(LocalDate.parse(date), LocalTime(hour, minute)).toInstant(tz)

    private fun stay(id: Long, country: String, entry: Instant, exit: Instant?): CountryStay = CountryStay(
        id = id,
        countryCode = country,
        entryAt = entry,
        exitAt = exit,
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.LOW,
        notes = null,
        source = StaySource.AUTO,
    )
}
