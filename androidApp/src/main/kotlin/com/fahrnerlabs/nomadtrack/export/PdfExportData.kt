package com.fahrnerlabs.nomadtrack.export

import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

data class PdfExportData(
    val stays: List<CountryStay>,
    val crossings: List<BorderCrossing>,
    val schengenDays: Int,
    val daysByCountry: Map<String, Int>,
    val periodLabel: String,
    val generatedAt: Instant,
    val timeZone: TimeZone,
    /** "Integrity: ping chain sealed through …" (plan 8); null when nothing sealed yet. */
    val integrityLine: String? = null,
    /** False for EU/EEA/CH citizens; the summary then prints "not applicable". */
    val schengenApplies: Boolean = true,
)
