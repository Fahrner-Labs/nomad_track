package com.fahrnerlabs.nomadtrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.TripSimulation
import com.fahrnerlabs.nomadtrack.domain.usecase.simulateTrips
import com.fahrnerlabs.nomadtrack.notifications.TripVisaReminderTriggers
import com.fahrnerlabs.nomadtrack.ui.viewmodel.SUBSCRIPTION_TIMEOUT_MS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * The ephemeral what-if scratchpad (plan 9, phase 2 follow-up). Draft trips live
 * only in memory here; the projection runs over real stays + already-saved
 * planned trips + these drafts, so it answers "on top of everything I've
 * committed, what if I ALSO did this?". "Commit" persists the drafts as real
 * planned trips; until then nothing touches the database.
 */
class WhatIfViewModel(
    private val plannedTripRepository: PlannedTripRepository,
    stayRepository: CountryStayRepository,
    visaRepository: VisaRepository,
    observeCitizenships: ObserveCitizenships,
    userPreferences: UserPreferences,
    private val reminderTriggers: TripVisaReminderTriggers,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val drafts = MutableStateFlow<List<DraftTrip>>(emptyList())

    private val _committed = MutableStateFlow(false)
    val committed: StateFlow<Boolean> = _committed.asStateFlow()

    private data class Inputs(
        val stays: List<com.fahrnerlabs.nomadtrack.domain.model.CountryStay>,
        val saved: List<PlannedTrip>,
        val visas: List<com.fahrnerlabs.nomadtrack.domain.model.Visa>,
        val citizenships: Set<String>,
        val taxYearStartMonth: Int,
    )

    private val inputs = combine(
        stayRepository.observeAll(),
        plannedTripRepository.observeAll(),
        visaRepository.observeAll(),
        observeCitizenships(),
        userPreferences.taxYearStartMonth,
    ) { stays, saved, visas, citizenships, taxYearStartMonth ->
        Inputs(stays, saved, visas, citizenships, taxYearStartMonth)
    }

    val state: StateFlow<WhatIfUiState> = combine(drafts, inputs) { draftList, inp ->
        val now = clock.now()
        val today = now.toLocalDateTime(TimeZone.currentSystemDefault()).date
        // Drafts get synthetic negative ids so they never collide with the
        // saved trips' positive ids inside the simulation.
        val draftTrips = draftList.mapIndexed { i, d -> d.toPlannedTrip(id = -(i + 1L), now = now) }
        val simulation = simulateTrips(
            realStays = inp.stays,
            plannedTrips = inp.saved + draftTrips,
            visas = inp.visas,
            citizenships = inp.citizenships,
            today = today,
            taxYearStartMonth = inp.taxYearStartMonth,
            now = now,
        )
        WhatIfUiState(
            drafts = draftList,
            savedCount = inp.saved.size,
            simulation = simulation.takeUnless { it.isEmpty },
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = WhatIfUiState(),
        )

    fun addDraft(countryCode: String, startDate: LocalDate, endDate: LocalDate) {
        drafts.value = drafts.value + DraftTrip(countryCode, startDate, endDate)
    }

    fun removeDraft(index: Int) {
        drafts.value = drafts.value.filterIndexed { i, _ -> i != index }
    }

    /** Persist every draft as a real planned trip, then re-arm visa reminders. */
    fun commit() {
        val toSave = drafts.value
        if (toSave.isEmpty()) return
        viewModelScope.launch {
            toSave.forEach { d ->
                plannedTripRepository.insert(
                    countryCode = d.countryCode,
                    startDate = d.startDate,
                    endDate = d.endDate,
                    status = PlannedTripStatus.TENTATIVE,
                    notes = null,
                )
            }
            reminderTriggers.onForeground() // scan the newly-committed trips
            _committed.value = true
        }
    }
}

data class DraftTrip(
    val countryCode: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
) {
    fun toPlannedTrip(id: Long, now: kotlin.time.Instant): PlannedTrip = PlannedTrip(
        id = id,
        countryCode = countryCode,
        startDate = startDate,
        endDate = endDate,
        status = PlannedTripStatus.TENTATIVE,
        notes = null,
        createdAt = now,
    )
}

data class WhatIfUiState(
    val drafts: List<DraftTrip> = emptyList(),
    val savedCount: Int = 0,
    val simulation: TripSimulation? = null,
)
