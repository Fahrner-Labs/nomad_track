package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import kotlin.time.Instant

/**
 * The single entry point for user-created stays (review §4.3). This logic used
 * to live twice — in StaysViewModel (full version) and OverviewViewModel's
 * gap-fill path (missing every guard below), which could create a second
 * parallel open stay the Stays screen explicitly forbids.
 *
 * Smart-extend rules when "Still here" is on (exitAt == null) and an open stay
 * already exists:
 *  - Same country, new entry earlier → extend the existing stay backward
 *    (updateStay promotes auto→edited as needed) and merge notes.
 *  - Same country, new entry not earlier → no-op; the open stay already covers it.
 *  - Different country → refuse; the user must close the existing open stay first.
 *
 * New manual stays start at LOW confidence — they carry no evidence yet; adding
 * evidence later recomputes via the day scorer.
 */
class AddManualStayUseCase(
    private val stayRepository: CountryStayRepository,
) {
    suspend operator fun invoke(
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        notes: String?,
    ): Result<Unit> = runCatching {
        require(exitAt == null || exitAt >= entryAt) { "Exit must be on or after entry" }

        if (exitAt == null) {
            val existingOpen = stayRepository.getCurrent()
            if (existingOpen != null && existingOpen.countryCode == countryCode) {
                if (entryAt < existingOpen.entryAt) {
                    stayRepository.updateStay(
                        id = existingOpen.id,
                        countryCode = countryCode,
                        entryAt = entryAt,
                        exitAt = null,
                        confidence = existingOpen.confidence,
                        notes = mergeNotes(existingOpen.notes, notes),
                    )
                }
                return@runCatching
            }
            if (existingOpen != null) {
                error(
                    "An open stay already exists in ${existingOpen.countryCode}. " +
                        "Close it (set an exit date) before opening a new one.",
                )
            }
            stayRepository.insertOpenStay(
                countryCode = countryCode,
                entryAt = entryAt,
                entryLat = null,
                entryLng = null,
                confidence = StayConfidence.LOW,
                source = StaySource.MANUAL,
                notes = notes,
            )
        } else {
            stayRepository.insertClosedStay(
                countryCode = countryCode,
                entryAt = entryAt,
                exitAt = exitAt,
                entryLat = null,
                entryLng = null,
                exitLat = null,
                exitLng = null,
                confidence = StayConfidence.LOW,
                source = StaySource.MANUAL,
                notes = notes,
            )
        }
        Unit
    }

    private fun mergeNotes(a: String?, b: String?): String? =
        listOfNotNull(a, b)
            .filter { it.isNotBlank() }
            .joinToString("\n---\n")
            .ifBlank { null }
}
