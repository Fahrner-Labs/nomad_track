package com.fahrnerlabs.nomadtrack.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Calendar-date expiry helpers for [PersonalDocument], mirroring [Visa]'s. validUntil
 * is stored as midnight-UTC of the picked calendar date (date-picker convention);
 * compare in user-local calendar days, never as 24h durations.
 *
 * Returns `null` when [PersonalDocument.validUntil] is null (i.e. the document has no
 * fixed expiry). Callers should treat null as "no expiry to warn about."
 */

val PersonalDocument.expiryDate: LocalDate?
    get() = validUntil?.toLocalDateTime(TimeZone.UTC)?.date

fun PersonalDocument.daysRemaining(
    now: Instant,
    tz: TimeZone = TimeZone.currentSystemDefault(),
): Int? = expiryDate?.let { now.toLocalDateTime(tz).date.daysUntil(it) }

fun PersonalDocument.isExpired(
    now: Instant,
    tz: TimeZone = TimeZone.currentSystemDefault(),
): Boolean = (daysRemaining(now, tz) ?: 0) < 0
