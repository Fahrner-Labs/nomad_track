package com.fahrnerlabs.nomadtrack.ui.util

import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidenceType
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.type_ev_communication
import com.fahrnerlabs.nomadtrack.ui.resources.type_ev_daily_activity
import com.fahrnerlabs.nomadtrack.ui.resources.type_ev_identity
import com.fahrnerlabs.nomadtrack.ui.resources.type_ev_lodging
import com.fahrnerlabs.nomadtrack.ui.resources.type_ev_other
import com.fahrnerlabs.nomadtrack.ui.resources.type_ev_visual
import com.fahrnerlabs.nomadtrack.ui.resources.type_visaev_approval_letter
import com.fahrnerlabs.nomadtrack.ui.resources.type_visaev_e_visa
import com.fahrnerlabs.nomadtrack.ui.resources.type_visaev_entry_stamp
import com.fahrnerlabs.nomadtrack.ui.resources.type_visaev_exit_stamp
import com.fahrnerlabs.nomadtrack.ui.resources.type_visaev_other
import com.fahrnerlabs.nomadtrack.ui.resources.type_visaev_permit
import com.fahrnerlabs.nomadtrack.ui.resources.type_visaev_photo
import com.fahrnerlabs.nomadtrack.ui.resources.type_visaev_visa_page
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

fun EvidenceType.labelRes(): StringResource = when (this) {
    EvidenceType.LODGING -> Res.string.type_ev_lodging
    EvidenceType.DAILY_ACTIVITY -> Res.string.type_ev_daily_activity
    EvidenceType.COMMUNICATION -> Res.string.type_ev_communication
    EvidenceType.IDENTITY -> Res.string.type_ev_identity
    EvidenceType.VISUAL -> Res.string.type_ev_visual
    EvidenceType.OTHER -> Res.string.type_ev_other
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

fun VisaEvidenceType.labelRes(): StringResource = when (this) {
    VisaEvidenceType.VISA_PAGE -> Res.string.type_visaev_visa_page
    VisaEvidenceType.E_VISA -> Res.string.type_visaev_e_visa
    VisaEvidenceType.APPROVAL_LETTER -> Res.string.type_visaev_approval_letter
    VisaEvidenceType.PERMIT -> Res.string.type_visaev_permit
    VisaEvidenceType.ENTRY_STAMP -> Res.string.type_visaev_entry_stamp
    VisaEvidenceType.EXIT_STAMP -> Res.string.type_visaev_exit_stamp
    VisaEvidenceType.PHOTO -> Res.string.type_visaev_photo
    VisaEvidenceType.OTHER -> Res.string.type_visaev_other
}

@Composable
fun VisaEvidenceType.displayLabel(): String = stringResource(labelRes())
