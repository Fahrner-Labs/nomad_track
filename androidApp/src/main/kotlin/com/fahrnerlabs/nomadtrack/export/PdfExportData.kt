package com.fahrnerlabs.nomadtrack.export

import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import kotlinx.datetime.LocalDate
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
    /** Day the ping chain is sealed through (plan 8); null when nothing sealed yet. */
    val integritySealedThrough: LocalDate? = null,
    /** First 16 hex chars of the sealed chain head; paired with [integritySealedThrough]. */
    val integrityHead: String? = null,
    /** False for EU/EEA/CH citizens; the summary then prints "not applicable". */
    val schengenApplies: Boolean = true,
)
