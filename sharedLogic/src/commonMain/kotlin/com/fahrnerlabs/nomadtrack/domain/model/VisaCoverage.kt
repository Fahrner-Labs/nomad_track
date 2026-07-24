package com.fahrnerlabs.nomadtrack.domain.model

import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_COUNTRIES

/**
 * Whether this visa grants entry to [targetCountryCode].
 *
 * - [VisaScope.SINGLE]: only the issuing country.
 * - [VisaScope.SCHENGEN]: any Schengen member state, regardless of which member
 *   actually issued the visa. We do not re-check that [Visa.countryCode] itself
 *   is in [SCHENGEN_COUNTRIES] — the editor UI constrains scope to SINGLE for
 *   non-Schengen issuers, and trusting the persisted value avoids odd silent
 *   drops if the membership list ever shifts.
 */
fun Visa.covers(targetCountryCode: String): Boolean = when (scope) {
    VisaScope.SINGLE -> countryCode == targetCountryCode
    VisaScope.SCHENGEN -> targetCountryCode in SCHENGEN_COUNTRIES
}

/** Active = covers [countryCode] AND the validity window contains [now]. */
fun Visa.isActiveFor(countryCode: String, now: kotlin.time.Instant): Boolean =
    covers(countryCode) && validFrom <= now && validUntil >= now
