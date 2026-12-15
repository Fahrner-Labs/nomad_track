package com.fahrnerlabs.nomadtrack.di

import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightBackupRestoreTransaction
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightBorderCrossingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightCountryStayRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightLocationPingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPersonalDocumentEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPingChainRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPlannedTripRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightVisaEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightVisaRepository
import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentEvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PingChainRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.StayChangeListener
import com.fahrnerlabs.nomadtrack.domain.repository.VisaEvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.AddManualStayUseCase
import com.fahrnerlabs.nomadtrack.domain.backup.BackupRestoreTransaction
import com.fahrnerlabs.nomadtrack.domain.backup.InspectBackup
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.integrity.SealPingChainUseCase
import com.fahrnerlabs.nomadtrack.domain.integrity.VerifyPingChainUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.ProcessNewPingsUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.ThinOldPingsUseCase
import kotlin.time.Clock
import org.koin.dsl.module

val repositoryModule = module {
    single<Clock> { Clock.System }
    single<BorderCrossingRepository> { SqlDelightBorderCrossingRepository(get()) }
    single<CountryStayRepository> {
        SqlDelightCountryStayRepository(
            get(),
            get(),
            stayChangeListener = get<StayChangeListener>(),
            clock = get(),
        )
    }
    single<LocationPingRepository> { SqlDelightLocationPingRepository(get()) }
    single<EvidenceRepository> { SqlDelightEvidenceRepository(get()) }
    single<VisaRepository> { SqlDelightVisaRepository(get(), clock = get()) }
    single<VisaEvidenceRepository> { SqlDelightVisaEvidenceRepository(get()) }
    single<PersonalDocumentRepository> { SqlDelightPersonalDocumentRepository(get(), clock = get()) }
    single<PersonalDocumentEvidenceRepository> { SqlDelightPersonalDocumentEvidenceRepository(get()) }
    single<PlannedTripRepository> { SqlDelightPlannedTripRepository(get(), clock = get()) }
    single { ProcessNewPingsUseCase(get(), get()) }
    single { ThinOldPingsUseCase(get()) }
    single<PingChainRepository> { SqlDelightPingChainRepository(get()) }
    single { SealPingChainUseCase(get(), get(), get()) }
    single { VerifyPingChainUseCase(get(), get(), get()) }
    single { ObserveCitizenships(get(), get()) }
    single { InspectBackup(get()) }
    single<BackupRestoreTransaction> { SqlDelightBackupRestoreTransaction(get(), clock = get()) }
    single { AddManualStayUseCase(get()) }
}
