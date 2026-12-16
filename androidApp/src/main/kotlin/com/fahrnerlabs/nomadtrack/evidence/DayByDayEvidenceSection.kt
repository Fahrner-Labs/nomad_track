package com.fahrnerlabs.nomadtrack.evidence

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.ui.components.ConfidenceChip
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.NomadDialog
import com.fahrnerlabs.nomadtrack.ui.util.weakDaySubtitle
import com.fahrnerlabs.nomadtrack.ui.components.bandColors
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.DayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.fahrnerlabs.nomadtrack.R

@Composable
fun DayByDayEvidenceSection(days: List<DayConfidence>) {
    if (days.isEmpty()) return
    var picked by remember { mutableStateOf<DayConfidence?>(null) }

    Text(
        text = stringResource(R.string.staydetail_daybyday_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.staydetail_daybyday_caption),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(12.dp))

    HeatmapStrip(days = days, onDayClick = { picked = it })

    Spacer(Modifier.height(16.dp))

    val weak = days.filter { it.band == StayConfidence.LOW }
    if (weak.isNotEmpty()) {
        Text(
            text = stringResource(R.string.staydetail_days_attention, weak.size),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            weak.forEach { day ->
                WeakDayRow(day = day, onClick = { picked = day })
            }
        }
    } else {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        ) {
            Text(
                text = stringResource(R.string.staydetail_all_days_ok),
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    picked?.let { day ->
        DayBreakdownDialog(day = day, onDismiss = { picked = null })
    }
}

@Composable
private fun HeatmapStrip(days: List<DayConfidence>, onDayClick: (DayConfidence) -> Unit) {
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scroll),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        days.forEach { day ->
            HeatmapCell(day = day, onClick = { onDayClick(day) })
        }
    }
}

@Composable
private fun HeatmapCell(day: DayConfidence, onClick: () -> Unit) {
    val colors = day.band.bandColors()
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colors.container)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp)
            .width(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = day.date.day.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onContainer,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = day.date.month.name.take(3),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onContainer.copy(alpha = 0.7f),
        )
    }
}

@Composable
private fun WeakDayRow(day: DayConfidence, onClick: () -> Unit) {
    val colors = day.band.bandColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.container.copy(alpha = 0.4f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(colors.container),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = day.date.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = weakDaySubtitle(day.coverageBuckets, day.evidenceTypes.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ConfidenceChip(band = day.band)
    }
}

@Composable
private fun DayBreakdownDialog(day: DayConfidence, onDismiss: () -> Unit) {
    NomadDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            NomadButton(
                text = stringResource(R.string.staydetail_close),
                onClick = onDismiss,
                style = NomadButtonStyle.Quiet,
            )
        },
        title = { Text(day.date.toString()) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ConfidenceChip(band = day.band)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.staydetail_score, "%.2f".format(day.score)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                FactorRow(
                    label = stringResource(R.string.staydetail_ping_coverage),
                    factor = day.pingFactor,
                    detail = stringResource(R.string.staydetail_buckets, day.coverageBuckets) +
                        if (day.pingCount > 0) {
                            " · " + pluralStringResource(
                                R.plurals.staydetail_pings,
                                day.pingCount,
                                day.pingCount,
                            )
                        } else {
                            ""
                        },
                )
                FactorRow(
                    label = stringResource(R.string.staydetail_documents),
                    factor = day.docFactor,
                    detail = if (day.evidenceTypes.isEmpty()) {
                        stringResource(R.string.staydetail_no_docs_day)
                    } else {
                        day.evidenceTypes
                            .sortedBy { it.name }
                            .map { it.displayLabel() }
                            .joinToString(", ")
                    },
                )

                if (day.band == StayConfidence.LOW) {
                    Text(
                        text = stringResource(R.string.staydetail_strengthen_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

@Composable
private fun FactorRow(label: String, factor: Double, detail: String) {
    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.staydetail_percent_value, (factor * 100).toInt()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { factor.toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

