package com.fahrnerlabs.nomadtrack.planner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.model.localizedShortMonthName
import com.fahrnerlabs.nomadtrack.domain.usecase.BreachFix
import com.fahrnerlabs.nomadtrack.domain.usecase.TripVisaStatus
import com.fahrnerlabs.nomadtrack.domain.usecase.TripSimulation
import com.fahrnerlabs.nomadtrack.ui.components.EmptyState
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import com.fahrnerlabs.nomadtrack.viewmodel.PlannerViewModel
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.planner_fix_remove
import com.fahrnerlabs.nomadtrack.ui.resources.planner_fix_shorten
import com.fahrnerlabs.nomadtrack.ui.resources.planner_fix_section
import com.fahrnerlabs.nomadtrack.ui.resources.planner_visa_none
import com.fahrnerlabs.nomadtrack.ui.resources.planner_visa_covered
import com.fahrnerlabs.nomadtrack.ui.resources.planner_visa_needs
import com.fahrnerlabs.nomadtrack.ui.resources.planner_projection_visas
import com.fahrnerlabs.nomadtrack.ui.resources.planner_residency_ok
import com.fahrnerlabs.nomadtrack.ui.resources.planner_residency_crosses
import com.fahrnerlabs.nomadtrack.ui.resources.planner_projection_residency
import com.fahrnerlabs.nomadtrack.ui.resources.planner_schengen_breach
import com.fahrnerlabs.nomadtrack.ui.resources.planner_schengen_ok
import com.fahrnerlabs.nomadtrack.ui.resources.planner_projection_schengen
import com.fahrnerlabs.nomadtrack.ui.resources.planner_projection_caption
import com.fahrnerlabs.nomadtrack.ui.resources.planner_projection_title
import com.fahrnerlabs.nomadtrack.ui.resources.planner_add
import com.fahrnerlabs.nomadtrack.ui.resources.planner_empty_body
import com.fahrnerlabs.nomadtrack.ui.resources.planner_empty_title
import com.fahrnerlabs.nomadtrack.ui.resources.planner_status_booked
import com.fahrnerlabs.nomadtrack.ui.resources.planner_status_tentative
import com.fahrnerlabs.nomadtrack.ui.resources.planner_title
import com.fahrnerlabs.nomadtrack.ui.resources.planner_whatif_entry
import com.fahrnerlabs.nomadtrack.ui.components.AccountAvatarAction
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerScreen(
    onAddTrip: () -> Unit,
    onTripClick: (Long) -> Unit,
    onWhatIfClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: PlannerViewModel = koinViewModel()
    val state by viewModel.state.collectAsState()
    val trips = state.trips

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier
            .padding(top = contentPadding.calculateTopPadding())
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(Res.string.planner_title)) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                actions = {
                    androidx.compose.material3.IconButton(onClick = onWhatIfClick) {
                        androidx.compose.material3.Icon(
                            Icons.Outlined.Calculate,
                            contentDescription = stringResource(Res.string.planner_whatif_entry),
                        )
                    }
                    AccountAvatarAction(
                        onProfileClick = onProfileClick,
                        onSettingsClick = onSettingsClick,
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            Box(modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding())) {
                ExtendedFloatingActionButton(
                    onClick = onAddTrip,
                    text = { Text(stringResource(Res.string.planner_add)) },
                    icon = { Text("＋") },
                )
            }
        },
    ) { innerPadding ->
        if (trips.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Luggage,
                title = stringResource(Res.string.planner_empty_title),
                caption = stringResource(Res.string.planner_empty_body),
                contentPadding = innerPadding.plusBottom(contentPadding.calculateBottomPadding() + 88.dp),
                actionLabel = stringResource(Res.string.planner_add),
                onAction = onAddTrip,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = innerPadding
                    .plusBottom(contentPadding.calculateBottomPadding() + 88.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.simulation?.let { simulation ->
                    item { ProjectionCard(simulation) }
                }
                items(trips, key = { it.id }) { trip ->
                    Box(Modifier.animateItem()) {
                        TripCard(trip = trip, onClick = { onTripClick(trip.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun TripCard(trip: PlannedTrip, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = countryCodeToFlag(trip.countryCode),
                style = MaterialTheme.typography.headlineSmall,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = CountryCatalog.nameFor(trip.countryCode),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = tripRangeLabel(trip.startDate, trip.endDate),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                trip.notes?.takeIf { it.isNotBlank() }?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            StatusPill(trip.status)
        }
    }
}

@Composable
private fun StatusPill(status: PlannedTripStatus) {
    val booked = status == PlannedTripStatus.BOOKED
    // Quiet Ledger: secondary = verified/confirmed (teal); tentative stays neutral.
    val container = if (booked) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val content = if (booked) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = container, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = if (booked) {
                stringResource(Res.string.planner_status_booked)
            } else {
                stringResource(Res.string.planner_status_tentative)
            },
            style = MaterialTheme.typography.labelMedium,
            color = content,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** "1 Sep – 21 Sep 2026" from date-only planned trips; localized month names. */
private fun tripRangeLabel(start: LocalDate, end: LocalDate): String {
    fun month(d: LocalDate) = localizedShortMonthName(d.monthNumber) ?: d.monthNumber.toString()
    val startPart = "${start.dayOfMonth} ${month(start)}"
    val endPart = "${end.dayOfMonth} ${month(end)} ${end.year}"
    return if (start.year == end.year) "$startPart – $endPart" else "$startPart ${start.year} – $endPart"
}

private fun shortDate(d: LocalDate): String {
    val month = localizedShortMonthName(d.monthNumber) ?: d.monthNumber.toString()
    return "${d.dayOfMonth} $month ${d.year}"
}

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
                text = stringResource(Res.string.planner_projection_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(Res.string.planner_projection_caption),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            simulation.schengen?.let { s ->
                Spacer(Modifier.height(12.dp))
                ProjectionSectionLabel(stringResource(Res.string.planner_projection_schengen))
                if (s.breaches) {
                    ProjectionLine(
                        text = stringResource(
                            Res.string.planner_schengen_breach,
                            s.projectedPeak,
                            s.limit,
                            shortDate(s.firstBreachDate!!),
                        ),
                        tone = ProjectionTone.CRITICAL,
                    )
                } else {
                    ProjectionLine(
                        text = stringResource(Res.string.planner_schengen_ok, s.projectedPeak, s.limit),
                        tone = ProjectionTone.OK,
                    )
                }
            }

            if (simulation.residency.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                ProjectionSectionLabel(stringResource(Res.string.planner_projection_residency))
                simulation.residency.forEach { r ->
                    val name = CountryCatalog.nameFor(r.countryCode)
                    if (r.crosses) {
                        ProjectionLine(
                            text = stringResource(
                                Res.string.planner_residency_crosses,
                                name,
                                r.projectedDays,
                                r.threshold,
                            ),
                            tone = ProjectionTone.CRITICAL,
                        )
                    } else {
                        ProjectionLine(
                            text = stringResource(
                                Res.string.planner_residency_ok,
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
                ProjectionSectionLabel(stringResource(Res.string.planner_projection_visas))
                visaChecks.forEach { v ->
                    val name = CountryCatalog.nameFor(v.countryCode)
                    when (v.status) {
                        TripVisaStatus.NEEDS_VISA -> ProjectionLine(
                            text = stringResource(Res.string.planner_visa_needs, name),
                            tone = ProjectionTone.WARNING,
                        )
                        TripVisaStatus.COVERED -> ProjectionLine(
                            text = stringResource(Res.string.planner_visa_covered, name),
                            tone = ProjectionTone.OK,
                        )
                        TripVisaStatus.NO_VISA_NEEDED -> Unit // filtered out above
                    }
                }
            }

            if (fixes.isNotEmpty() && onApplyFix != null) {
                Spacer(Modifier.height(12.dp))
                ProjectionSectionLabel(stringResource(Res.string.planner_fix_section))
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
        is BreachFix.Shorten -> pluralStringResource(Res.plurals.planner_fix_shorten, fix.days, name, fix.days)
        is BreachFix.Remove -> stringResource(Res.string.planner_fix_remove, name)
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
