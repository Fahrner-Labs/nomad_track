package com.fahrnerlabs.nomadtrack.domain.model

import java.time.format.TextStyle
import java.util.Locale

/**
 * ICU-backed short month name in the app language. `Locale.getDefault()`
 * follows Android 13+ per-app locales, so month abbreviations switch language
 * with the rest of the UI.
 */
actual fun localizedShortMonthName(monthNumber: Int): String? =
    runCatching {
        java.time.Month.of(monthNumber)
            .getDisplayName(TextStyle.SHORT, Locale.getDefault())
    }.getOrNull()
