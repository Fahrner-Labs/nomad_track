package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.deriveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.model.isExpired
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.computePeriodStats
import com.fahrnerlabs.nomadtrack.ui.model.PersonalDocumentUi
import com.fahrnerlabs.nomadtrack.ui.model.ProfileUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

class ProfileViewModel(
    repository: PersonalDocumentRepository,
    stayRepository: CountryStayRepository,
    userPreferences: UserPreferences,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    val state: StateFlow<ProfileUiState> = combine(
        repository.observeAll(),
        stayRepository.observeAll(),
        userPreferences.taxYearStartMonth,
    ) { docs, stays, taxYearStartMonth ->
        val now = clock.now()
        // Reuse the same pure period-stats calculation the Stats screen runs, so
        // the teaser numbers match exactly what the user sees after tapping in.
        val periodStats = computePeriodStats(
            stays = stays,
            taxYearStartMonth = taxYearStartMonth,
            now = now,
            todayZone = TimeZone.currentSystemDefault(),
        )
        ProfileUiState(
            documents = docs.map(::toUi),
            citizenships = deriveCitizenships(docs, now).sorted(),
            totalDaysTracked = periodStats.daysByCountry.values.sum(),
            countriesVisited = periodStats.daysByCountry.size,
            statsPeriod = periodStats.period,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = ProfileUiState(emptyList()),
        )

    private fun toUi(doc: PersonalDocument): PersonalDocumentUi {
        val now = clock.now()
        return PersonalDocumentUi(
            id = doc.id,
            type = doc.type,
            countryCode = doc.countryCode,
            countryName = CountryCatalog.nameFor(doc.countryCode),
            documentNumber = doc.documentNumber,
            fullName = doc.fullName,
            validUntilEpochMs = doc.validUntil?.toEpochMilliseconds(),
            daysRemaining = doc.daysRemaining(now),
            isExpired = doc.isExpired(now),
        )
    }

}
