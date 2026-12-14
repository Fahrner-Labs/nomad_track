package com.fahrnerlabs.nomadtrack.ui.screens

import kotlin.time.Instant

/** The callbacks the country detail screen raises. */
data class CountryDetailScreenActions(
    val onBack: () -> Unit,
    val onStayClick: (Long) -> Unit,
    val onVisaClick: (Long) -> Unit,
    val onAddVisaClick: (countryCode: String) -> Unit,
    val onAddStay: (
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        notes: String?,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
)
