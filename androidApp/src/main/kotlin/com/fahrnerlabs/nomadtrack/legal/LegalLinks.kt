package com.fahrnerlabs.nomadtrack.legal

/**
 * Externally-hosted legal pages linked from the About & legal screen and the
 * Play Console listing.
 *
 * TODO(release): point these at the real, published pages before submitting to
 * Play. A privacy policy is mandatory for a location/personal-data app. The
 * legal-notice page is a provider/contact page (a formal German Impressum is
 * only required if the operator is established in Germany — see notes).
 * Placeholders use the example.com domain — confirm or replace.
 */
object LegalLinks {
    const val PRIVACY_POLICY_URL = "https://example.com/nomadtrack/privacy"
    const val LEGAL_NOTICE_URL = "https://example.com/nomadtrack/legal"
}

/** One open-source component shown on the About screen. */
data class OpenSourceComponent(
    val name: String,
    val license: String,
    val url: String,
)

/**
 * The notable third-party components bundled in the app, for attribution.
 * Hand-curated — review when dependencies change. Most are Apache-2.0; MapLibre
 * is BSD-2-Clause, the country-boundary data is public domain, circle-flags is
 * MIT and Lucide is ISC with its Feather-derived icons MIT. Full notices are in
 * THIRD_PARTY_NOTICES.md.
 */
val OPEN_SOURCE_COMPONENTS = listOf(
    OpenSourceComponent("Jetpack Compose & AndroidX", "Apache-2.0", "https://developer.android.com/jetpack"),
    OpenSourceComponent("Kotlin, Coroutines, Serialization, kotlinx-datetime", "Apache-2.0", "https://github.com/JetBrains/kotlin"),
    OpenSourceComponent("Koin", "Apache-2.0", "https://insert-koin.io"),
    OpenSourceComponent("SQLDelight", "Apache-2.0", "https://github.com/cashapp/sqldelight"),
    OpenSourceComponent("Kermit", "Apache-2.0", "https://github.com/touchlab/Kermit"),
    OpenSourceComponent("MapLibre Native", "BSD-2-Clause", "https://github.com/maplibre/maplibre-native"),
    OpenSourceComponent("Haze", "Apache-2.0", "https://github.com/chrisbanes/haze"),
    OpenSourceComponent("Natural Earth (country boundary data)", "Public domain", "https://www.naturalearthdata.com"),
    OpenSourceComponent(
        "circle-flags (HatScripts)",
        "MIT · Copyright (c) 2026 HatScripts",
        "https://github.com/HatScripts/circle-flags",
    ),
    OpenSourceComponent(
        "Lucide (icons)",
        "ISC · Copyright (c) 2026 Lucide Icons and Contributors · Feather-derived icons MIT · Copyright (c) 2013-present Cole Bemis",
        "https://lucide.dev",
    ),
)
