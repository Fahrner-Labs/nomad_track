package com.fahrnerlabs.nomadtrack.domain.model

import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_COUNTRIES
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Citizenship is a fact about the user, derived — like everything else in
 * this app — from artifacts, not assertions: the issuing countries of the
 * user's VALID passports and national ID cards on the Profile tab. There is
 * deliberately no manual override; the escape hatch for "I don't want to
 * type my passport details" is a minimal document (type + country, no
 * expiry), which counts as valid indefinitely.
 *
 * Consumers: Schengen 90/180 applicability (Overview/Stats cards, PDF),
 * visa prompts/nags via [visaRequiredFor], and future jurisdiction rule
 * packs.
 */

/**
 * Citizens of these states have EU/EEA/Swiss freedom of movement — the
 * Schengen 90/180 short-stay rule does not apply to them. Note this is NOT
 * the Schengen-membership list: Ireland is exempt-by-citizenship without
 * being in Schengen.
 */
val SCHENGEN_EXEMPT_CITIZENSHIPS: Set<String> = setOf(
    // EU 27
    "AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR", "DE", "GR",
    "HU", "IE", "IT", "LV", "LT", "LU", "MT", "NL", "PL", "PT", "RO", "SK",
    "SI", "ES", "SE",
    // EEA
    "IS", "LI", "NO",
    // Bilateral free movement
    "CH",
)

fun isSchengenExempt(citizenships: Set<String>): Boolean =
    citizenships.any { it in SCHENGEN_EXEMPT_CITIZENSHIPS }

/**
 * Whether a visa is even a relevant concept for the user in [countryCode]:
 * never for a country of citizenship, and never inside Schengen for someone
 * with EU/EEA/CH freedom of movement. Everything that nags about visas
 * (Overview prompt, stay/country "no visa on file" cards) routes through
 * this one rule.
 */
fun visaRequiredFor(countryCode: String, citizenships: Set<String>): Boolean =
    countryCode !in citizenships &&
        !(isSchengenExempt(citizenships) && countryCode in SCHENGEN_COUNTRIES)

/**
 * The issuing countries of currently-valid citizenship-proving documents.
 * Only [PersonalDocumentType.PASSPORT] and [PersonalDocumentType.ID_CARD]
 * count — a driver's license proves nothing about citizenship, and a
 * residence permit's country is the HOST country (usually the opposite of
 * citizenship). "Valid" = no expiry set, or expiry in the future; an expired
 * passport drops out until the renewed document is entered, which is the
 * honest evidence posture.
 */
fun deriveCitizenships(documents: List<PersonalDocument>, now: Instant): Set<String> =
    documents
        .asSequence()
        .filter { it.type == PersonalDocumentType.PASSPORT || it.type == PersonalDocumentType.ID_CARD }
        .filter { it.validUntil == null || it.validUntil > now }
        .map { it.countryCode.trim().uppercase() }
        .filter(String::isNotEmpty)
        .toSet()

/** One shared source for every consumer of the derived citizenship set. */
class ObserveCitizenships(
    private val personalDocumentRepository: PersonalDocumentRepository,
    private val clock: Clock = Clock.System,
) {
    operator fun invoke(): Flow<Set<String>> =
        personalDocumentRepository.observeAll().map { documents ->
            deriveCitizenships(documents, clock.now())
        }

    suspend fun current(): Set<String> = invoke().first()
}
