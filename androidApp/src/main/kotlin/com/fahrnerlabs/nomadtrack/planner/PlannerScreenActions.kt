package com.fahrnerlabs.nomadtrack.planner

data class PlannerScreenActions(
    val onAddTrip: () -> Unit,
    val onTripClick: (Long) -> Unit,
    val onWhatIfClick: () -> Unit,
    val onVisaClick: (Long) -> Unit,
    val onProfileClick: () -> Unit,
    val onSettingsClick: () -> Unit,
)
