package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.attributionZone
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.model.isActiveFor
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

enum class TodayLimitKind { SCHENGEN, RULE_183, STAY_PERMISSION }

enum class TodayDocumentKind { VISA, PERSONAL_DOCUMENT }

sealed interface TodayCandidate {
    val level: StatusLevel
    val consequenceDate: LocalDate
    val kind: StatusItemKind

    data class Limit(
        val limitKind: TodayLimitKind,
        override val level: StatusLevel,
        val limitDays: Int,
        val daysUsed: Int,
        val daysLeft: Int,
        override val consequenceDate: LocalDate,
        val countryCode: String? = null,
        val visaId: Long? = null,
    ) : TodayCandidate {
        override val kind: StatusItemKind get() = StatusItemKind.LIMIT
    }

    data class Document(
        val documentKind: TodayDocumentKind,
        val id: Long,
        override val level: StatusLevel,
        val daysLeft: Int,
        override val consequenceDate: LocalDate,
        val countryCode: String,
        val documentType: PersonalDocumentType? = null,
    ) : TodayCandidate {
        override val kind: StatusItemKind get() = StatusItemKind.DOCUMENT
    }
}

data class TodaySelection(
    val hero: TodayCandidate,
    val others: List<TodayCandidate>,
    val allClear: Boolean,
)

fun selectTodayHero(candidates: List<TodayCandidate>): TodaySelection? {
    if (candidates.isEmpty()) return null
    val comparator = compareBy<TodayCandidate>(
        { -it.level.ordinal },
        { it.consequenceDate },
        { if (it.kind == StatusItemKind.LIMIT) 0 else 1 },
    )
    val hero = selectLoudElement(
        candidates.map {
            StatusCandidate(
                item = it,
                level = it.level,
                kind = it.kind,
                consequenceDate = it.consequenceDate,
            )
        },
    )!!.item
    val others = candidates.filter { it !== hero }.sortedWith(comparator)
    return TodaySelection(
        hero = hero,
        others = others,
        allClear = candidates.none { it.level.isLoud },
    )
}

data class TodayLimitInputs(
    val today: LocalDate,
    val now: Instant,
    val currentStay: CountryStay?,
    val daysInCurrentCountry: Int,
    val schengenDays: Int,
    val recordedDays: Int,
    val schengenApplies: Boolean,
    val show183DayOnToday: Boolean = true,
    val showSchengenOnToday: Boolean = true,
    val visas: List<Visa>,
    val personalDocuments: List<PersonalDocument>,
    val plannedTrips: List<PlannedTrip> = emptyList(),
    val schengenCountries: Set<String> = SCHENGEN_COUNTRIES,
    val thresholds: StatusThresholds = StatusThresholds.Default,
    val tz: TimeZone = TimeZone.currentSystemDefault(),
)

private fun TodayLimitInputs.schengenCandidate(inSchengenArea: Boolean): TodayCandidate.Limit? {
    val showSchengen = schengenApplies &&
        (inSchengenArea || recordedDays >= SCHENGEN_FORECAST_MIN_RECORDED_DAYS)
    if (!showSchengenOnToday || !showSchengen) return null
    val limit = SCHENGEN_THRESHOLD_DAYS
    val used = schengenDays
    val level = if (inSchengenArea) {
        statusLevel(StatusCheck.Limit(LimitKind.SCHENGEN, limit, used), thresholds)
    } else {
        StatusLevel.NORMAL
    }
    return TodayCandidate.Limit(
        limitKind = TodayLimitKind.SCHENGEN,
        level = level,
        limitDays = limit,
        daysUsed = used,
        daysLeft = limit - used,
        consequenceDate = today.plusDays(maxOf(0, limit - used)),
    )
}

private fun TodayLimitInputs.rule183Candidate(country: String): TodayCandidate.Limit? {
    if (!show183DayOnToday) return null
    val taxUsed = daysInCurrentCountry
    return TodayCandidate.Limit(
        limitKind = TodayLimitKind.RULE_183,
        level = taxLimitStatusLevel(taxUsed, RESIDENCY_THRESHOLD_DAYS, thresholds),
        limitDays = RESIDENCY_THRESHOLD_DAYS,
        daysUsed = taxUsed,
        daysLeft = (RESIDENCY_THRESHOLD_DAYS - 1) - taxUsed,
        consequenceDate = today.plusDays(maxOf(0, RESIDENCY_THRESHOLD_DAYS - taxUsed)),
        countryCode = country,
    )
}

fun buildTodayCandidates(inputs: TodayLimitInputs): List<TodayCandidate> {
    val current = inputs.currentStay
    val today = inputs.today
    val candidates = mutableListOf<TodayCandidate>()
    val expiredStates = expiredDocumentStates(
        today = today,
        now = inputs.now,
        currentStayCountryCode = current?.countryCode,
        plannedTrips = inputs.plannedTrips,
        visas = inputs.visas,
        personalDocuments = inputs.personalDocuments,
        tz = inputs.tz,
    )

    val inSchengenArea = current != null && current.countryCode in inputs.schengenCountries
    inputs.schengenCandidate(inSchengenArea)?.let { candidates += it }

    if (current == null) return candidates
    val country = current.countryCode
    inputs.rule183Candidate(country)?.let { candidates += it }

    val activeStayPermissions = inputs.visas.filter { visa ->
        visa.isActiveFor(country, inputs.now) &&
            visa.maxStayDays != null &&
            visa.type.documentKind(visa.maxStayDays) == DocumentKind.STAY_PERMISSION
    }
    val stayPermissionIds = activeStayPermissions.map { it.id }.toSet()
    val stayPermissionCandidates = activeStayPermissions.map { visa ->
        val maxStay = visa.maxStayDays!!
        val used = inclusiveStayDays(current, inputs.now)
        val limitLevel = statusLevel(
            StatusCheck.Limit(LimitKind.STAY_PERMISSION, maxStay, used),
            inputs.thresholds,
        )
        val daysToExpiry = visa.daysRemaining(inputs.now, inputs.tz)
        val expiryLevel = statusLevel(
            StatusCheck.Expiry(DocumentKind.STAY_PERMISSION, daysToExpiry),
            inputs.thresholds,
        )
        val level = maxOf(limitLevel, expiryLevel)
        val consequenceDate = if (expiryLevel > limitLevel) {
            today.plusDays(maxOf(0, daysToExpiry))
        } else {
            today.plusDays(maxOf(0, maxStay - used))
        }
        TodayCandidate.Limit(
            limitKind = TodayLimitKind.STAY_PERMISSION,
            level = level,
            limitDays = maxStay,
            daysUsed = used,
            daysLeft = maxStay - used,
            consequenceDate = consequenceDate,
            countryCode = country,
            visaId = visa.id,
        )
    }
    selectTodayHero(stayPermissionCandidates)?.hero?.let { candidates += it }

    inputs.visas.filter { it.id !in stayPermissionIds }.forEach { visa ->
        val expiredRef = ExpiredDocumentRef(VisasDocumentSource.VISA, visa.id)
        if (expiredStates[expiredRef]?.isQuiet == true) return@forEach
        val days = visa.daysRemaining(inputs.now, inputs.tz)
        val level = visaStatusLevel(
            type = visa.type,
            maxStayDays = visa.maxStayDays,
            daysUntilExpiry = days,
            thresholds = inputs.thresholds,
        )
        if (level.isLoud) {
            candidates += TodayCandidate.Document(
                documentKind = TodayDocumentKind.VISA,
                id = visa.id,
                level = level,
                daysLeft = days,
                consequenceDate = today.plusDays(maxOf(0, days)),
                countryCode = visa.countryCode,
            )
        }
    }

    inputs.personalDocuments.forEach { document ->
        val expiredRef = ExpiredDocumentRef(VisasDocumentSource.PERSONAL_DOCUMENT, document.id)
        if (expiredStates[expiredRef]?.isQuiet == true) return@forEach
        val days = document.daysRemaining(inputs.now, inputs.tz) ?: return@forEach
        val level = personalDocumentStatusLevel(document.type, days, inputs.thresholds)
        if (level.isLoud) {
            candidates += TodayCandidate.Document(
                documentKind = TodayDocumentKind.PERSONAL_DOCUMENT,
                id = document.id,
                level = level,
                daysLeft = days,
                consequenceDate = today.plusDays(maxOf(0, days)),
                countryCode = document.countryCode,
                documentType = document.type,
            )
        }
    }

    return candidates
}

fun countRecordedDays(
    stays: List<CountryStay>,
    today: LocalDate,
    now: Instant,
): Int {
    val days = mutableSetOf<LocalDate>()
    for (stay in stays) {
        val zone = stay.attributionZone()
        val entry = stay.entryAt.toLocalDateTime(zone).date
        val exit = (stay.exitAt ?: now).toLocalDateTime(zone).date
        val end = minOf(exit, today)
        if (entry > end) continue
        var date = entry
        while (date <= end) {
            days.add(date)
            date = date.plus(1, DateTimeUnit.DAY)
        }
    }
    return days.size
}

fun schengenDailyHistory(
    stays: List<CountryStay>,
    today: LocalDate,
    now: Instant,
    days: Int = 90,
    schengenCountries: Set<String> = SCHENGEN_COUNTRIES,
): List<Pair<LocalDate, Int>> {
    val start = today.minus((days - 1).coerceAtLeast(0), DateTimeUnit.DAY)
    val points = mutableListOf<Pair<LocalDate, Int>>()
    var date = start
    while (date <= today) {
        points += date to calculateSchengenDays(stays, date, now, schengenCountries)
        date = date.plus(1, DateTimeUnit.DAY)
    }
    return points
}

fun countryCumulativeHistory(
    stays: List<CountryStay>,
    countryCode: String,
    window: ClosedRange<LocalDate>,
    today: LocalDate,
    now: Instant,
): List<Pair<LocalDate, Int>> {
    val end = minOf(today, window.endInclusive)
    if (window.start > end) return emptyList()
    val presence = mutableSetOf<LocalDate>()
    for (stay in stays) {
        if (stay.countryCode == countryCode) {
            val zone = stay.attributionZone()
            val entry = stay.entryAt.toLocalDateTime(zone).date
            val exit = (stay.exitAt ?: now).toLocalDateTime(zone).date
            val start = maxOf(entry, window.start)
            val stayEnd = minOf(exit, end)
            if (start <= stayEnd) {
                var date = start
                while (date <= stayEnd) {
                    presence.add(date)
                    date = date.plus(1, DateTimeUnit.DAY)
                }
            }
        }
    }
    val points = mutableListOf<Pair<LocalDate, Int>>()
    var count = 0
    var date = window.start
    while (date <= end) {
        if (date in presence) count++
        points += date to count
        date = date.plus(1, DateTimeUnit.DAY)
    }
    return points
}

private fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)
