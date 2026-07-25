package com.fahrnerlabs.nomadtrack.ui.model

import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import androidx.compose.runtime.Immutable

@Immutable
data class ProfileUiState(
    val documents: List<PersonalDocumentUi>,
    /** Derived from valid passports/ID cards — see deriveCitizenships. */
    val citizenships: List<String> = emptyList(),
)

@Immutable
data class PersonalDocumentUi(
    val id: Long,
    val type: PersonalDocumentType,
    val countryCode: String,
    val countryName: String,
    val documentNumber: String?,
    val fullName: String?,
    val validUntilEpochMs: Long?,
    /** null when the document has no expiry on file. */
    val daysRemaining: Int?,
    val isExpired: Boolean,
)
