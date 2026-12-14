package com.fahrnerlabs.nomadtrack.ui.screens

/** The callbacks the profile screen raises. */
data class ProfileScreenActions(
    val onHomeCountryChange: (String?) -> Unit,
    val onTaxYearStartMonthChange: (Int) -> Unit,
    val onDocumentClick: (Long) -> Unit,
    val onAddDocumentClick: () -> Unit,
    val onStatsClick: () -> Unit,
    val onSettingsClick: () -> Unit,
    val onBack: () -> Unit,
)
