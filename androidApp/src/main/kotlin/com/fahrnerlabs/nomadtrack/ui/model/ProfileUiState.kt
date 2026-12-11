package com.fahrnerlabs.nomadtrack.ui.model

import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import androidx.compose.runtime.Immutable

@Immutable
data class ProfileUiState(
    val documents: List<PersonalDocumentUi>,
    /** Derived from valid passports/ID cards — see deriveCitizenships. */
    val citizenships: List<String> = emptyList(),
    /** At-a-glance travel figures for the current period; the Profile card is a
     *  tappable teaser that opens the full Stats screen. */
    val totalDaysTracked: Int = 0,
    val countriesVisited: Int = 0,
    /** Current period (tax/calendar year); null while loading. */
    val statsPeriod: StatsPeriod? = null,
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
