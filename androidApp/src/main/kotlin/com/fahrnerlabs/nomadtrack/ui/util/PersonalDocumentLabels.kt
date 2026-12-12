package com.fahrnerlabs.nomadtrack.ui.util

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.R
import androidx.compose.ui.res.stringResource

@StringRes
fun PersonalDocumentType.labelRes(): Int = when (this) {
    PersonalDocumentType.PASSPORT -> R.string.type_doc_passport
    PersonalDocumentType.ID_CARD -> R.string.type_doc_id_card
    PersonalDocumentType.DRIVERS_LICENSE -> R.string.type_doc_drivers_license
    PersonalDocumentType.RESIDENCE_PERMIT -> R.string.type_doc_residence_permit
    PersonalDocumentType.OTHER -> R.string.type_doc_other
}

@Composable
fun PersonalDocumentType.displayLabel(): String = stringResource(labelRes())

@StringRes
fun PersonalDocumentEvidenceType.labelRes(): Int = when (this) {
    PersonalDocumentEvidenceType.PHOTO_PAGE -> R.string.type_docev_photo_page
    PersonalDocumentEvidenceType.FRONT -> R.string.type_docev_front
    PersonalDocumentEvidenceType.BACK -> R.string.type_docev_back
    PersonalDocumentEvidenceType.E_DOCUMENT -> R.string.type_docev_e_document
    PersonalDocumentEvidenceType.OTHER -> R.string.type_docev_other
}

@Composable
fun PersonalDocumentEvidenceType.displayLabel(): String = stringResource(labelRes())
