package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable

@Immutable
data class StaysUiState(
    val stays: List<RecentStayUi>,
    val coveredDayMillisUtc: Set<Long> = emptySet(),
)
