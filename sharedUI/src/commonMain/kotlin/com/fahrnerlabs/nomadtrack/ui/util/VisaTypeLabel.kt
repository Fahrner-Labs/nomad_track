package com.fahrnerlabs.nomadtrack.ui.util

import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.model.visaRequiredFor
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.novisa_citizenship
import com.fahrnerlabs.nomadtrack.ui.resources.novisa_freedom_of_movement
import com.fahrnerlabs.nomadtrack.ui.resources.type_visa_business
import com.fahrnerlabs.nomadtrack.ui.resources.type_visa_no_visa_required
import com.fahrnerlabs.nomadtrack.ui.resources.type_visa_other
import com.fahrnerlabs.nomadtrack.ui.resources.type_visa_residence
import com.fahrnerlabs.nomadtrack.ui.resources.type_visa_student
import com.fahrnerlabs.nomadtrack.ui.resources.type_visa_tourist
import com.fahrnerlabs.nomadtrack.ui.resources.type_visa_transit
import com.fahrnerlabs.nomadtrack.ui.resources.type_visa_work
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Pure enum→resource mapping — usable from any context. */
fun VisaType.labelRes(): StringResource = when (this) {
    VisaType.TOURIST -> Res.string.type_visa_tourist
    VisaType.BUSINESS -> Res.string.type_visa_business
    VisaType.STUDENT -> Res.string.type_visa_student
    VisaType.WORK -> Res.string.type_visa_work
    VisaType.RESIDENCE -> Res.string.type_visa_residence
    VisaType.TRANSIT -> Res.string.type_visa_transit
    VisaType.NO_VISA_REQUIRED -> Res.string.type_visa_no_visa_required
    VisaType.OTHER -> Res.string.type_visa_other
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
    countryCode in citizenships -> stringResource(Res.string.novisa_citizenship)
    !visaRequiredFor(countryCode, citizenships) ->
        stringResource(Res.string.novisa_freedom_of_movement)
    else -> null
}
