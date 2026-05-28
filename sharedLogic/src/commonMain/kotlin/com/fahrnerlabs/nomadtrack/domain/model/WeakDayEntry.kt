package com.fahrnerlabs.nomadtrack.domain.model

import kotlinx.datetime.LocalDate

/**
 * A single weak-confidence day surfaced to the user from the cross-stay
 * scan. Carries enough context to render a list row and deep-link into the
 * owning stay via [stayId]. The factor breakdown mirrors [DayConfidence] so
 * the WeakDays screen can reuse the same per-day breakdown UI as
 * StayDetail.
 */
data class WeakDayEntry(
    val date: LocalDate,
    val stayId: Long,
    val countryCode: String,
    val score: Double,
    val band: StayConfidence,
    val pingFactor: Double,
    val docFactor: Double,
    val pingCount: Int,
    val coverageBuckets: Int,
    val evidenceTypes: Set<EvidenceType>,
)
