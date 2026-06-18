package com.fahrnerlabs.nomadtrack.ui.util

import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType

fun PersonalDocumentType.displayLabel(): String = when (this) {
    PersonalDocumentType.PASSPORT -> "Passport"
    PersonalDocumentType.ID_CARD -> "National ID"
    PersonalDocumentType.DRIVERS_LICENSE -> "Driver's licence"
    PersonalDocumentType.RESIDENCE_PERMIT -> "Residence permit"
    PersonalDocumentType.OTHER -> "Other"
}

fun PersonalDocumentEvidenceType.displayLabel(): String = when (this) {
    PersonalDocumentEvidenceType.PHOTO_PAGE -> "Photo page"
    PersonalDocumentEvidenceType.FRONT -> "Front"
    PersonalDocumentEvidenceType.BACK -> "Back"
    PersonalDocumentEvidenceType.E_DOCUMENT -> "E-document"
    PersonalDocumentEvidenceType.OTHER -> "Other"
}
