package com.fahrnerlabs.nomadtrack.export

import com.fahrnerlabs.nomadtrack.domain.integrity.VerifyPingChainUseCase
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository

/** The sources the PDF report reads, grouped to keep the controller's constructor small. */
class PdfExportDataSources(
    val stayRepository: CountryStayRepository,
    val crossingsRepository: BorderCrossingRepository,
    val observeCitizenships: ObserveCitizenships,
    val pingRepository: LocationPingRepository,
    val evidenceRepository: EvidenceRepository,
    val verifyPingChain: VerifyPingChainUseCase,
)
