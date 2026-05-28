package com.fahrnerlabs.nomadtrack.ui.util

import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidenceType

fun EvidenceType.displayLabel(): String = when (this) {
    EvidenceType.BORDER_CROSSING -> "Border crossing"
    EvidenceType.LODGING -> "Lodging"
    EvidenceType.DAILY_ACTIVITY -> "Daily activity"
    EvidenceType.COMMUNICATION -> "Comms / utilities"
    EvidenceType.IDENTITY -> "Identity / right-to-be"
    EvidenceType.VISUAL -> "Photo / video"
    EvidenceType.OTHER -> "Other"
}

/**
 * True for categories whose evidence typically spans a date range
 * (hotel stays, mobile bills, visa validity) — UI uses this to pick
 * between a single-date picker and a date-range picker.
 */
fun EvidenceType.isDateRangeType(): Boolean = when (this) {
    EvidenceType.LODGING,
    EvidenceType.COMMUNICATION,
    EvidenceType.IDENTITY -> true
    else -> false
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
