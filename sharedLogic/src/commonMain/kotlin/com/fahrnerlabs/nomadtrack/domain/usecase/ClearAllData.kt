package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentEvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PingChainRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaEvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository

/**
 * Erases every user record from the database — the DB half of "delete all data"
 * (Settings → Data). Evidence *files* on disk are wiped separately by the
 * platform's EvidenceFileStore, since the domain layer can't touch them.
 *
 * Clear order mirrors [com.fahrnerlabs.nomadtrack.domain.backup.BackupRestorer]:
 * child/evidence tables before their parents, crossings after the derived stays.
 */
class ClearAllData(
    private val stayRepository: CountryStayRepository,
    private val evidenceRepository: EvidenceRepository,
    private val pingRepository: LocationPingRepository,
    private val visaRepository: VisaRepository,
    private val visaEvidenceRepository: VisaEvidenceRepository,
    private val personalDocumentRepository: PersonalDocumentRepository,
    private val personalDocumentEvidenceRepository: PersonalDocumentEvidenceRepository,
    private val crossingsRepository: BorderCrossingRepository,
    private val chainRepository: PingChainRepository,
    private val plannedTripRepository: PlannedTripRepository,
) {
    suspend operator fun invoke() {
        plannedTripRepository.deleteAllEvidence()
        plannedTripRepository.deleteAll()
        personalDocumentEvidenceRepository.deleteAll()
        personalDocumentRepository.deleteAll()
        visaEvidenceRepository.deleteAll()
        visaRepository.deleteAll()
        evidenceRepository.deleteAll()
        stayRepository.deleteAll()
        crossingsRepository.deleteAll()
        pingRepository.deleteAll()
        chainRepository.deleteAll()
    }
}
