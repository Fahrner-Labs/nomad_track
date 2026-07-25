package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.deriveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.model.isExpired
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.ui.model.PersonalDocumentUi
import com.fahrnerlabs.nomadtrack.ui.model.ProfileUiState
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock

class ProfileViewModel(
    repository: PersonalDocumentRepository,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    val state: StateFlow<ProfileUiState> = repository.observeAll()
        .map { docs ->
            ProfileUiState(
                documents = docs.map(::toUi),
                citizenships = deriveCitizenships(docs, clock.now()).sorted(),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = ProfileUiState(emptyList()),
        )

    private fun toUi(doc: PersonalDocument): PersonalDocumentUi {
        val now = clock.now()
        return PersonalDocumentUi(
            id = doc.id,
            typeLabel = doc.type.displayLabel(),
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
