package com.fahrnerlabs.nomadtrack.ui.model

import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import androidx.compose.runtime.Immutable
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.model.deriveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.isExpired
import com.fahrnerlabs.nomadtrack.domain.usecase.countBorderCrossings
import com.fahrnerlabs.nomadtrack.domain.usecase.taxYearWindow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

@Immutable
data class ProfileUiState(
    val documents: List<PersonalDocumentUi>,
    /** Derived from valid passports/ID cards — see deriveCitizenships. */
    val citizenships: List<String> = emptyList(),
    val borderCrossingsThisYear: Int = 0,
    val isLoading: Boolean = false,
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

fun buildProfileUiState(
    documents: List<PersonalDocument>,
    crossings: List<BorderCrossing>,
    taxYearStartMonth: Int,
    now: Instant,
    todayZone: TimeZone,
): ProfileUiState {
    val today = now.toLocalDateTime(todayZone).date
    val window = taxYearWindow(today, taxYearStartMonth)
    return ProfileUiState(
        documents = documents.map { it.toUi(now, todayZone) },
        citizenships = deriveCitizenships(documents, now).sorted(),
        borderCrossingsThisYear = countBorderCrossings(crossings, window, todayZone),
    )
}

private fun PersonalDocument.toUi(now: Instant, zone: TimeZone): PersonalDocumentUi = PersonalDocumentUi(
    id = id,
    type = type,
    countryCode = countryCode,
    countryName = CountryCatalog.nameFor(countryCode),
    documentNumber = documentNumber,
    fullName = fullName,
    validUntilEpochMs = validUntil?.toEpochMilliseconds(),
    daysRemaining = daysRemaining(now, zone),
    isExpired = isExpired(now, zone),
)
