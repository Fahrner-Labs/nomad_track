package com.fahrnerlabs.nomadtrack.debug.scenario

import com.fahrnerlabs.nomadtrack.data.seed.SampleDataSeeder
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.ClearAllData
import com.fahrnerlabs.nomadtrack.ui.model.DebugScenario
import com.fahrnerlabs.nomadtrack.ui.model.ScenarioFixture
import com.fahrnerlabs.nomadtrack.ui.model.ScenarioSampleData

data class ScenarioStores(
    val stays: CountryStayRepository,
    val visas: VisaRepository,
    val documents: PersonalDocumentRepository,
    val trips: PlannedTripRepository,
)

/** Debug-only: replace the local database with a named scenario or the normal sample data. */
class DebugScenarioSeeder(
    private val clearAllData: ClearAllData,
    private val stores: ScenarioStores,
    private val state: DebugScenarioState,
    private val sampleDataSeeder: SampleDataSeeder,
    private val dataGuard: DebugScenarioDataGuard,
) {
    suspend fun apply(key: String): Boolean {
        val normalized = key.trim().lowercase()
        if (normalized == RESET_KEY || normalized == "reset") {
            if (!dataGuard.canReplaceData()) return false
            clearAllData()
            state.clear()
            sampleDataSeeder.seedIfEmpty()
            return true
        }
        val scenario = DebugScenario.fromKey(normalized) ?: return false
        if (!dataGuard.canReplaceData()) return false
        clearAllData()
        try {
            seed(ScenarioSampleData.fixture(scenario))
        } catch (error: Throwable) {
            state.clear()
            try {
                clearAllData()
            } catch (cleanup: Throwable) {
                error.addSuppressed(cleanup)
            }
            throw error
        }
        state.set(scenario)
        return true
    }

    private suspend fun seed(fixture: ScenarioFixture) {
        fixture.stays.forEach { stay -> stores.stays.insert(stay) }
        fixture.visas.forEach { visa -> stores.visas.insert(visa) }
        fixture.documents.forEach { document -> stores.documents.insert(document) }
        fixture.plannedTrips.forEach { trip -> stores.trips.insert(trip) }
    }

    private suspend fun CountryStayRepository.insert(stay: CountryStay) {
        val exitAt = stay.exitAt
        if (exitAt == null) {
            insertOpenStay(
                countryCode = stay.countryCode,
                entryAt = stay.entryAt,
                entryLat = stay.entryLat,
                entryLng = stay.entryLng,
                confidence = stay.confidence,
                source = stay.source,
                notes = stay.notes,
            )
        } else {
            insertClosedStay(
                countryCode = stay.countryCode,
                entryAt = stay.entryAt,
                exitAt = exitAt,
                entryLat = stay.entryLat,
                entryLng = stay.entryLng,
                exitLat = stay.exitLat,
                exitLng = stay.exitLng,
                confidence = stay.confidence,
                source = stay.source,
                notes = stay.notes,
            )
        }
    }

    private suspend fun VisaRepository.insert(visa: Visa) {
        insert(
            countryCode = visa.countryCode,
            type = visa.type,
            scope = visa.scope,
            documentNumber = visa.documentNumber,
            issuedAt = visa.issuedAt,
            validFrom = visa.validFrom,
            validUntil = visa.validUntil,
            maxStayDays = visa.maxStayDays,
            multiEntry = visa.multiEntry,
            notes = visa.notes,
            createdAt = visa.createdAt,
        )
    }

    private suspend fun PersonalDocumentRepository.insert(document: PersonalDocument) {
        insert(
            type = document.type,
            countryCode = document.countryCode,
            documentNumber = document.documentNumber,
            fullName = document.fullName,
            nationality = document.nationality,
            issuedAt = document.issuedAt,
            validUntil = document.validUntil,
            notes = document.notes,
            createdAt = document.createdAt,
        )
    }

    private suspend fun PlannedTripRepository.insert(trip: PlannedTrip) {
        insert(
            countryCode = trip.countryCode,
            startDate = trip.startDate,
            endDate = trip.endDate,
            status = trip.status,
            notes = trip.notes,
            createdAt = trip.createdAt,
        )
    }

    private companion object {
        const val RESET_KEY = "normal"
    }
}
