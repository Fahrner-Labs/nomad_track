package com.fahrnerlabs.nomadtrack.ui.util

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.model.visaRequiredFor
import com.fahrnerlabs.nomadtrack.R
import androidx.compose.ui.res.stringResource

/** Pure enum→resource mapping — usable from any context. */
@StringRes
fun VisaType.labelRes(): Int = when (this) {
    VisaType.TOURIST -> R.string.type_visa_tourist
    VisaType.BUSINESS -> R.string.type_visa_business
    VisaType.STUDENT -> R.string.type_visa_student
    VisaType.WORK -> R.string.type_visa_work
    VisaType.RESIDENCE -> R.string.type_visa_residence
    VisaType.TRANSIT -> R.string.type_visa_transit
    VisaType.NO_VISA_REQUIRED -> R.string.type_visa_no_visa_required
    VisaType.OTHER -> R.string.type_visa_other
}

@Composable
fun VisaType.displayLabel(): String = stringResource(labelRes())

/** "Tourist · Schengen" — the visa title suffix logic four screens hand-rolled (review §4.7). */
fun visaTitleLabel(typeLabel: String, isSchengenScope: Boolean): String =
    if (isSchengenScope) "$typeLabel · Schengen" else typeLabel

/**
 * When a visa is not a relevant concept for the user in [countryCode], the
 * transparency line shown instead of the "add visa" nag; null when a visa
 * genuinely could be needed.
 */
@Composable
fun noVisaNeededLabel(countryCode: String, citizenships: Set<String>): String? = when {
    countryCode in citizenships -> stringResource(R.string.novisa_citizenship)
    !visaRequiredFor(countryCode, citizenships) ->
        stringResource(R.string.novisa_freedom_of_movement)
    else -> null
}
