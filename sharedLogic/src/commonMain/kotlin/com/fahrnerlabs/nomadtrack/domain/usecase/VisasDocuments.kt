package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.model.isActiveFor
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlin.time.Instant

enum class VisasDocumentSource { VISA, PERSONAL_DOCUMENT }

data class VisasDocumentCandidate(
    val source: VisasDocumentSource,
    val id: Long,
    val countryCode: String,
    val kind: DocumentKind,
    val level: StatusLevel,
    val expiryLevel: StatusLevel,
    val daysUntilExpiry: Int?,
    val consequenceDate: LocalDate,
    val stayLevel: StatusLevel? = null,
    val maxStayDays: Int? = null,
    val daysUsedOnStay: Int? = null,
    val expiredState: ExpiredDocumentState? = null,
) {
    val daysUntilStayLimit: Int?
        get() = if (maxStayDays != null && daysUsedOnStay != null) {
            maxStayDays - daysUsedOnStay
        } else {
            null
        }
}

data class VisasDocumentsInput(
    val today: LocalDate,
    val now: Instant,
    val currentStay: CountryStay?,
    val visas: List<Visa>,
    val personalDocuments: List<PersonalDocument>,
    val plannedTrips: List<PlannedTrip> = emptyList(),
    val thresholds: StatusThresholds = StatusThresholds.Default,
    val tz: TimeZone = TimeZone.currentSystemDefault(),
)

data class VisasDocumentSelection(
    val loud: VisasDocumentCandidate?,
    val others: List<VisasDocumentCandidate>,
    val past: List<VisasDocumentCandidate> = emptyList(),
)

fun buildVisasDocuments(input: VisasDocumentsInput): List<VisasDocumentCandidate> {
    val expiredStates = expiredDocumentStates(
        today = input.today,
        now = input.now,
        currentStayCountryCode = input.currentStay?.countryCode,
        plannedTrips = input.plannedTrips,
        visas = input.visas,
        personalDocuments = input.personalDocuments,
        tz = input.tz,
    )
    return input.visas.map { visa ->
        visaCandidate(
            visa,
            input,
            expiredStates[ExpiredDocumentRef(VisasDocumentSource.VISA, visa.id)],
        )
    } + input.personalDocuments.map { document ->
        documentCandidate(
            document,
            input,
            expiredStates[ExpiredDocumentRef(VisasDocumentSource.PERSONAL_DOCUMENT, document.id)],
        )
    }
}

fun selectVisasDocuments(candidates: List<VisasDocumentCandidate>): VisasDocumentSelection {
    val active = candidates.filter { it.expiredState?.isQuiet != true }
    val loud = selectLoudElement(
        active
            .filter { it.level.isLoud }
            .map { candidate ->
                StatusCandidate(
                    item = candidate,
                    level = candidate.level,
                    kind = if (candidate.kind == DocumentKind.STAY_PERMISSION) {
                        StatusItemKind.LIMIT
                    } else {
                        StatusItemKind.DOCUMENT
                    },
                    consequenceDate = candidate.consequenceDate,
                )
            },
    )?.item
    val others = active
        .filter { it !== loud }
        .sortedWith(
            compareBy(
                { -it.level.ordinal },
                { it.consequenceDate },
                { if (it.kind == DocumentKind.STAY_PERMISSION) 0 else 1 },
            ),
        )
    val past = candidates
        .filter { it.expiredState?.isQuiet == true }
        .sortedWith(
            compareByDescending<VisasDocumentCandidate> { it.daysUntilExpiry ?: Int.MIN_VALUE }
                .thenByDescending { it.id },
        )
    return VisasDocumentSelection(loud = loud, others = others, past = past)
}

private fun visaCandidate(
    visa: Visa,
    input: VisasDocumentsInput,
    expiredState: ExpiredDocumentState?,
): VisasDocumentCandidate {
    val kind = visa.type.documentKind(visa.maxStayDays)
    val days = visa.daysRemaining(input.now, input.tz)
    val expiryLevel = statusLevel(StatusCheck.Expiry(kind, days), input.thresholds)
    val quiet = expiredState?.isQuiet == true
    if (kind == DocumentKind.STAY_PERMISSION && visa.maxStayDays != null) {
        val daysUsed = input.currentStay
            ?.takeIf { visa.isActiveFor(it.countryCode, input.now) }
            ?.let { inclusiveStayDays(it, input.now) }
        val stayLevel = daysUsed?.let { used ->
            statusLevel(
                StatusCheck.Limit(LimitKind.STAY_PERMISSION, visa.maxStayDays, used),
                input.thresholds,
            )
        }
        val level = when {
            quiet -> StatusLevel.NORMAL
            stayLevel != null -> maxOf(expiryLevel, stayLevel)
            else -> expiryLevel
        }
        val stayLeft = daysUsed?.let { visa.maxStayDays - it }
        val consequenceDate = when {
            stayLevel == null -> input.today.plusDays(maxOf(0, days))
            expiryLevel > stayLevel -> input.today.plusDays(maxOf(0, days))
            else -> input.today.plusDays(maxOf(0, stayLeft ?: 0))
        }
        return VisasDocumentCandidate(
            source = VisasDocumentSource.VISA,
            id = visa.id,
            countryCode = visa.countryCode,
            kind = kind,
            level = level,
            expiryLevel = expiryLevel,
            daysUntilExpiry = days,
            consequenceDate = consequenceDate,
            stayLevel = stayLevel,
            maxStayDays = visa.maxStayDays,
            daysUsedOnStay = daysUsed,
            expiredState = expiredState,
        )
    }
    return VisasDocumentCandidate(
        source = VisasDocumentSource.VISA,
        id = visa.id,
        countryCode = visa.countryCode,
        kind = kind,
        level = if (quiet) StatusLevel.NORMAL else expiryLevel,
        expiryLevel = expiryLevel,
        daysUntilExpiry = days,
        consequenceDate = input.today.plusDays(maxOf(0, days)),
        expiredState = expiredState,
    )
}

private fun documentCandidate(
    document: PersonalDocument,
    input: VisasDocumentsInput,
    expiredState: ExpiredDocumentState?,
): VisasDocumentCandidate {
    val days = document.daysRemaining(input.now, input.tz)
    val expiryLevel = personalDocumentStatusLevel(document.type, days, input.thresholds)
    val quiet = expiredState?.isQuiet == true
    return VisasDocumentCandidate(
        source = VisasDocumentSource.PERSONAL_DOCUMENT,
        id = document.id,
        countryCode = document.countryCode,
        kind = document.type.documentKind(),
        level = if (quiet) StatusLevel.NORMAL else expiryLevel,
        expiryLevel = expiryLevel,
        daysUntilExpiry = days,
        consequenceDate = if (days == null) {
            input.today
        } else {
            input.today.plusDays(maxOf(0, days))
        },
        expiredState = expiredState,
    )
}

private fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)
