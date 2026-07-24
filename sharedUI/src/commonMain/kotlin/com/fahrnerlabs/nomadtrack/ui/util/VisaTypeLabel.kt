package com.fahrnerlabs.nomadtrack.ui.util

import com.fahrnerlabs.nomadtrack.domain.model.VisaType

fun VisaType.displayLabel(): String = when (this) {
    VisaType.TOURIST -> "Tourist"
    VisaType.BUSINESS -> "Business"
    VisaType.STUDENT -> "Student"
    VisaType.WORK -> "Work"
    VisaType.RESIDENCE -> "Residence"
    VisaType.TRANSIT -> "Transit"
    VisaType.NO_VISA_REQUIRED -> "No visa needed"
    VisaType.OTHER -> "Other"
}

/** "Tourist · Schengen" — the visa title suffix logic four screens hand-rolled (review §4.7). */
fun visaTitleLabel(typeLabel: String, isSchengenScope: Boolean): String =
    if (isSchengenScope) "$typeLabel · Schengen" else typeLabel
