package com.fahrnerlabs.nomadtrack.domain.backup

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

/**
 * Runs a whole restore as one database transaction: the wipe and every insert either
 * commit together or roll back to the previous data.
 */
interface BackupRestoreTransaction {
    suspend fun <T> run(block: BackupRestoreTransactionScope.() -> T): T
}

/**
 * Synchronous data operations available inside [BackupRestoreTransaction]. The block is
 * not suspending because SQLDelight transactions are synchronous; platform file work
 * (evidence extraction) happens through the restore's file-resolver callbacks.
 */
interface BackupRestoreTransactionScope {
    fun deletePlannedTripEvidence()
    fun deletePlannedTrips()
    fun deletePersonalDocumentEvidence()
    fun deletePersonalDocuments()
    fun deleteVisaEvidence()
    fun deleteVisas()
    fun deleteEvidence()
    fun deleteCrossings()
    fun deletePings()
    fun deleteChain()
    fun insertCrossings(crossings: List<BorderCrossing>): List<Long>
    fun insertStay(stay: CountryStay): Long
    fun insertEvidence(evidence: Evidence): Long
    fun insertPings(pings: List<LocationPing>)
    fun appendPingChain(days: List<SealedDay>)
    fun insertVisa(visa: Visa): Long
    fun insertVisaEvidence(evidence: VisaEvidence): Long
    fun insertPersonalDocument(document: PersonalDocument): Long
    fun insertPersonalDocumentEvidence(evidence: PersonalDocumentEvidence): Long
    fun insertPlannedTrip(trip: PlannedTrip): Long
    fun insertPlannedTripEvidence(evidence: PlannedTripEvidence): Long
    fun countStays(): Long
}
