package com.fahrnerlabs.nomadtrack.ui.util

/**
 * "2/4 buckets · no docs" style subtitle for a weak/scored day — was
 * duplicated by the day-by-day evidence section and the WeakDays screen
 * (review §4.12).
 */
fun weakDaySubtitle(coverageBuckets: Int, docsCount: Int): String {
    val pings = if (coverageBuckets == 0) "no pings" else "$coverageBuckets/4 buckets"
    val docs = if (docsCount == 0) "no docs" else "$docsCount doc" + (if (docsCount == 1) "" else "s")
    return "$pings · $docs"
}
