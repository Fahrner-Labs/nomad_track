package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StayEditDates
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import kotlin.time.Instant

/**
 * Walks the chronologically-sorted crossing list and produces the derived
 * stays — one stay per *continuous presence* in a country. Plan 7's
 * "stays are a projection of crossings" rule, in pure form.
 *
 * Rules:
 *
 *  - The stay between crossing N and crossing N+1 has
 *    `countryCode = N.toCountryCode`, `entryAt = N.arrivalAt`,
 *    `exitAt = N+1.departureAt`. Stay ID = `N.id` (the entry crossing's id)
 *    — a stable identity that survives anywhere the entry crossing
 *    survives, so existing `StayDetail(stayId)` deep links keep working.
 *
 *  - The last crossing in the list has no successor → it produces the
 *    *open* stay (`exitAt = null`) covering all time after `arrivalAt`.
 *
 *  - **Transit periods** (`N+1.departureAt > N+1.arrivalAt` for a future
 *    crossing is impossible; the relevant case is `N+1.departureAt >
 *    N.arrivalAt` with `N+1.departureAt > N+1.arrivalAt` — wait, transit
 *    is when a *single* crossing has `departureAt < arrivalAt`, meaning
 *    travel spans multiple days). For each crossing whose
 *    `arrivalAt > departureAt`, days strictly between the two are
 *    in-transit and **not** part of either adjacent stay. The day-confidence
 *    scorer simply won't see them because they're outside both stays'
 *    `[entryAt, exitAt]` ranges.
 *
 *  - **A crossing pair must share country** (`N.toCountryCode ==
 *    N+1.fromCountryCode`) for the derived stay to be valid. If the user
 *    inserts inconsistent crossings (manual edit error), we still derive
 *    a stay from N's perspective and trust `N.toCountryCode` — N+1's
 *    `fromCountryCode` is treated as advisory, not authoritative.
 *
 *  - Pre-baseline state: if the list is empty, no stays. If the first
 *    crossing is `CrossingSource.BASELINE`, it has `fromCountryCode =
 *    null` and only generates a forward-looking stay (no prior period).
 *
 * @param crossings the full crossings list. Need not be sorted — this fn
 *                  sorts internally by `departureAt` for determinism.
 * @param now used as the effective "end of open stay" reference (e.g. for
 *            computing days-in-country). The open stay itself has
 *            `exitAt = null`; this parameter is passed through so callers
 *            that need a closed-form duration can compute it consistently.
 */
fun deriveStays(
    crossings: List<BorderCrossing>,
    now: Instant,
    previousDates: Map<Long, StayEditDates> = emptyMap(),
): List<CountryStay> {
    if (crossings.isEmpty()) return emptyList()
    @Suppress("UNUSED_PARAMETER") val nowRef = now  // kept in the signature for future use
    val sorted = crossings.sortedWith(compareBy({ it.departureAt }, { it.id }))
    val stays = mutableListOf<CountryStay>()
    for (i in sorted.indices) {
        val entryCrossing = sorted[i]
        // Exit-only crossings (to_country == null) close the previous stay
        // (via being someone else's next-crossing exitAt) but don't open one.
        val countryCode = entryCrossing.toCountryCode ?: continue
        // getOrNull, not drop().firstOrNull(): drop() copies the list tail on every
        // iteration, making this hot path O(N²) in allocations per derivation.
        val nextCrossing = sorted.getOrNull(i + 1)
        val entryAt = entryCrossing.arrivalAt
        val exitAt = nextCrossing?.departureAt
        val previous = previousDates[entryCrossing.id]
        stays += CountryStay(
            id = entryCrossing.id,
            countryCode = countryCode,
            entryAt = entryAt,
            exitAt = exitAt,
            entryLat = null,
            entryLng = null,
            exitLat = null,
            exitLng = null,
            confidence = StayConfidence.LOW,  // derived from day scores by Plan-5 callers; LOW is the safe placeholder
            notes = entryCrossing.notes,
            source = entryCrossing.source.toStaySource(),
            tz = entryCrossing.tz,
            previousEntryAt = previous?.entryAt,
            previousExitAt = previous?.exitAt,
        )
    }
    return stays
}

private fun CrossingSource.toStaySource(): StaySource = when (this) {
    CrossingSource.AUTO, CrossingSource.BASELINE -> StaySource.AUTO
    CrossingSource.MANUAL -> StaySource.MANUAL
    CrossingSource.EDITED -> StaySource.EDITED
}
