package com.fahrnerlabs.nomadtrack.ui.util

import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.R
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

/**
 * "2/4 buckets · no docs" style subtitle for a weak/scored day — shared by
 * the day-by-day evidence section and the stay row's weak-days line
 * (review §4.12). Localised at composition.
 */
@Composable
fun weakDaySubtitle(coverageBuckets: Int, docsCount: Int): String {
    val pings = if (coverageBuckets == 0) {
        stringResource(R.string.weakdays_no_pings)
    } else {
        stringResource(R.string.weakdays_buckets, coverageBuckets)
    }
    val docs = if (docsCount == 0) {
        stringResource(R.string.weakdays_no_docs)
    } else {
        pluralStringResource(R.plurals.weakdays_docs_count, docsCount, docsCount)
    }
    return "$pings · $docs"
}
