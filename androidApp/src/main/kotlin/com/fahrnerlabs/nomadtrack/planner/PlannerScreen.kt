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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import com.fahrnerlabs.nomadtrack.ui.components.EmptyState
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import com.fahrnerlabs.nomadtrack.viewmodel.PlannerViewModel
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.planner_add
import com.fahrnerlabs.nomadtrack.ui.resources.planner_empty_body
import com.fahrnerlabs.nomadtrack.ui.resources.planner_empty_title
import com.fahrnerlabs.nomadtrack.ui.resources.planner_status_booked
import com.fahrnerlabs.nomadtrack.ui.resources.planner_status_tentative
import com.fahrnerlabs.nomadtrack.ui.resources.planner_title
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerScreen(
    onAddTrip: () -> Unit,
    onTripClick: (Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: PlannerViewModel = koinViewModel()
    val trips by viewModel.trips.collectAsState()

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
                items(trips, key = { it.id }) { trip ->
                    TripCard(trip = trip, onClick = { onTripClick(trip.id) })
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
