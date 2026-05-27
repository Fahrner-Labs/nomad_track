package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence

/**
 * Computes the confidence of a manually-entered or user-edited stay from the set of
 * evidence attached to it. The intent is that the user can never set confidence
 * directly — it's a deterministic function of what evidence is on file, so the
 * field reflects how defensible the entry actually is for tax/legal purposes.
 *
 * Rules:
 *   - any strong evidence (passport stamp, boarding pass) → HIGH
 *   - any ≥ 2 pieces of evidence → HIGH
 *   - any 1 piece of evidence → MEDIUM
 *   - no evidence → LOW
 *
 * Stays from automatic detection use [StayDetectionConfig]'s ping-density rule
 * instead — see [detectStays].
 */
fun calculateManualStayConfidence(evidence: List<EvidenceType>): StayConfidence {
    if (evidence.any { it in STRONG_EVIDENCE_TYPES }) return StayConfidence.HIGH
    return when {
        evidence.size >= 2 -> StayConfidence.HIGH
        evidence.size == 1 -> StayConfidence.MEDIUM
        else -> StayConfidence.LOW
    }
}

private val STRONG_EVIDENCE_TYPES = setOf(
    EvidenceType.PASSPORT_STAMP,
    EvidenceType.BOARDING_PASS,
)
