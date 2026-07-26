package com.fahrnerlabs.nomadtrack.domain.usecase

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Resolves date overlaps in the what-if working copy (plan 9, editable planner).
 * The trip the user is editing is authoritative; every *other* segment yields —
 * because the edited trip can be adjusted right there in the editor, while the
 * neighbours can't. Two planned segments can never share a day (you're in one
 * place at a time), so any date overlap is resolved regardless of country.
 *
 * Pure and order-independent; [resolveAgainst] returns both the new working set
 * and a change list so the UI can show a before/after preview before committing.
 */
data class PlanSegment(
    /** Stable working-copy key. Saved trips carry their real id; new drafts get
     *  a synthetic (negative) key. A split spawns a segment with [NEW_KEY]. */
    val key: Long,
    val countryCode: String,
    val start: LocalDate,
    val end: LocalDate,
) {
    init {
        require(start <= end) { "segment start must be on or before end" }
    }

    companion object {
        /** A segment produced by a split (has no saved identity yet). */
        const val NEW_KEY = 0L
    }
}

sealed interface SegmentChange {
    val key: Long

    /** The neighbour was fully covered by the edited trip and dropped. */
    data class Removed(override val key: Long) : SegmentChange

    /** The neighbour's dates were pulled back to the free side of the edit. */
    data class Shrunk(override val key: Long, val newStart: LocalDate, val newEnd: LocalDate) :
        SegmentChange

    /** The edit carved a hole: the neighbour keeps [firstEnd] and a new tail
     *  segment covers [secondStart]..[originalEnd]. */
    data class Split(
        override val key: Long,
        val firstEnd: LocalDate,
        val secondStart: LocalDate,
        val originalEnd: LocalDate,
    ) : SegmentChange
}

data class ResolveResult(
    /** The full working set after resolution — [edited] unchanged, neighbours
     *  yielded, any split tails appended with [PlanSegment.NEW_KEY]. */
    val segments: List<PlanSegment>,
    /** What happened, keyed by the affected neighbour, for the preview. */
    val changes: List<SegmentChange>,
)

/**
 * [working] is the current working set INCLUDING [edited] (matched by key).
 * Returns the resolved set with [edited]'s dates authoritative.
 */
fun resolveAgainst(working: List<PlanSegment>, edited: PlanSegment): ResolveResult {
    val out = mutableListOf<PlanSegment>()
    val changes = mutableListOf<SegmentChange>()
    val splitTails = mutableListOf<PlanSegment>()

    for (seg in working) {
        if (seg.key == edited.key) {
            out += edited // authoritative; keep as-is
            continue
        }
        if (!overlaps(seg, edited)) {
            out += seg
            continue
        }
        when {
            // Edited fully covers this neighbour → drop it.
            edited.start <= seg.start && edited.end >= seg.end -> {
                changes += SegmentChange.Removed(seg.key)
            }
            // Neighbour straddles the edit → split into head + tail.
            seg.start < edited.start && seg.end > edited.end -> {
                val firstEnd = edited.start.minus(1, DateTimeUnit.DAY)
                val secondStart = edited.end.plus(1, DateTimeUnit.DAY)
                out += seg.copy(end = firstEnd)
                splitTails += PlanSegment(PlanSegment.NEW_KEY, seg.countryCode, secondStart, seg.end)
                changes += SegmentChange.Split(seg.key, firstEnd, secondStart, seg.end)
            }
            // Overlap on the neighbour's tail → shrink its end before the edit.
            seg.start < edited.start -> {
                val newEnd = edited.start.minus(1, DateTimeUnit.DAY)
                out += seg.copy(end = newEnd)
                changes += SegmentChange.Shrunk(seg.key, seg.start, newEnd)
            }
            // Overlap on the neighbour's head → shrink its start after the edit.
            else -> {
                val newStart = edited.end.plus(1, DateTimeUnit.DAY)
                out += seg.copy(start = newStart)
                changes += SegmentChange.Shrunk(seg.key, newStart, seg.end)
            }
        }
    }
    return ResolveResult(segments = out + splitTails, changes = changes)
}

private fun overlaps(a: PlanSegment, b: PlanSegment): Boolean =
    a.start <= b.end && a.end >= b.start
