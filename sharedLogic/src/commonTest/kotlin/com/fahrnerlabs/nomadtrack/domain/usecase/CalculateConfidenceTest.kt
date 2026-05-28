package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlin.test.Test
import kotlin.test.assertEquals

class CalculateConfidenceTest {

    @Test
    fun noEvidenceIsLow() {
        assertEquals(StayConfidence.LOW, calculateManualStayConfidence(emptyList()))
    }

    @Test
    fun singleWeakEvidenceIsMedium() {
        assertEquals(
            StayConfidence.MEDIUM,
            calculateManualStayConfidence(listOf(EvidenceType.VISUAL)),
        )
        assertEquals(
            StayConfidence.MEDIUM,
            calculateManualStayConfidence(listOf(EvidenceType.DAILY_ACTIVITY)),
        )
    }

    @Test
    fun twoWeakEvidenceIsHigh() {
        assertEquals(
            StayConfidence.HIGH,
            calculateManualStayConfidence(listOf(EvidenceType.VISUAL, EvidenceType.DAILY_ACTIVITY)),
        )
    }

    @Test
    fun borderCrossingAloneIsHigh() {
        assertEquals(
            StayConfidence.HIGH,
            calculateManualStayConfidence(listOf(EvidenceType.BORDER_CROSSING)),
        )
    }

    @Test
    fun mixedEvidenceWithStrongAlwaysHigh() {
        assertEquals(
            StayConfidence.HIGH,
            calculateManualStayConfidence(
                listOf(EvidenceType.BORDER_CROSSING, EvidenceType.VISUAL),
            ),
        )
    }
}
