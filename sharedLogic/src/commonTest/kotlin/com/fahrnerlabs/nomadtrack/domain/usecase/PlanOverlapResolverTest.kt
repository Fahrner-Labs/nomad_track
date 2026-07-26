package com.fahrnerlabs.nomadtrack.domain.usecase

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlanOverlapResolverTest {

    private fun seg(key: Long, country: String, start: String, end: String) =
        PlanSegment(key, country, LocalDate.parse(start), LocalDate.parse(end))

    @Test
    fun nonOverlappingSegmentsAreUntouched() {
        val a = seg(1, "ES", "2026-09-01", "2026-09-10")
        val b = seg(2, "FR", "2026-10-01", "2026-10-10")
        val result = resolveAgainst(listOf(a, b), edited = a)
        assertTrue(result.changes.isEmpty())
        assertEquals(listOf(a, b), result.segments)
    }

    @Test
    fun editedFullyCoversNeighbourRemovesIt() {
        val edited = seg(1, "ES", "2026-09-01", "2026-09-30")
        val swallowed = seg(2, "FR", "2026-09-10", "2026-09-15")
        val result = resolveAgainst(listOf(edited, swallowed), edited = edited)
        assertEquals(listOf(SegmentChange.Removed(2)), result.changes)
        assertEquals(listOf(edited), result.segments)
    }

    @Test
    fun overlapOnNeighbourTailShrinksItsEnd() {
        // Neighbour B: Sep 1–15. Edited A: Sep 10–20. B should end Sep 9.
        val neighbour = seg(2, "FR", "2026-09-01", "2026-09-15")
        val edited = seg(1, "ES", "2026-09-10", "2026-09-20")
        val result = resolveAgainst(listOf(neighbour, edited), edited = edited)
        assertEquals(
            listOf(SegmentChange.Shrunk(2, LocalDate.parse("2026-09-01"), LocalDate.parse("2026-09-09"))),
            result.changes,
        )
        val b = result.segments.first { it.key == 2L }
        assertEquals(LocalDate.parse("2026-09-09"), b.end)
    }

    @Test
    fun overlapOnNeighbourHeadShrinksItsStart() {
        // Neighbour B: Sep 15–30. Edited A: Sep 10–20. B should start Sep 21.
        val neighbour = seg(2, "FR", "2026-09-15", "2026-09-30")
        val edited = seg(1, "ES", "2026-09-10", "2026-09-20")
        val result = resolveAgainst(listOf(neighbour, edited), edited = edited)
        assertEquals(
            listOf(SegmentChange.Shrunk(2, LocalDate.parse("2026-09-21"), LocalDate.parse("2026-09-30"))),
            result.changes,
        )
        val b = result.segments.first { it.key == 2L }
        assertEquals(LocalDate.parse("2026-09-21"), b.start)
    }

    @Test
    fun editInsideNeighbourSplitsItIntoTwo() {
        // Neighbour B: Sep 1–30. Edited A: Sep 10–15. → B 1–9, new tail 16–30.
        val neighbour = seg(2, "FR", "2026-09-01", "2026-09-30")
        val edited = seg(1, "ES", "2026-09-10", "2026-09-15")
        val result = resolveAgainst(listOf(neighbour, edited), edited = edited)
        val split = result.changes.single() as SegmentChange.Split
        assertEquals(2, split.key)
        assertEquals(LocalDate.parse("2026-09-09"), split.firstEnd)
        assertEquals(LocalDate.parse("2026-09-16"), split.secondStart)

        val head = result.segments.first { it.key == 2L }
        assertEquals(LocalDate.parse("2026-09-01") to LocalDate.parse("2026-09-09"), head.start to head.end)
        val tail = result.segments.first { it.key == PlanSegment.NEW_KEY }
        assertEquals("FR", tail.countryCode)
        assertEquals(LocalDate.parse("2026-09-16") to LocalDate.parse("2026-09-30"), tail.start to tail.end)
        // Three segments now: edited + head + tail.
        assertEquals(3, result.segments.size)
    }

    @Test
    fun multipleNeighboursEachYield() {
        val before = seg(2, "FR", "2026-09-01", "2026-09-12")
        val swallowed = seg(3, "IT", "2026-09-14", "2026-09-16")
        val after = seg(4, "PT", "2026-09-18", "2026-09-30")
        val edited = seg(1, "ES", "2026-09-10", "2026-09-20")
        val result = resolveAgainst(listOf(before, swallowed, after, edited), edited = edited)
        assertTrue(result.changes.any { it is SegmentChange.Shrunk && it.key == 2L })
        assertTrue(result.changes.any { it is SegmentChange.Removed && it.key == 3L })
        assertTrue(result.changes.any { it is SegmentChange.Shrunk && it.key == 4L })
        // The edited segment survives unchanged.
        assertEquals(edited, result.segments.first { it.key == 1L })
    }
}
