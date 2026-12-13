package com.fahrnerlabs.nomadtrack.ui.viewmodel

import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository

/** The repositories Country Detail reads, grouped to keep its constructor small. */
class CountryDetailDataSources(
    val stayRepository: CountryStayRepository,
    val evidenceRepository: EvidenceRepository,
    val pingRepository: LocationPingRepository,
)
