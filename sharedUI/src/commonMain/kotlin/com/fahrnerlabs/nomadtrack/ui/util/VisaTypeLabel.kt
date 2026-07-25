package com.fahrnerlabs.nomadtrack.ui.util

import com.fahrnerlabs.nomadtrack.domain.model.visaRequiredFor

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

/**
 * When a visa is not a relevant concept for the user in [countryCode], the
 * transparency line shown instead of the "add visa" nag; null when a visa
 * genuinely could be needed.
 */
fun noVisaNeededLabel(countryCode: String, citizenships: Set<String>): String? = when {
    countryCode in citizenships -> "No visa needed — citizenship"
    !visaRequiredFor(countryCode, citizenships) -> "No visa needed — EU/EEA/CH freedom of movement"
    else -> null
}
