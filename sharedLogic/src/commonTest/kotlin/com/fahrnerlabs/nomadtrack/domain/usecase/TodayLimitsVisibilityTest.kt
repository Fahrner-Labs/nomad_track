package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Instant

class TodayLimitsVisibilityTest {

    private val today = LocalDate(2026, 12, 14)
    private val now = Instant.parse("2026-12-14T12:00:00Z")

    @Test
    fun `show on Today switches hide the 183-day and Schengen candidates`() {
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = CountryStay(
                    id = 1,
                    countryCode = "DE",
                    entryAt = LocalDate.parse("2026-12-01").atStartOfDayIn(kotlinx.datetime.TimeZone.UTC),
                    exitAt = null,
                    entryLat = null,
                    entryLng = null,
                    exitLat = null,
                    exitLng = null,
                    confidence = StayConfidence.HIGH,
                    notes = null,
                ),
                daysInCurrentCountry = 150,
                schengenDays = 78,
                recordedDays = 30,
                schengenApplies = true,
                visas = emptyList(),
                personalDocuments = emptyList(),
                show183DayOnToday = false,
                showSchengenOnToday = false,
            ),
        )
        assertTrue(candidates.isEmpty())
    }
}
