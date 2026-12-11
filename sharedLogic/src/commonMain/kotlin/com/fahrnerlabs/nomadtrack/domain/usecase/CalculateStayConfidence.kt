package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.DayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlin.time.Instant

/**
 * Stay Confidence is the band for a whole stay: the average of its days'
 * Day Confidence, banded with the same [scoreToBand] the day scorer uses.
 * This is the one place the whole-stay band is derived.
 *
 * A stay with no days is [StayConfidence.LOW] — preserving the Stay Detail
 * behaviour this replaces.
 */
fun calculateStayConfidence(days: List<DayConfidence>): StayConfidence {
    if (days.isEmpty()) return StayConfidence.LOW
    val average = days.sumOf { it.score } / days.size
    return scoreToBand(average)
}

/**
 * Convenience for callers that hold a stay's raw pings/evidence but not its
 * day scores (the stays list and both exports): filters evidence to the
 * stay's window, scores its days, then bands their average. The Stay Detail
 * screen already has the days and calls the overload above.
 */
fun calculateStayConfidence(
    stay: CountryStay,
    pings: List<LocationPing>,
    evidence: List<Evidence>,
    now: Instant,
): StayConfidence = calculateStayConfidence(
    calculateDayConfidence(
        stay = stay,
        pings = pings,
        evidence = evidence.filter { it.appliesToStay(stay, now) },
        now = now,
    ),
)

/**
 * Replaces every stay's stored [CountryStay.confidence] with the Stay
 * Confidence computed from its day scores. Derivation writes a LOW
 * placeholder because it has no pings/evidence; the list and both exports
 * call this so none of them emits the placeholder.
 */
fun List<CountryStay>.withCalculatedConfidence(
    pings: List<LocationPing>,
    evidence: List<Evidence>,
    now: Instant,
): List<CountryStay> = map { stay ->
    stay.copy(confidence = calculateStayConfidence(stay, pings, evidence, now))
}
