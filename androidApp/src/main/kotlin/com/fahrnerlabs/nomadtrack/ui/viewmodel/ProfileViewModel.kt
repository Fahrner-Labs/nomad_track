package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.ui.model.ProfileUiState
import com.fahrnerlabs.nomadtrack.ui.model.buildProfileUiState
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
    crossingsRepository: BorderCrossingRepository,
    userPreferences: UserPreferences,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    val state: StateFlow<ProfileUiState> = combine(
        repository.observeAll(),
        crossingsRepository.observeAll(),
        userPreferences.taxYearStartMonth,
    ) { docs, crossings, taxYearStartMonth ->
        buildProfileUiState(
            documents = docs,
            crossings = crossings,
            taxYearStartMonth = taxYearStartMonth,
            now = clock.now(),
            todayZone = TimeZone.currentSystemDefault(),
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = ProfileUiState(emptyList(), isLoading = true),
        )
}
