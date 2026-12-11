package com.fahrnerlabs.nomadtrack.ui.util

import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.weakdays_buckets
import com.fahrnerlabs.nomadtrack.ui.resources.weakdays_docs_count
import com.fahrnerlabs.nomadtrack.ui.resources.weakdays_no_docs
import com.fahrnerlabs.nomadtrack.ui.resources.weakdays_no_pings
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * "2/4 buckets · no docs" style subtitle for a weak/scored day — was
 * duplicated by the day-by-day evidence section and the WeakDays screen
 * (review §4.12). Localised at composition.
 */
@Composable
fun weakDaySubtitle(coverageBuckets: Int, docsCount: Int): String {
    val pings = if (coverageBuckets == 0) {
        stringResource(Res.string.weakdays_no_pings)
    } else {
        stringResource(Res.string.weakdays_buckets, coverageBuckets)
    }
    val docs = if (docsCount == 0) {
        stringResource(Res.string.weakdays_no_docs)
    } else {
        pluralStringResource(Res.plurals.weakdays_docs_count, docsCount, docsCount)
    }
    return "$pings · $docs"
}
