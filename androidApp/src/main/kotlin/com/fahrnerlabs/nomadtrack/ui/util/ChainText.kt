package com.fahrnerlabs.nomadtrack.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainSegment

/** One line of a chain verdict, per verified range or broken day/range. */
@Composable
fun chainSegmentText(segment: ChainSegment): String = when (segment) {
    is ChainSegment.Verified -> {
        val from = formatFullDate(segment.fromDay)
        if (segment.fromDay == segment.toDay) {
            stringResource(R.string.chain_verified_day, from, segment.headHash.take(12))
        } else {
            stringResource(
                R.string.chain_verified_range,
                from,
                formatFullDate(segment.toDay),
                segment.headHash.take(12),
            )
        }
    }
    is ChainSegment.Broken -> {
        val from = formatFullDate(segment.fromDay)
        if (segment.fromDay == segment.toDay) {
            stringResource(R.string.chain_broken_day, from, segment.reason.name)
        } else {
            stringResource(
                R.string.chain_broken_range,
                from,
                formatFullDate(segment.toDay),
                segment.reason.name,
            )
        }
    }
}

@Composable
fun chainSegmentsText(segments: List<ChainSegment>): String {
    val lines = mutableListOf<String>()
    for (segment in segments) lines += chainSegmentText(segment)
    return lines.joinToString("\n")
}
