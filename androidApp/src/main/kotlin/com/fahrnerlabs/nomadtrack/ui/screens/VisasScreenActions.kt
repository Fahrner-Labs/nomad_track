package com.fahrnerlabs.nomadtrack.ui.screens

/** The callbacks the visas screen raises. */
data class VisasScreenActions(
    val onVisaClick: (Long) -> Unit,
    val onPersonalDocumentClick: (Long) -> Unit,
    val onAddVisaClick: () -> Unit,
    val onProfileClick: () -> Unit,
    val onSettingsClick: () -> Unit,
)
