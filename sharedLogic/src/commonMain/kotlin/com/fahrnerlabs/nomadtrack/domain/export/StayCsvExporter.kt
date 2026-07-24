package com.fahrnerlabs.nomadtrack.domain.export

import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.attributionZone
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Writes country stays as RFC-4180-compatible CSV to any [Appendable]. Pure so it can be
 * unit-tested in commonTest and reused on any platform — the caller hands in a writer
 * (Android SAF stream, file, in-memory StringBuilder).
 *
 * Date/time columns use each stay's ATTRIBUTION zone (§1.10 — capture zone for
 * auto-detected stays, the country's representative zone otherwise), recorded per row
 * in the attribution_tz column, so the export is reproducible and self-describing.
 * Duration is the inclusive calendar-day count between entry and exit (or now, for
 * open stays).
 */
object StayCsvExporter {

    const val HEADER: String =
        "id,country_code,country_name,entry_date,entry_time,exit_date,exit_time," +
            "duration_days,confidence,source,attribution_tz,entry_lat,entry_lng,exit_lat,exit_lng,notes"

    fun write(
        stays: List<CountryStay>,
        output: Appendable,
        nowForOpenStays: Instant = Clock.System.now(),
    ) {
        output.appendLine(HEADER)
        for (stay in stays) {
            output.appendLine(rowFor(stay, nowForOpenStays))
        }
    }

    private fun rowFor(stay: CountryStay, now: Instant): String {
        val tz = stay.attributionZone()
        val entryLocal = stay.entryAt.toLocalDateTime(tz)
        val exitLocal = stay.exitAt?.toLocalDateTime(tz)
        val effectiveExit = exitLocal ?: now.toLocalDateTime(tz)
        val durationDays = entryLocal.date.daysUntil(effectiveExit.date) + 1
        return buildString {
            append(stay.id).append(',')
            append(csvField(stay.countryCode)).append(',')
            append(csvField(CountryCatalog.nameFor(stay.countryCode))).append(',')
            append(entryLocal.date).append(',')
            append(formatTime(entryLocal)).append(',')
            append(exitLocal?.date?.toString().orEmpty()).append(',')
            append(exitLocal?.let(::formatTime).orEmpty()).append(',')
            append(durationDays).append(',')
            append(stay.confidence.name).append(',')
            append(stay.source.name).append(',')
            append(csvField(tz.id)).append(',')
            append(stay.entryLat?.toString().orEmpty()).append(',')
            append(stay.entryLng?.toString().orEmpty()).append(',')
            append(stay.exitLat?.toString().orEmpty()).append(',')
            append(stay.exitLng?.toString().orEmpty()).append(',')
            append(csvField(stay.notes))
        }
    }

    private fun formatTime(dt: LocalDateTime): String {
        val h = dt.hour.toString().padStart(2, '0')
        val m = dt.minute.toString().padStart(2, '0')
        val s = dt.second.toString().padStart(2, '0')
        return "$h:$m:$s"
    }

    private fun csvField(value: String?): String {
        if (value == null) return ""
        val needsQuoting = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuoting) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }
}
