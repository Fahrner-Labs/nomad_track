package com.fahrnerlabs.nomadtrack.export

import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainVerification
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

data class PdfExportData(
    val stays: List<CountryStay>,
    val crossings: List<BorderCrossing>,
    val schengenDays: Int,
    val daysByCountry: Map<String, Int>,
    /** Structured period — the exporter renders the label in the export language. */
    val period: StatsPeriod,
    val generatedAt: Instant,
    val timeZone: TimeZone,
    /** Chain verdict re-verified at export time (FAH-697, ADR 0013). */
    val integrityChain: ChainVerification = ChainVerification.Empty,
    /** False for EU/EEA/CH citizens; the summary then prints "not applicable". */
    val schengenApplies: Boolean = true,
)
