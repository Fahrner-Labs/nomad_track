package com.fahrnerlabs.nomadtrack.ui.model

import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import androidx.compose.runtime.Immutable

@Immutable
data class VisasUiState(
    val visas: List<VisaUi>,
)

@Immutable
data class VisaUi(
    val id: Long,
    val countryCode: String,
    val countryName: String,
    val type: VisaType,
    val isSchengenScope: Boolean,
    val validFromEpochMs: Long,
    val validUntilEpochMs: Long,
    val daysRemaining: Int,
    val isExpired: Boolean,
    val multiEntry: Boolean,
    val maxStayDays: Int?,
)
