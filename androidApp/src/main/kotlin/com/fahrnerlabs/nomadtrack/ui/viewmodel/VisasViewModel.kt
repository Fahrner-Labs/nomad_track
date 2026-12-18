package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.VisasDocumentsInput
import com.fahrnerlabs.nomadtrack.domain.usecase.buildVisasDocuments
import com.fahrnerlabs.nomadtrack.domain.usecase.selectVisasDocuments
import com.fahrnerlabs.nomadtrack.ui.model.VisasUiState
import com.fahrnerlabs.nomadtrack.ui.model.buildSchengenUi
import com.fahrnerlabs.nomadtrack.ui.model.buildVisasUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class VisasViewModel(
    visaRepository: VisaRepository,
    personalDocumentRepository: PersonalDocumentRepository,
    stayRepository: CountryStayRepository,
    plannedTripRepository: PlannedTripRepository,
    userPreferences: UserPreferences,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    val state: StateFlow<VisasUiState> = combine(
        visaRepository.observeAll(),
        personalDocumentRepository.observeAll(),
        stayRepository.observeAll(),
        plannedTripRepository.observeAll(),
        userPreferences.warningLeads,
    ) { visas, documents, stays, plannedTrips, thresholds ->
        val now = clock.now()
        val tz = TimeZone.currentSystemDefault()
        val today = now.toLocalDateTime(tz).date
        val currentStay = stays.firstOrNull { it.exitAt == null }
        val candidates = buildVisasDocuments(
            VisasDocumentsInput(
                today = today,
                now = now,
                currentStay = currentStay,
                visas = visas,
                personalDocuments = documents,
                plannedTrips = plannedTrips,
                thresholds = thresholds,
                tz = tz,
            ),
        )
        buildVisasUiState(
            selection = selectVisasDocuments(candidates),
            visas = visas,
            personalDocuments = documents,
            currentStay = currentStay,
        ).copy(
            schengen = buildSchengenUi(
                stays = stays,
                personalDocuments = documents,
                today = today,
                now = now,
                thresholds = thresholds,
            ),
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = VisasUiState(isLoading = true),
        )
}
