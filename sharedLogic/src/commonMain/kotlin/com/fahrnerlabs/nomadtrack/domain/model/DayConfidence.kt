package com.fahrnerlabs.nomadtrack.domain.model

import kotlinx.datetime.LocalDate

/**
 * Per-day evidence score for a single calendar day of a stay. The score is the
 * raw 0..1 number the algorithm produced; [band] is the discretized 4-level
 * label for UI rendering. [pingFactor] and [docFactor] are exposed so a
 * breakdown UI can explain *why* a day landed in its band.
 *
 * See [com.fahrnerlabs.nomadtrack.domain.usecase.calculateDayConfidence] for
 * the formula. The user-facing question is "can we defensibly claim presence
 * on this day?", not "is this day documented to the second?" — so a day with
 * three good pings and no documents still reaches HIGH.
 */
data class DayConfidence(
    val date: LocalDate,
    val score: Double,
    val band: StayConfidence,
    val pingFactor: Double,
    val docFactor: Double,
    val pingCount: Int,
    val coverageBuckets: Int,
    val evidenceTypes: Set<EvidenceType>,
)
