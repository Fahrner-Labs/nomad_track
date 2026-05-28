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

/**
 * Identity / right-to-be evidence (visas, residence permits, work permits) is
 * the strongest signal that survives Plan 7's removal of the BORDER_CROSSING
 * evidence category — border-crossing events themselves now live in
 * [com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing], and any
 * stamp-photo evidence attached to them is typed by the file (VISUAL / OTHER)
 * rather than by the event it documents.
 */
private val STRONG_EVIDENCE_TYPES = setOf(
    EvidenceType.IDENTITY,
)
