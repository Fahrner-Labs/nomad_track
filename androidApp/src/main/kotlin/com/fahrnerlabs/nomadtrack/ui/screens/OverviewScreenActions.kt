package com.fahrnerlabs.nomadtrack.ui.screens

import kotlin.time.Instant

/** The callbacks the overview screen raises. */
data class OverviewScreenActions(
    val onSeeAllStaysClick: () -> Unit,
    val on183DayCardClick: () -> Unit,
    val onSchengenCardClick: () -> Unit,
    val onStayClick: (Long) -> Unit,
    val onCountryClick: (countryCode: String) -> Unit,
    val onAddVisaClick: (countryCode: String) -> Unit,
    val onBackupStatusClick: () -> Unit,
    val onWeakDaysClick: () -> Unit,
    val onVisaExpiryClick: (visaId: Long) -> Unit,
    val onPersonalDocumentClick: (Long) -> Unit,
    val onProfileClick: () -> Unit,
    val onSettingsClick: () -> Unit,
    val onCheckTrackingClick: () -> Unit,
    val onAddStay: (
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        notes: String?,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
    val onSetupTrackingClick: () -> Unit = {},
)
