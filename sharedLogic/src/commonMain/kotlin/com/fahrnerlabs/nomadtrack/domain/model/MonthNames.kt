package com.fahrnerlabs.nomadtrack.domain.model

/**
 * Platform-localized abbreviated month name for a 1..12 [monthNumber], or null
 * when the platform has no name (callers fall back to a bundled English list).
 * Android/JVM answers from ICU via java.time; iOS returns null until the
 * target revives. Mirrors [localizedCountryName]'s expect/actual split.
 */
expect fun localizedShortMonthName(monthNumber: Int): String?
