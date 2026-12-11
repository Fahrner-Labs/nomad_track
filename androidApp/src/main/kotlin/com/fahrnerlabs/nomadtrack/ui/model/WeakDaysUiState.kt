package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable

@Immutable
data class WeakDaysUiState(
    val entries: List<WeakDayUi>,
    val lookbackDays: Int,
)

@Immutable
data class WeakDayUi(
    val stayId: Long,
    val date: String,
    val countryCode: String,
    val countryName: String,
    val coverageBuckets: Int,
    val pingCount: Int,
    val docsCount: Int,
)
