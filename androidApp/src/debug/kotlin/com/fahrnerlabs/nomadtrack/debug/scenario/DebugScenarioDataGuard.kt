package com.fahrnerlabs.nomadtrack.debug.scenario

import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * Decides whether the debug scenario seeder may wipe the local database.
 *
 * The database is disposable only when it holds no data, holds only the normal debug sample data, or a debug
 * scenario is active. Real tracking data, user documents, trips, visas, pings, or evidence make the seeder refuse.
 */
class DebugScenarioDataGuard(
    private val state: DebugScenarioState,
    private val database: NomadTrackDatabase,
    private val stays: CountryStayRepository,
) {
    suspend fun canReplaceData(): Boolean {
        if (state.active != null) return true
        if (isEmpty()) return true
        return isNormalSampleData()
    }

    private fun isEmpty(): Boolean =
        database.borderCrossingsQueries.countAll().executeAsOne() == 0L && hasNoOtherData()

    private suspend fun isNormalSampleData(): Boolean {
        if (!hasNoOtherData()) return false
        val loaded = stays.getAll().sortedBy { it.entryAt }
        if (loaded.size.toLong() != SAMPLE_STAY_COUNT) return false
        val open = loaded.last()
        if (open.countryCode != "DE" || open.exitAt != null) return false
        val now = open.entryAt + 12.days
        val expected = sampleStays(now)
        if (loaded.zip(expected).any { (actual, expectedStay) ->
                val (country, entry, exit) = expectedStay
                actual.countryCode != country || actual.entryAt != entry || actual.exitAt != exit
            }
        ) {
            return false
        }
        if (loaded.any { it.notes != null || it.previousEntryAt != null || it.previousExitAt != null }) return false
        return crossingsMatchSample(now)
    }

    private fun sampleStays(now: Instant): List<Triple<String, Instant, Instant?>> = listOf(
        Triple("MA", now - 87.days, now - 72.days),
        Triple("PT", now - 72.days, now - 51.days),
        Triple("ES", now - 51.days, now - 36.days),
        Triple("IT", now - 36.days, now - 24.days),
        Triple("FR", now - 24.days, now - 12.days),
        Triple("DE", now - 12.days, null),
    )

    private fun crossingsMatchSample(now: Instant): Boolean {
        val expected = sampleStays(now)
        val countries = expected.map { it.first }.toSet()
        val entryCountries = expected.associate { (country, entry, _) -> entry.toEpochMilliseconds() to country }
        val boundaryTimes = expected.flatMap { (_, entry, exit) ->
            listOfNotNull(entry.toEpochMilliseconds(), exit?.toEpochMilliseconds())
        }.toSet()
        return database.borderCrossingsQueries.selectAll().executeAsList().all { crossing ->
            val departure = crossing.departure_at_utc_ms
            val arrival = crossing.arrival_at_utc_ms
            departure in boundaryTimes &&
                arrival == departure &&
                (crossing.to_country_code == null || entryCountries[departure] == crossing.to_country_code) &&
                (crossing.from_country_code == null || crossing.from_country_code in countries) &&
                crossing.notes == null &&
                crossing.previous_entry_at_utc_ms == null &&
                crossing.previous_exit_at_utc_ms == null
        }
    }

    private fun hasNoOtherData(): Boolean =
        database.visasQueries.countAll().executeAsOne() == 0L &&
            database.personalDocumentsQueries.countAll().executeAsOne() == 0L &&
            database.plannedTripsQueries.countAll().executeAsOne() == 0L &&
            database.locationPingsQueries.countAll().executeAsOne() == 0L &&
            database.pingChainQueries.countAll().executeAsOne() == 0L &&
            database.evidenceQueries.selectAll().executeAsList().isEmpty() &&
            database.visaEvidenceQueries.selectAll().executeAsList().isEmpty() &&
            database.personalDocumentEvidenceQueries.selectAll().executeAsList().isEmpty() &&
            database.plannedTripEvidenceQueries.selectAll().executeAsList().isEmpty()

    private companion object {
        const val SAMPLE_STAY_COUNT = 6L
    }
}
