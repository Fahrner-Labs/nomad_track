package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.model.expiryDate
import com.fahrnerlabs.nomadtrack.domain.model.validFromDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

enum class ExpiredDocumentState {
    NEEDS_ATTENTION,
    QUIET_SUPERSEDED,
    QUIET_NOT_RELEVANT;

    val isQuiet: Boolean get() = this != NEEDS_ATTENTION
}

data class ExpiredDocumentRef(
    val source: VisasDocumentSource,
    val id: Long,
)

data class ExpiredDocumentContextLoaders(
    val openStayCountry: suspend () -> String? = { null },
    val plannedTrips: suspend () -> List<PlannedTrip> = { emptyList() },
    val visas: suspend () -> List<Visa> = { emptyList() },
    val personalDocuments: suspend () -> List<PersonalDocument> = { emptyList() },
)

fun expiredDocumentStates(
    today: LocalDate,
    now: Instant,
    currentStayCountryCode: String?,
    plannedTrips: List<PlannedTrip>,
    visas: List<Visa>,
    personalDocuments: List<PersonalDocument>,
    tz: TimeZone = TimeZone.currentSystemDefault(),
): Map<ExpiredDocumentRef, ExpiredDocumentState> {
    val entries = buildList {
        visas.forEach { visa ->
            val kind = visa.type.documentKind(visa.maxStayDays)
            val days = visa.daysRemaining(now, tz)
            val schengen = visa.scope == VisaScope.SCHENGEN
            add(
                Entry(
                    ref = ExpiredDocumentRef(VisasDocumentSource.VISA, visa.id),
                    kind = kind,
                    area = if (schengen) SCHENGEN_AREA else visa.countryCode,
                    countries = if (schengen) SCHENGEN_COUNTRIES else setOf(visa.countryCode),
                    expiryDate = visa.expiryDate,
                    started = visa.validFromDate <= today,
                    expired = days < 0,
                ),
            )
        }
        personalDocuments.forEach { document ->
            val expiry = document.expiryDate ?: return@forEach
            val days = document.daysRemaining(now, tz) ?: return@forEach
            val anywhere = document.type == PersonalDocumentType.PASSPORT ||
                document.type == PersonalDocumentType.ID_CARD
            add(
                Entry(
                    ref = ExpiredDocumentRef(VisasDocumentSource.PERSONAL_DOCUMENT, document.id),
                    kind = document.type.documentKind(),
                    area = document.countryCode,
                    countries = if (anywhere) null else setOf(document.countryCode),
                    expiryDate = expiry,
                    started = true,
                    expired = days < 0,
                ),
            )
        }
    }

    val result = mutableMapOf<ExpiredDocumentRef, ExpiredDocumentState>()
    entries.groupBy { it.area to it.kind }.values.forEach { group ->
        val latestExpiry = group.maxOf { it.expiryDate }
        group.filter { it.expired }.forEach { entry ->
            result[entry.ref] = when {
                isSuperseded(entry, group, latestExpiry) -> ExpiredDocumentState.QUIET_SUPERSEDED
                isAttentionLocation(entry, currentStayCountryCode, plannedTrips, today) ->
                    ExpiredDocumentState.NEEDS_ATTENTION
                else -> ExpiredDocumentState.QUIET_NOT_RELEVANT
            }
        }
    }
    return result
}

private fun isSuperseded(
    entry: Entry,
    group: List<Entry>,
    latestExpiry: LocalDate,
): Boolean = group.any { other ->
    other.expiryDate > entry.expiryDate && (
        (other.started && !other.expired) ||
            (other.expired && other.started && other.expiryDate == latestExpiry)
        )
}

private const val SCHENGEN_AREA = "\u0000SCHENGEN"

private data class Entry(
    val ref: ExpiredDocumentRef,
    val kind: DocumentKind,
    val area: String,
    val countries: Set<String>?,
    val expiryDate: LocalDate,
    val started: Boolean,
    val expired: Boolean,
)

private fun isAttentionLocation(
    entry: Entry,
    currentStayCountryCode: String?,
    plannedTrips: List<PlannedTrip>,
    today: LocalDate,
): Boolean {
    val countries = entry.countries ?: return true
    if (currentStayCountryCode != null && currentStayCountryCode in countries) return true
    return plannedTrips.any { it.endDate >= today && it.countryCode in countries }
}
