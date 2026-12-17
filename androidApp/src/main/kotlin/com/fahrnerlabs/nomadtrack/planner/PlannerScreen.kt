package com.fahrnerlabs.nomadtrack.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import com.fahrnerlabs.nomadtrack.ui.model.PlannerUiState
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom

@Composable
fun PlannerScreen(
    state: PlannerUiState,
    actions: PlannerScreenActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val subtitle = when {
        state.isLoading -> null
        state.trips.isNotEmpty() -> stringResource(R.string.planner_header_subtitle, state.trips.size)
        else -> null
    }
    ScreenScaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.TopLevel(
                title = stringResource(R.string.planner_title),
                onProfileClick = actions.onProfileClick,
                onSettingsClick = actions.onSettingsClick,
                subtitle = subtitle,
                subtitleContent = if (state.isLoading) {
                    { TripGreyBlock(width = 120, height = 12) }
                } else {
                    null
                },
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> TripsLoadingContent(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
            state.trips.isEmpty() -> TripsEmptyState(
                onPlanTripClick = actions.onAddTrip,
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
            else -> TripsContent(
                state = state,
                actions = actions,
                contentPadding = innerPadding,
            )
        }
    }
}

@Composable
private fun TripsContent(
    state: PlannerUiState,
    actions: PlannerScreenActions,
    contentPadding: PaddingValues,
) {
    val colors = MaterialTheme.nomadColors
    val footer = if (state.hasOverlap()) {
        stringResource(R.string.planner_footer_note) + " " +
            stringResource(R.string.planner_footer_note_overlap)
    } else {
        stringResource(R.string.planner_footer_note)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding.plusBottom(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "trips-add") {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                NomadButton(
                    text = stringResource(R.string.planner_add),
                    onClick = actions.onAddTrip,
                    modifier = Modifier.testTag("trips_plan_button").padding(top = 8.dp),
                    style = if (state.loud != null) {
                        NomadButtonStyle.Secondary
                    } else {
                        NomadButtonStyle.Primary
                    },
                    block = true,
                    leadingIcon = {
                        NomadIcon(
                            icon = NomadIcons.Plus,
                            contentDescription = null,
                            size = 18.dp,
                        )
                    },
                )
            }
        }
        state.loud?.let { loud ->
            item(key = "trips-loud") {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    TripsLoudCard(loud = loud, actions = actions)
                }
            }
        }
        item(key = "trips-section") {
            Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                TripSectionLabel(text = stringResource(R.string.planner_planned_section))
            }
        }
        items(state.trips, key = { it.id }) { trip ->
            Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                TripListCard(
                    trip = trip,
                    onClick = { actions.onTripClick(trip.id) },
                    noRecordedDays = state.noRecordedDays,
                )
            }
        }
        item(key = "trips-footer") {
            Text(
                text = footer,
                style = TextStyle(fontSize = 12.sp, lineHeight = 15.6.sp),
                color = colors.muted,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}
