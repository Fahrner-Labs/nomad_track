package com.fahrnerlabs.nomadtrack.ui.util

import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.type_doc_drivers_license
import com.fahrnerlabs.nomadtrack.ui.resources.type_doc_id_card
import com.fahrnerlabs.nomadtrack.ui.resources.type_doc_other
import com.fahrnerlabs.nomadtrack.ui.resources.type_doc_passport
import com.fahrnerlabs.nomadtrack.ui.resources.type_doc_residence_permit
import com.fahrnerlabs.nomadtrack.ui.resources.type_docev_back
import com.fahrnerlabs.nomadtrack.ui.resources.type_docev_e_document
import com.fahrnerlabs.nomadtrack.ui.resources.type_docev_front
import com.fahrnerlabs.nomadtrack.ui.resources.type_docev_other
import com.fahrnerlabs.nomadtrack.ui.resources.type_docev_photo_page
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

fun PersonalDocumentType.labelRes(): StringResource = when (this) {
    PersonalDocumentType.PASSPORT -> Res.string.type_doc_passport
    PersonalDocumentType.ID_CARD -> Res.string.type_doc_id_card
    PersonalDocumentType.DRIVERS_LICENSE -> Res.string.type_doc_drivers_license
    PersonalDocumentType.RESIDENCE_PERMIT -> Res.string.type_doc_residence_permit
    PersonalDocumentType.OTHER -> Res.string.type_doc_other
}

@Composable
fun PersonalDocumentType.displayLabel(): String = stringResource(labelRes())

fun PersonalDocumentEvidenceType.labelRes(): StringResource = when (this) {
    PersonalDocumentEvidenceType.PHOTO_PAGE -> Res.string.type_docev_photo_page
    PersonalDocumentEvidenceType.FRONT -> Res.string.type_docev_front
    PersonalDocumentEvidenceType.BACK -> Res.string.type_docev_back
    PersonalDocumentEvidenceType.E_DOCUMENT -> Res.string.type_docev_e_document
    PersonalDocumentEvidenceType.OTHER -> Res.string.type_docev_other
}

@Composable
fun PersonalDocumentEvidenceType.displayLabel(): String = stringResource(labelRes())
