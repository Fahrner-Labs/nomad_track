package com.fahrnerlabs.nomadtrack.ui.model

import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.WeakDayEntry
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StaysUiStateTest {

    @Test
    fun `weak days group per stay with the count and the date range`() {
        val entries = listOf(
            weakDay(stayId = 2, date = "2026-11-12"),
            weakDay(stayId = 1, date = "2026-11-04"),
            weakDay(stayId = 2, date = "2026-11-14"),
            weakDay(stayId = 2, date = "2026-11-13"),
        )

        val grouped = weakDaysByStay(entries)

        assertEquals(
            StayWeakDaysUi(
                count = 3,
                firstDate = LocalDate(2026, 11, 12),
                lastDate = LocalDate(2026, 11, 14),
            ),
            grouped.getValue(2),
        )
        assertEquals(
            StayWeakDaysUi(
                count = 1,
                firstDate = LocalDate(2026, 11, 4),
                lastDate = LocalDate(2026, 11, 4),
            ),
            grouped.getValue(1),
        )
    }

    @Test
    fun `no weak days leaves the map empty`() {
        assertEquals(emptyMap<Long, StayWeakDaysUi>(), weakDaysByStay(emptyList()))
    }

    private fun weakDay(stayId: Long, date: String) = WeakDayEntry(
        date = LocalDate.parse(date),
        stayId = stayId,
        countryCode = "PT",
        score = 0.2,
        band = StayConfidence.LOW,
        pingFactor = 0.5,
        docFactor = 0.0,
        pingCount = 1,
        coverageBuckets = 1,
        evidenceTypes = emptySet<EvidenceType>(),
    )
}
