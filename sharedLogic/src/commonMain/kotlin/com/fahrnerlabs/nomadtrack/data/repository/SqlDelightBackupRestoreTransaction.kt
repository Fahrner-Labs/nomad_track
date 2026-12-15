package com.fahrnerlabs.nomadtrack.data.repository

import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.domain.backup.BackupRestoreTransaction
import com.fahrnerlabs.nomadtrack.domain.backup.BackupRestoreTransactionScope
import com.fahrnerlabs.nomadtrack.domain.integrity.SealedDay
import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripEvidence
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidence
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

/**
 * SQLDelight implementation of the atomic restore transaction. All wipe and insert
 * statements (including bulk crossings, pings, ping chain and pre-v4 stay synthesis)
 * run inside one `transactionWithResult`, so any failure rolls the whole restore back
 * to the state before it started.
 */
class SqlDelightBackupRestoreTransaction(
    private val database: NomadTrackDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: Clock = Clock.System,
    timeZone: () -> TimeZone = TimeZone.Companion::currentSystemDefault,
) : BackupRestoreTransaction {

    private val stays = SqlDelightCountryStayRepository(
        database = database,
        crossingsRepository = SqlDelightBorderCrossingRepository(database, ioDispatcher),
        ioDispatcher = ioDispatcher,
        clock = clock,
        timeZone = timeZone,
    )

    override suspend fun <T> run(block: BackupRestoreTransactionScope.() -> T): T =
        withContext(ioDispatcher) {
            database.transactionWithResult {
                TransactionScope(database, stays).block()
            }
        }
}

private class TransactionScope(
    private val database: NomadTrackDatabase,
    private val stays: SqlDelightCountryStayRepository,
) : BackupRestoreTransactionScope {

    override fun deletePlannedTripEvidence() {
        database.plannedTripEvidenceQueries.deleteAll()
    }
    override fun deletePlannedTrips() {
        database.plannedTripsQueries.deleteAll()
    }
    override fun deletePersonalDocumentEvidence() {
        database.personalDocumentEvidenceQueries.deleteAll()
    }
    override fun deletePersonalDocuments() {
        database.personalDocumentsQueries.deleteAll()
    }
    override fun deleteVisaEvidence() {
        database.visaEvidenceQueries.deleteAll()
    }
    override fun deleteVisas() {
        database.visasQueries.deleteAll()
    }
    override fun deleteEvidence() {
        database.evidenceQueries.deleteAll()
    }
    override fun deleteCrossings() {
        database.borderCrossingsQueries.deleteAll()
    }
    override fun deletePings() {
        database.locationPingsQueries.deleteAll()
    }
    override fun deleteChain() {
        database.pingChainQueries.deleteAll()
    }

    override fun insertCrossings(crossings: List<BorderCrossing>): List<Long> {
        if (crossings.isEmpty()) return emptyList()
        val queries = database.borderCrossingsQueries
        return crossings.map { crossing ->
            queries.insertCrossing(
                departure_at_utc_ms = crossing.departureAt.toEpochMilliseconds(),
                arrival_at_utc_ms = crossing.arrivalAt.toEpochMilliseconds(),
                from_country_code = crossing.fromCountryCode,
                to_country_code = crossing.toCountryCode,
                notes = crossing.notes,
                source = crossing.source.dbValue,
                created_at = crossing.createdAt.toEpochMilliseconds(),
                tz = crossing.tz,
                previous_entry_at_utc_ms = crossing.previousEntryAt?.toEpochMilliseconds(),
                previous_exit_at_utc_ms = crossing.previousExitAt?.toEpochMilliseconds(),
            )
            queries.lastInsertedId().executeAsOne()
        }
    }

    override fun insertStay(stay: CountryStay): Long =
        if (stay.exitAt == null) {
            stays.insertOpenStayInTransaction(
                countryCode = stay.countryCode,
                entryAt = stay.entryAt,
                source = stay.source,
                notes = stay.notes,
            )
        } else {
            stays.insertClosedStayInTransaction(
                countryCode = stay.countryCode,
                entryAt = stay.entryAt,
                exitAt = stay.exitAt,
                source = stay.source,
                notes = stay.notes,
            )
        }

    override fun insertEvidence(evidence: Evidence): Long {
        val queries = database.evidenceQueries
        queries.insertEvidence(
            type = evidence.type.dbValue,
            file_path = evidence.filePath,
            created_at = evidence.createdAt.toEpochMilliseconds(),
            latitude = evidence.latitude,
            longitude = evidence.longitude,
            geotag_country_code = evidence.geotagCountryCode,
            start_date_epoch_days = evidence.startDate?.toEpochDays(),
            end_date_epoch_days = evidence.endDate?.toEpochDays(),
            country_code = evidence.countryCode,
            crossing_id = evidence.crossingId,
        )
        return queries.lastInsertedId().executeAsOne()
    }

    override fun insertPings(pings: List<LocationPing>) {
        val queries = database.locationPingsQueries
        for (ping in pings) {
            queries.insertPing(
                timestamp = ping.timestamp.toEpochMilliseconds(),
                latitude = ping.latitude,
                longitude = ping.longitude,
                accuracy_meters = ping.accuracyMeters,
                country_code = ping.countryCode,
                source = ping.source.dbValue,
                is_mock = if (ping.isMock) 1L else 0L,
                tz = ping.tz,
            )
        }
    }

    override fun appendPingChain(days: List<SealedDay>) {
        val queries = database.pingChainQueries
        for (day in days) {
            queries.insertDay(
                day_epoch = day.dayEpoch,
                digest = day.digest,
                prev_hash = day.prevHash,
                chain_hash = day.chainHash,
                ping_count = day.pingCount.toLong(),
                sealed_at = day.sealedAt.toEpochMilliseconds(),
            )
        }
    }

    override fun insertVisa(visa: Visa): Long {
        val queries = database.visasQueries
        queries.insertVisa(
            country_code = visa.countryCode,
            type = visa.type.dbValue,
            scope = visa.scope.dbValue,
            document_number = visa.documentNumber,
            issued_at = visa.issuedAt?.toEpochMilliseconds(),
            valid_from = visa.validFrom.toEpochMilliseconds(),
            valid_until = visa.validUntil.toEpochMilliseconds(),
            max_stay_days = visa.maxStayDays?.toLong(),
            multi_entry = if (visa.multiEntry) 1L else 0L,
            notes = visa.notes,
            created_at = visa.createdAt.toEpochMilliseconds(),
        )
        return queries.lastInsertedId().executeAsOne()
    }

    override fun insertVisaEvidence(evidence: VisaEvidence): Long {
        val queries = database.visaEvidenceQueries
        queries.insertEvidence(
            visa_id = evidence.visaId,
            type = evidence.type.dbValue,
            file_path = evidence.filePath,
            created_at = evidence.createdAt.toEpochMilliseconds(),
        )
        return queries.lastInsertedId().executeAsOne()
    }

    override fun insertPersonalDocument(document: PersonalDocument): Long {
        val queries = database.personalDocumentsQueries
        queries.insertDocument(
            type = document.type.dbValue,
            country_code = document.countryCode,
            document_number = document.documentNumber,
            full_name = document.fullName,
            nationality = document.nationality,
            issued_at = document.issuedAt?.toEpochMilliseconds(),
            valid_until = document.validUntil?.toEpochMilliseconds(),
            notes = document.notes,
            created_at = document.createdAt.toEpochMilliseconds(),
        )
        return queries.lastInsertedId().executeAsOne()
    }

    override fun insertPersonalDocumentEvidence(evidence: PersonalDocumentEvidence): Long {
        val queries = database.personalDocumentEvidenceQueries
        queries.insertEvidence(
            document_id = evidence.documentId,
            type = evidence.type.dbValue,
            file_path = evidence.filePath,
            created_at = evidence.createdAt.toEpochMilliseconds(),
        )
        return queries.lastInsertedId().executeAsOne()
    }

    override fun insertPlannedTrip(trip: PlannedTrip): Long {
        val queries = database.plannedTripsQueries
        queries.insertTrip(
            country_code = trip.countryCode,
            start_date_epoch_days = trip.startDate.toEpochDays().toLong(),
            end_date_epoch_days = trip.endDate.toEpochDays().toLong(),
            status = trip.status.dbValue,
            notes = trip.notes,
            created_at = trip.createdAt.toEpochMilliseconds(),
        )
        return queries.lastInsertedId().executeAsOne()
    }

    override fun insertPlannedTripEvidence(evidence: PlannedTripEvidence): Long {
        val queries = database.plannedTripEvidenceQueries
        queries.insertEvidence(
            planned_trip_id = evidence.plannedTripId,
            type = evidence.type.dbValue,
            file_path = evidence.filePath,
            created_at = evidence.createdAt.toEpochMilliseconds(),
        )
        return queries.lastInsertedId().executeAsOne()
    }

    override fun countStays(): Long = stays.countInTransaction()
}
