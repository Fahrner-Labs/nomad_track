package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.ui.model.RecentStayUi
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth

/**
 * One stay rendered as a row — flag, name + date range, duration on the right.
 * LOW-confidence rows get a subtle tonal background so the user's eye can find
 * the weak entries on a long list. The confidence chip on the right names the
 * level explicitly.
 */
@Composable
fun StayRow(stay: RecentStayUi, modifier: Modifier = Modifier) {
    val rowBg = if (stay.confidence == StayConfidence.LOW) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
    } else {
        Color.Transparent
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBg)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SharedCountryFlag(
            countryCode = stay.countryCode,
            transitionKey = "stay-flag-${stay.id}",
            style = MaterialTheme.typography.headlineSmall,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stay.countryName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            val range = buildString {
                append(formatDayMonth(stay.entryEpochMs))
                append(" – ")
                append(stay.exitEpochMs?.let { formatDayMonth(it) } ?: "now")
            }
            Text(
                text = range,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.size(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${stay.durationDays}d",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.size(2.dp))
            ConfidenceChip(stay.confidence)
        }
    }
}

@Composable
private fun ConfidenceChip(confidence: StayConfidence) {
    val (label, bg, fg) = when (confidence) {
        StayConfidence.VERIFIED -> Triple(
            "Verified",
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )
        StayConfidence.HIGH -> Triple(
            "High",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        StayConfidence.MEDIUM -> Triple(
            "Med",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        StayConfidence.LOW -> Triple(
            "Low",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = fg,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}
