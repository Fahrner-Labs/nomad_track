package com.fahrnerlabs.nomadtrack.planner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.localizedShortMonthName
import com.fahrnerlabs.nomadtrack.domain.usecase.BreachFix
import com.fahrnerlabs.nomadtrack.domain.usecase.TripSimulation
import com.fahrnerlabs.nomadtrack.domain.usecase.TripVisaStatus
import kotlinx.datetime.LocalDate

@Composable
internal fun ProjectionCard(
    simulation: TripSimulation,
    fixes: List<BreachFix> = emptyList(),
    onApplyFix: ((BreachFix) -> Unit)? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.planner_projection_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.planner_projection_caption),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            simulation.schengen?.let { s ->
                Spacer(Modifier.height(12.dp))
                ProjectionSectionLabel(stringResource(R.string.planner_projection_schengen))
                if (s.breaches) {
                    ProjectionLine(
                        text = stringResource(
                            R.string.planner_schengen_breach,
                            s.projectedPeak,
                            s.limit,
                            shortProjectionDate(s.firstBreachDate!!),
                        ),
                        tone = ProjectionTone.CRITICAL,
                    )
                } else {
                    ProjectionLine(
                        text = stringResource(R.string.planner_schengen_ok, s.projectedPeak, s.limit),
                        tone = ProjectionTone.OK,
                    )
                }
            }

            if (simulation.residency.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                ProjectionSectionLabel(stringResource(R.string.planner_projection_residency))
                simulation.residency.forEach { r ->
                    val name = CountryCatalog.nameFor(r.countryCode)
                    if (r.crosses) {
                        ProjectionLine(
                            text = stringResource(
                                R.string.planner_residency_crosses,
                                name,
                                r.projectedDays,
                                r.threshold,
                            ),
                            tone = ProjectionTone.CRITICAL,
                        )
                    } else {
                        ProjectionLine(
                            text = stringResource(
                                R.string.planner_residency_ok,
                                name,
                                r.projectedDays,
                                r.threshold,
                            ),
                            tone = ProjectionTone.NEUTRAL,
                        )
                    }
                }
            }

            // Only visa-relevant trips: "no visa needed" is non-actionable and
            // would be every trip for a Schengen-exempt traveller, burying the
            // ones that actually need a visa.
            val visaChecks = simulation.visas.filter { it.status != TripVisaStatus.NO_VISA_NEEDED }
            if (visaChecks.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                ProjectionSectionLabel(stringResource(R.string.planner_projection_visas))
                visaChecks.forEach { v ->
                    val name = CountryCatalog.nameFor(v.countryCode)
                    when (v.status) {
                        TripVisaStatus.NEEDS_VISA -> ProjectionLine(
                            text = stringResource(R.string.planner_visa_needs, name),
                            tone = ProjectionTone.WARNING,
                        )
                        TripVisaStatus.EXPIRES_BEFORE_TRIP -> ProjectionLine(
                            text = stringResource(R.string.planner_visa_expires_before, name),
                            tone = ProjectionTone.CRITICAL,
                        )
                        TripVisaStatus.COVERED -> ProjectionLine(
                            text = stringResource(R.string.planner_visa_covered, name),
                            tone = ProjectionTone.OK,
                        )
                        TripVisaStatus.NO_VISA_NEEDED -> Unit // filtered out above
                    }
                }
            }

            if (fixes.isNotEmpty() && onApplyFix != null) {
                Spacer(Modifier.height(12.dp))
                ProjectionSectionLabel(stringResource(R.string.planner_fix_section))
                fixes.forEach { fix ->
                    FixRow(fix = fix, onApply = { onApplyFix(fix) })
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun FixRow(fix: BreachFix, onApply: () -> Unit) {
    val name = CountryCatalog.nameFor(fix.countryCode)
    val label = when (fix) {
        is BreachFix.Shorten -> pluralStringResource(R.plurals.planner_fix_shorten, fix.days, name, fix.days)
        is BreachFix.Remove -> stringResource(R.string.planner_fix_remove, name)
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onApply),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                Icons.Outlined.AutoFixHigh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private enum class ProjectionTone { OK, WARNING, CRITICAL, NEUTRAL }

@Composable
private fun ProjectionSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 2.dp),
    )
}

@Composable
private fun ProjectionLine(text: String, tone: ProjectionTone) {
    // Quiet Ledger: error = crossed/breach, tertiary(amber) = attention,
    // secondary(teal) = verified/ok, neutral otherwise.
    val color = when (tone) {
        ProjectionTone.CRITICAL -> MaterialTheme.colorScheme.error
        ProjectionTone.WARNING -> MaterialTheme.colorScheme.tertiary
        ProjectionTone.OK -> MaterialTheme.colorScheme.secondary
        ProjectionTone.NEUTRAL -> MaterialTheme.colorScheme.onSurface
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        modifier = Modifier.padding(vertical = 1.dp),
    )
}

private fun shortProjectionDate(d: LocalDate): String {
    val month = localizedShortMonthName(d.monthNumber) ?: d.monthNumber.toString()
    return "${d.dayOfMonth} $month ${d.year}"
}
