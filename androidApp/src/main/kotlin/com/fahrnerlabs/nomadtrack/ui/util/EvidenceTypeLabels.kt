package com.fahrnerlabs.nomadtrack.ui.util

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidenceType
import com.fahrnerlabs.nomadtrack.R
import androidx.compose.ui.res.stringResource

@StringRes
fun EvidenceType.labelRes(): Int = when (this) {
    EvidenceType.LODGING -> R.string.type_ev_lodging
    EvidenceType.DAILY_ACTIVITY -> R.string.type_ev_daily_activity
    EvidenceType.COMMUNICATION -> R.string.type_ev_communication
    EvidenceType.IDENTITY -> R.string.type_ev_identity
    EvidenceType.VISUAL -> R.string.type_ev_visual
    EvidenceType.OTHER -> R.string.type_ev_other
}

@Composable
fun EvidenceType.displayLabel(): String = stringResource(labelRes())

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

@StringRes
fun VisaEvidenceType.labelRes(): Int = when (this) {
    VisaEvidenceType.VISA_PAGE -> R.string.type_visaev_visa_page
    VisaEvidenceType.E_VISA -> R.string.type_visaev_e_visa
    VisaEvidenceType.APPROVAL_LETTER -> R.string.type_visaev_approval_letter
    VisaEvidenceType.PERMIT -> R.string.type_visaev_permit
    VisaEvidenceType.ENTRY_STAMP -> R.string.type_visaev_entry_stamp
    VisaEvidenceType.EXIT_STAMP -> R.string.type_visaev_exit_stamp
    VisaEvidenceType.PHOTO -> R.string.type_visaev_photo
    VisaEvidenceType.OTHER -> R.string.type_visaev_other
}

@Composable
fun VisaEvidenceType.displayLabel(): String = stringResource(labelRes())
