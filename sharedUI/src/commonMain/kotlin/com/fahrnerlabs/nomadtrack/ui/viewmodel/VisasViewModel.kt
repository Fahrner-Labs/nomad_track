package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.ui.model.VisaUi
import com.fahrnerlabs.nomadtrack.ui.model.VisasUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock

private const val MS_PER_DAY = 86_400_000L

class VisasViewModel(
    visaRepository: VisaRepository,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    val state: StateFlow<VisasUiState> = visaRepository.observeAll()
        .map { visas ->
            VisasUiState(visas = visas.map(::toUi))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = VisasUiState(emptyList()),
        )

    private fun toUi(visa: Visa): VisaUi {
        val nowMs = clock.now().toEpochMilliseconds()
        val validUntilMs = visa.validUntil.toEpochMilliseconds()
        val daysRemaining = ((validUntilMs - nowMs) / MS_PER_DAY).toInt()
        return VisaUi(
            id = visa.id,
            countryCode = visa.countryCode,
            countryName = CountryCatalog.nameFor(visa.countryCode),
            typeLabel = visa.type.displayLabel(),
            validFromEpochMs = visa.validFrom.toEpochMilliseconds(),
            validUntilEpochMs = validUntilMs,
            daysRemaining = daysRemaining.coerceAtLeast(0),
            isExpired = nowMs > validUntilMs,
            multiEntry = visa.multiEntry,
            maxStayDays = visa.maxStayDays,
        )
    }

    private fun VisaType.displayLabel(): String = when (this) {
        VisaType.TOURIST -> "Tourist"
        VisaType.BUSINESS -> "Business"
        VisaType.STUDENT -> "Student"
        VisaType.WORK -> "Work"
        VisaType.RESIDENCE -> "Residence"
        VisaType.TRANSIT -> "Transit"
        VisaType.NO_VISA_REQUIRED -> "No visa needed"
        VisaType.OTHER -> "Other"
    }

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}
