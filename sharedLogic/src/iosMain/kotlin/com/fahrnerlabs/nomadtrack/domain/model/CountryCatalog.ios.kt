package com.fahrnerlabs.nomadtrack.domain.model

/**
 * iOS localization lands with the iOS port (NSLocale
 * localizedStringForCountryCode); until then the bundled English map answers.
 */
internal actual fun localizedCountryName(code: String): String? = null
