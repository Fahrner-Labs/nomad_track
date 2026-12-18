package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.model.deriveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.isSchengenExempt
import com.fahrnerlabs.nomadtrack.domain.usecase.DocumentKind
import com.fahrnerlabs.nomadtrack.domain.usecase.ExpiredDocumentState
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitKind
import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_THRESHOLD_DAYS
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusCheck
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.VisasDocumentCandidate
import com.fahrnerlabs.nomadtrack.domain.usecase.VisasDocumentSelection
import com.fahrnerlabs.nomadtrack.domain.usecase.VisasDocumentSource
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateSchengenDays
import com.fahrnerlabs.nomadtrack.domain.usecase.statusLevel
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

@Immutable
data class VisasUiState(
    val loud: VisasDocumentUi? = null,
    val schengen: VisasSchengenUi? = null,
    val sections: List<VisasSectionUi> = emptyList(),
    val past: List<VisasDocumentUi> = emptyList(),
    /** True only for the initial placeholder value, before the DB flows emit. */
    val isLoading: Boolean = false,
) {
    private val documentedActiveCount: Int
        get() = (if (loud != null) 1 else 0) + sections.sumOf { it.documents.size }
    val activeCount: Int
        get() = documentedActiveCount + if (schengen != null) 1 else 0
    val documentCount: Int
        get() = documentedActiveCount + past.size
}

@Immutable
data class VisasSchengenUi(
    val daysUsed: Int,
    val daysLeft: Int,
    val level: StatusLevel,
    val citizenshipUnknown: Boolean,
)

@Immutable
data class VisasSectionUi(
    val kind: DocumentKind,
    val documents: List<VisasDocumentUi>,
)

@Immutable
data class VisasDocumentUi(
    val source: VisasDocumentSource,
    val id: Long,
    val countryCode: String,
    val countryName: String,
    val kind: DocumentKind,
    /** Display level on the Visas tab: a document that is not warning or danger reads as Good. */
    val level: StatusLevel,
    val expiryLevel: StatusLevel,
    val daysLeft: Int?,
    val validUntilEpochMs: Long?,
    val stayLevel: StatusLevel? = null,
    val maxStayDays: Int? = null,
    val daysUsedOnStay: Int? = null,
    val entryEpochMs: Long? = null,
    val visaType: VisaType? = null,
    val isSchengenScope: Boolean = false,
    val personalDocumentType: PersonalDocumentType? = null,
    val expiredState: ExpiredDocumentState? = null,
)

private val sectionOrder = listOf(
    DocumentKind.STAY_PERMISSION,
    DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA,
    DocumentKind.PASSPORT,
    DocumentKind.OTHER_DOCUMENT,
)

internal fun buildVisasUiState(
    selection: VisasDocumentSelection,
    visas: List<Visa>,
    personalDocuments: List<PersonalDocument>,
    currentStay: CountryStay?,
): VisasUiState {
    val visasById = visas.associateBy { it.id }
    val documentsById = personalDocuments.associateBy { it.id }
    fun VisasDocumentCandidate.toUi(): VisasDocumentUi {
        val visa = if (source == VisasDocumentSource.VISA) visasById[id] else null
        val document = if (source == VisasDocumentSource.PERSONAL_DOCUMENT) documentsById[id] else null
        return VisasDocumentUi(
            source = source,
            id = id,
            countryCode = countryCode,
            countryName = CountryCatalog.nameFor(countryCode),
            kind = kind,
            level = displayLevel(level),
            expiryLevel = displayLevel(expiryLevel),
            daysLeft = daysUntilExpiry,
            validUntilEpochMs = (visa?.validUntil ?: document?.validUntil)?.toEpochMilliseconds(),
            stayLevel = stayLevel?.let(::displayLevel),
            maxStayDays = maxStayDays,
            daysUsedOnStay = daysUsedOnStay,
            entryEpochMs = if (daysUsedOnStay != null) currentStay?.entryAt?.toEpochMilliseconds() else null,
            visaType = visa?.type,
            isSchengenScope = visa?.scope == VisaScope.SCHENGEN,
            personalDocumentType = document?.type,
            expiredState = expiredState,
        )
    }

    val sections = sectionOrder.mapNotNull { kind ->
        val documents = selection.others
            .filter { it.kind == kind }
            .map { it.toUi() }
        if (documents.isEmpty()) null else VisasSectionUi(kind, documents)
    }
    return VisasUiState(
        loud = selection.loud?.toUi(),
        sections = sections,
        past = selection.past.map { it.toUi() },
        isLoading = false,
    )
}

internal fun buildSchengenUi(
    stays: List<CountryStay>,
    personalDocuments: List<PersonalDocument>,
    today: LocalDate,
    now: Instant,
    thresholds: StatusThresholds = StatusThresholds.Default,
): VisasSchengenUi? {
    val citizenships = deriveCitizenships(personalDocuments, now)
    if (isSchengenExempt(citizenships)) return null
    val used = calculateSchengenDays(stays, today, now)
    return VisasSchengenUi(
        daysUsed = used,
        daysLeft = SCHENGEN_THRESHOLD_DAYS - used,
        level = statusLevel(
            StatusCheck.Limit(LimitKind.SCHENGEN, SCHENGEN_THRESHOLD_DAYS, used),
            thresholds,
        ),
        citizenshipUnknown = citizenships.isEmpty(),
    )
}

private fun displayLevel(level: StatusLevel): StatusLevel =
    if (level == StatusLevel.NORMAL) StatusLevel.GOOD else level
