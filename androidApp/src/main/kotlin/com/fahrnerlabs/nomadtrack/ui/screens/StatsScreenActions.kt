package com.fahrnerlabs.nomadtrack.ui.screens

import kotlin.time.Instant

/** The callbacks the statistics screen raises. */
data class StatsScreenActions(
    val onBack: () -> Unit,
    val onCheckTrackingClick: () -> Unit,
    val onAddStay: (
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        notes: String?,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
)
