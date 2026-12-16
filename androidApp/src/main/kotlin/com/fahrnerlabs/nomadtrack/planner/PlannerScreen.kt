package com.fahrnerlabs.nomadtrack.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.components.AccountAvatarAction
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.model.PlannerUiState
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerScreen(
    state: PlannerUiState,
    actions: PlannerScreenActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier
            .padding(contentPadding)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.planner_title))
                        when {
                            state.isLoading -> Box(modifier = Modifier.padding(top = 4.dp)) {
                                TripGreyBlock(width = 120, height = 12)
                            }
                            state.trips.isNotEmpty() -> Text(
                                text = stringResource(R.string.planner_header_subtitle, state.trips.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                actions = {
                    IconButton(onClick = actions.onWhatIfClick) {
                        NomadIcon(
                            NomadIcons.Calculator,
                            contentDescription = stringResource(R.string.planner_whatif_entry),
                        )
                    }
                    AccountAvatarAction(
                        onProfileClick = actions.onProfileClick,
                        onSettingsClick = actions.onSettingsClick,
                    )
                },
                scrollBehavior = scrollBehavior,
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
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding.plusBottom(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "trips-add") {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                NomadButton(
                    text = stringResource(R.string.planner_plan_trip),
                    onClick = actions.onAddTrip,
                    modifier = Modifier.testTag("trips_plan_button"),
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
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TripsLoudCard(loud = loud, actions = actions)
                }
            }
        }
        items(state.trips, key = { it.id }) { trip ->
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                TripListCard(
                    trip = trip,
                    onClick = { actions.onTripClick(trip.id) },
                )
            }
        }
        item(key = "trips-footer") {
            Text(
                text = stringResource(R.string.planner_footer_note),
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}
