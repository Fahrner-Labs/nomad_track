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
            calculateManualStayConfidence(listOf(EvidenceType.PHOTO)),
        )
        assertEquals(
            StayConfidence.MEDIUM,
            calculateManualStayConfidence(listOf(EvidenceType.RECEIPT)),
        )
    }

    @Test
    fun twoWeakEvidenceIsHigh() {
        assertEquals(
            StayConfidence.HIGH,
            calculateManualStayConfidence(listOf(EvidenceType.PHOTO, EvidenceType.RECEIPT)),
        )
    }

    @Test
    fun passportStampAloneIsHigh() {
        assertEquals(
            StayConfidence.HIGH,
            calculateManualStayConfidence(listOf(EvidenceType.PASSPORT_STAMP)),
        )
    }

    @Test
    fun boardingPassAloneIsHigh() {
        assertEquals(
            StayConfidence.HIGH,
            calculateManualStayConfidence(listOf(EvidenceType.BOARDING_PASS)),
        )
    }

    @Test
    fun mixedEvidenceWithStrongAlwaysHigh() {
        assertEquals(
            StayConfidence.HIGH,
            calculateManualStayConfidence(
                listOf(EvidenceType.PASSPORT_STAMP, EvidenceType.PHOTO),
            ),
        )
    }
}
