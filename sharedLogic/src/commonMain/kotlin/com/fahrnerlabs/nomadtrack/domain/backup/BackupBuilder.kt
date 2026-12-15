package com.fahrnerlabs.nomadtrack.domain.backup

import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PingChainRepository
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentEvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaEvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import kotlin.time.Clock
import kotlin.time.Instant

class BackupBuilder(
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
    private val clock: Clock = Clock.System,
) {
    suspend fun build(now: Instant = clock.now(), settings: BackupSettings? = null): BackupManifest {
        val stays = stayRepository.getAll().map {
            BackupStay(
                id = it.id,
                countryCode = it.countryCode,
                entryAtEpochMs = it.entryAt.toEpochMilliseconds(),
                exitAtEpochMs = it.exitAt?.toEpochMilliseconds(),
                entryLat = it.entryLat,
                entryLng = it.entryLng,
                exitLat = it.exitLat,
                exitLng = it.exitLng,
                confidence = it.confidence.dbValue,
                notes = it.notes,
                source = it.source.dbValue,
            )
        }
        val evidence = evidenceRepository.getAll().map {
            BackupEvidence(
                id = it.id,
                type = it.type.dbValue,
                filePath = it.filePath,
                createdAtEpochMs = it.createdAt.toEpochMilliseconds(),
                latitude = it.latitude,
                longitude = it.longitude,
                geotagCountryCode = it.geotagCountryCode,
                startDateEpochDays = it.startDate?.toEpochDays(),
                endDateEpochDays = it.endDate?.toEpochDays(),
                countryCode = it.countryCode,
                crossingId = it.crossingId,
            )
        }
        // Ascending id order so restore's fresh AUTOINCREMENT ids preserve the relative
        // order of equal-timestamp pings that canonical selection tie-breaks by id.
        val pings = pingRepository.getAll().sortedBy { it.id }.map {
            BackupPing(
                id = it.id,
                timestampEpochMs = it.timestamp.toEpochMilliseconds(),
                latitude = it.latitude,
                longitude = it.longitude,
                accuracyMeters = it.accuracyMeters,
                countryCode = it.countryCode,
                source = it.source.dbValue,
                isMock = it.isMock,
                tz = it.tz,
            )
        }
        val visas = visaRepository.getAll().map {
            BackupVisa(
                id = it.id,
                countryCode = it.countryCode,
                type = it.type.dbValue,
                scope = it.scope.dbValue,
                documentNumber = it.documentNumber,
                issuedAtEpochMs = it.issuedAt?.toEpochMilliseconds(),
                validFromEpochMs = it.validFrom.toEpochMilliseconds(),
                validUntilEpochMs = it.validUntil.toEpochMilliseconds(),
                maxStayDays = it.maxStayDays,
                multiEntry = it.multiEntry,
                notes = it.notes,
                createdAtEpochMs = it.createdAt.toEpochMilliseconds(),
            )
        }
        val visaEvidence = visaEvidenceRepository.getAll().map {
            BackupVisaEvidence(
                id = it.id,
                visaId = it.visaId,
                type = it.type.dbValue,
                filePath = it.filePath,
                createdAtEpochMs = it.createdAt.toEpochMilliseconds(),
            )
        }
        val personalDocuments = personalDocumentRepository.getAll().map {
            BackupPersonalDocument(
                id = it.id,
                type = it.type.dbValue,
                countryCode = it.countryCode,
                documentNumber = it.documentNumber,
                fullName = it.fullName,
                nationality = it.nationality,
                issuedAtEpochMs = it.issuedAt?.toEpochMilliseconds(),
                validUntilEpochMs = it.validUntil?.toEpochMilliseconds(),
                notes = it.notes,
                createdAtEpochMs = it.createdAt.toEpochMilliseconds(),
            )
        }
        val personalDocumentEvidence = personalDocumentEvidenceRepository.getAll().map {
            BackupPersonalDocumentEvidence(
                id = it.id,
                documentId = it.documentId,
                type = it.type.dbValue,
                filePath = it.filePath,
                createdAtEpochMs = it.createdAt.toEpochMilliseconds(),
            )
        }
        // v4: crossings are the source of truth stays derive from — they carry
        // the transit spans, notes, and the anchors for crossing evidence. The
        // stays section above remains for readability; restore ignores it on v4+.
        val crossings = crossingsRepository.getAll().map {
            BackupCrossing(
                id = it.id,
                departureAtEpochMs = it.departureAt.toEpochMilliseconds(),
                arrivalAtEpochMs = it.arrivalAt.toEpochMilliseconds(),
                fromCountryCode = it.fromCountryCode,
                toCountryCode = it.toCountryCode,
                notes = it.notes,
                source = it.source.dbValue,
                createdAtEpochMs = it.createdAt.toEpochMilliseconds(),
                tz = it.tz,
                previousEntryAtEpochMs = it.previousEntryAt?.toEpochMilliseconds(),
                previousExitAtEpochMs = it.previousExitAt?.toEpochMilliseconds(),
            )
        }
        val plannedTrips = plannedTripRepository.getAll().map {
            BackupPlannedTrip(
                id = it.id,
                countryCode = it.countryCode,
                startDateEpochDays = it.startDate.toEpochDays().toLong(),
                endDateEpochDays = it.endDate.toEpochDays().toLong(),
                status = it.status.dbValue,
                notes = it.notes,
                createdAtEpochMs = it.createdAt.toEpochMilliseconds(),
            )
        }
        val plannedTripEvidence = plannedTripRepository.getAllEvidence().map {
            BackupPlannedTripEvidence(
                id = it.id,
                plannedTripId = it.plannedTripId,
                type = it.type.dbValue,
                filePath = it.filePath,
                createdAtEpochMs = it.createdAt.toEpochMilliseconds(),
            )
        }
        return BackupManifest(
            exportedAtEpochMs = now.toEpochMilliseconds(),
            stays = stays,
            evidence = evidence,
            pings = pings,
            visas = visas,
            visaEvidence = visaEvidence,
            personalDocuments = personalDocuments,
            personalDocumentEvidence = personalDocumentEvidence,
            crossings = crossings,
            pingChain = chainRepository.getAll().map { sealed ->
                BackupSealedDay(
                    dayEpoch = sealed.dayEpoch,
                    digest = sealed.digest,
                    prevHash = sealed.prevHash,
                    chainHash = sealed.chainHash,
                    pingCount = sealed.pingCount,
                    sealedAtEpochMs = sealed.sealedAt.toEpochMilliseconds(),
                )
            },
            plannedTrips = plannedTrips,
            plannedTripEvidence = plannedTripEvidence,
            settings = settings,
        )
    }
}
