package com.fahrnerlabs.nomadtrack.ui.model

import androidx.compose.runtime.Immutable
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.WeakDayEntry
import com.fahrnerlabs.nomadtrack.domain.usecase.inclusiveStayDays
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

@Immutable
data class StaysUiState(
    val stays: List<RecentStayUi>,
    val coveredDayMillisUtc: Set<Long> = emptySet(),
    val weakDaysByStay: Map<Long, StayWeakDaysUi> = emptyMap(),
    val isLoading: Boolean = false,
)

@Immutable
data class StayWeakDaysUi(
    val count: Int,
    val firstDate: LocalDate,
    val lastDate: LocalDate,
)

/** Groups the weak days of one lookback window into the line each stay row shows. */
fun weakDaysByStay(entries: List<WeakDayEntry>): Map<Long, StayWeakDaysUi> =
    entries.groupBy { it.stayId }.mapValues { (_, days) ->
        val dates = days.map { it.date }
        StayWeakDaysUi(
            count = days.size,
            firstDate = dates.min(),
            lastDate = dates.max(),
        )
    }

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
