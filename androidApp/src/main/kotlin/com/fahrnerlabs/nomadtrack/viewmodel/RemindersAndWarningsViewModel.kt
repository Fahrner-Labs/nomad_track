package com.fahrnerlabs.nomadtrack.viewmodel

import androidx.lifecycle.ViewModel
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.WarningLeadKind
import kotlinx.coroutines.flow.StateFlow

class RemindersAndWarningsViewModel(
    private val userPreferences: UserPreferences,
) : ViewModel() {

    val warningLeads: StateFlow<StatusThresholds> = userPreferences.warningLeads
    val documentRemindersEnabled: StateFlow<Boolean> = userPreferences.documentRemindersEnabled
    val visaRemindersEnabled: StateFlow<Boolean> = userPreferences.visaRemindersEnabled
    val tripVisaRemindersEnabled: StateFlow<Boolean> = userPreferences.tripVisaRemindersEnabled
    val limitRemindersEnabled: StateFlow<Boolean> = userPreferences.limitRemindersEnabled

    fun setWarningLead(kind: WarningLeadKind, value: Int) =
        userPreferences.setWarningLead(kind, value)

    fun resetWarningLeads() = userPreferences.resetWarningLeads()

    fun setDocumentRemindersEnabled(enabled: Boolean) =
        userPreferences.setDocumentRemindersEnabled(enabled)

    fun setVisaRemindersEnabled(enabled: Boolean) =
        userPreferences.setVisaRemindersEnabled(enabled)

    fun setTripVisaRemindersEnabled(enabled: Boolean) =
        userPreferences.setTripVisaRemindersEnabled(enabled)

    fun setLimitRemindersEnabled(enabled: Boolean) =
        userPreferences.setLimitRemindersEnabled(enabled)
}
