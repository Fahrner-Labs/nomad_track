package com.fahrnerlabs.nomadtrack.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Calendar-date expiry helpers for [Visa].
 *
 * `validUntil` is stored as midnight-UTC of the picked calendar date (that's what the
 * Material 3 date picker hands back). Treat it as a date, not an instant: compare
 * calendar days in the user's local zone, not 24h-block durations.
 */

val Visa.expiryDate: LocalDate
    get() = validUntil.toLocalDateTime(TimeZone.UTC).date

val Visa.validFromDate: LocalDate
    get() = validFrom.toLocalDateTime(TimeZone.UTC).date

fun Visa.daysRemaining(
    now: Instant,
    tz: TimeZone = TimeZone.currentSystemDefault(),
): Int = now.toLocalDateTime(tz).date.daysUntil(expiryDate)

fun Visa.isExpired(
    now: Instant,
    tz: TimeZone = TimeZone.currentSystemDefault(),
): Boolean = daysRemaining(now, tz) < 0