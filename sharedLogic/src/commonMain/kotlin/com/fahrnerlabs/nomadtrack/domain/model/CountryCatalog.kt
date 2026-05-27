package com.fahrnerlabs.nomadtrack.domain.model

object CountryCatalog {
    private val names = mapOf(
        "DE" to "Germany",
        "FR" to "France",
        "IT" to "Italy",
        "ES" to "Spain",
        "PT" to "Portugal",
        "NL" to "Netherlands",
        "BE" to "Belgium",
        "AT" to "Austria",
        "CH" to "Switzerland",
        "GB" to "United Kingdom",
        "IE" to "Ireland",
        "DK" to "Denmark",
        "SE" to "Sweden",
        "NO" to "Norway",
        "FI" to "Finland",
        "PL" to "Poland",
        "CZ" to "Czechia",
        "GR" to "Greece",
        "TR" to "Türkiye",
        "MA" to "Morocco",
        "EG" to "Egypt",
        "ZA" to "South Africa",
        "US" to "United States",
        "CA" to "Canada",
        "MX" to "Mexico",
        "BR" to "Brazil",
        "AR" to "Argentina",
        "TH" to "Thailand",
        "VN" to "Vietnam",
        "ID" to "Indonesia",
        "MY" to "Malaysia",
        "SG" to "Singapore",
        "JP" to "Japan",
        "KR" to "South Korea",
        "TW" to "Taiwan",
        "AE" to "United Arab Emirates",
        "AU" to "Australia",
        "NZ" to "New Zealand",
    )

    fun nameFor(code: String): String = names[code.uppercase()] ?: code.uppercase()

    /** All known (code, name) pairs sorted by country name — for picker UIs. */
    val all: List<Pair<String, String>> = names.toList().sortedBy { it.second }
}
