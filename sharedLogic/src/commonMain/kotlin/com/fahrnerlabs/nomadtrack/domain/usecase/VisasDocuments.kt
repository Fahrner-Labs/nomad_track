package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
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
    val thresholds: StatusThresholds = StatusThresholds.Default,
    val tz: TimeZone = TimeZone.currentSystemDefault(),
)

data class VisasDocumentSelection(
    val loud: VisasDocumentCandidate?,
    val others: List<VisasDocumentCandidate>,
)

fun buildVisasDocuments(input: VisasDocumentsInput): List<VisasDocumentCandidate> =
    input.visas.map { visa -> visaCandidate(visa, input) } +
        input.personalDocuments.map { document -> documentCandidate(document, input) }

fun selectVisasDocuments(candidates: List<VisasDocumentCandidate>): VisasDocumentSelection {
    val loud = selectLoudElement(
        candidates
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
    val others = candidates
        .filter { it !== loud }
        .sortedWith(
            compareBy(
                { -it.level.ordinal },
                { it.consequenceDate },
                { if (it.kind == DocumentKind.STAY_PERMISSION) 0 else 1 },
            ),
        )
    return VisasDocumentSelection(loud = loud, others = others)
}

private fun visaCandidate(visa: Visa, input: VisasDocumentsInput): VisasDocumentCandidate {
    val kind = visa.type.documentKind(visa.maxStayDays)
    val days = visa.daysRemaining(input.now, input.tz)
    val expiryLevel = statusLevel(StatusCheck.Expiry(kind, days), input.thresholds)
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
        val level = if (stayLevel != null) maxOf(expiryLevel, stayLevel) else expiryLevel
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
        )
    }
    return VisasDocumentCandidate(
        source = VisasDocumentSource.VISA,
        id = visa.id,
        countryCode = visa.countryCode,
        kind = kind,
        level = expiryLevel,
        expiryLevel = expiryLevel,
        daysUntilExpiry = days,
        consequenceDate = input.today.plusDays(maxOf(0, days)),
    )
}

private fun documentCandidate(
    document: PersonalDocument,
    input: VisasDocumentsInput,
): VisasDocumentCandidate {
    val days = document.daysRemaining(input.now, input.tz)
    val level = personalDocumentStatusLevel(document.type, days, input.thresholds)
    return VisasDocumentCandidate(
        source = VisasDocumentSource.PERSONAL_DOCUMENT,
        id = document.id,
        countryCode = document.countryCode,
        kind = document.type.documentKind(),
        level = level,
        expiryLevel = level,
        daysUntilExpiry = days,
        consequenceDate = if (days == null) {
            input.today
        } else {
            input.today.plusDays(maxOf(0, days))
        },
    )
}

private fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)
