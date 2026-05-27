package com.fahrnerlabs.nomadtrack.ui.util

import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidenceType

fun EvidenceType.displayLabel(): String = when (this) {
    EvidenceType.PASSPORT_STAMP -> "Passport stamp"
    EvidenceType.BOARDING_PASS -> "Boarding pass"
    EvidenceType.FLIGHT_BOOKING -> "Flight booking"
    EvidenceType.HOTEL_BOOKING -> "Hotel booking"
    EvidenceType.TRANSPORT_TICKET -> "Transport ticket"
    EvidenceType.RECEIPT -> "Receipt"
    EvidenceType.PHOTO -> "Photo"
    EvidenceType.OTHER -> "Other"
}

fun VisaEvidenceType.displayLabel(): String = when (this) {
    VisaEvidenceType.VISA_PAGE -> "Visa page"
    VisaEvidenceType.E_VISA -> "e-Visa"
    VisaEvidenceType.APPROVAL_LETTER -> "Approval letter"
    VisaEvidenceType.PERMIT -> "Permit"
    VisaEvidenceType.ENTRY_STAMP -> "Entry stamp"
    VisaEvidenceType.EXIT_STAMP -> "Exit stamp"
    VisaEvidenceType.PHOTO -> "Photo"
    VisaEvidenceType.OTHER -> "Other"
}
