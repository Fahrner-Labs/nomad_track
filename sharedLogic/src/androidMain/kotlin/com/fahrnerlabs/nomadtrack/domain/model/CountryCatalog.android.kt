package com.fahrnerlabs.nomadtrack.domain.model

import java.util.Locale

/**
 * ICU-backed country names in the app language. `Locale.getDefault()`
 * follows Android 13+ per-app locales, so the catalog switches language
 * with the rest of the UI. Unknown codes echo back from ICU as the code
 * itself — treated as "no name" so the bundled English map answers instead.
 */
internal actual fun localizedCountryName(code: String): String? =
    Locale("", code)
        .getDisplayCountry(Locale.getDefault())
        .takeUnless { it.isEmpty() || it == code }
