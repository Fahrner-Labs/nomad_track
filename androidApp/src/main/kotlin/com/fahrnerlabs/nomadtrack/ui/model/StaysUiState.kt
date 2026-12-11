package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.usecase.inclusiveStayDays
import kotlin.time.Instant

@Immutable
data class StaysUiState(
    val stays: List<RecentStayUi>,
    val coveredDayMillisUtc: Set<Long> = emptySet(),
)

/** The one CountryStay → list-row mapping — was constructed byte-identically in three ViewModels (review §4.13). */
fun CountryStay.toRecentStayUi(now: Instant): RecentStayUi = RecentStayUi(
    id = id,
    countryCode = countryCode,
    countryName = CountryCatalog.nameFor(countryCode),
    entryEpochMs = entryAt.toEpochMilliseconds(),
    exitEpochMs = exitAt?.toEpochMilliseconds(),
    durationDays = inclusiveStayDays(this, now),
    confidence = confidence,
)
