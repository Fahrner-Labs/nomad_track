package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.planner_stats_entry
import androidx.compose.material.icons.outlined.Luggage
import com.fahrnerlabs.nomadtrack.ui.resources.stats_title
import com.fahrnerlabs.nomadtrack.ui.resources.stats_back
import com.fahrnerlabs.nomadtrack.ui.resources.stats_country_map
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.fahrnerlabs.nomadtrack.ui.resources.stats_tracked_days_label
import com.fahrnerlabs.nomadtrack.ui.resources.stats_countries_label
import com.fahrnerlabs.nomadtrack.ui.resources.stats_period_label
import com.fahrnerlabs.nomadtrack.ui.resources.stats_schengen_title
import com.fahrnerlabs.nomadtrack.ui.resources.stats_next_full
import com.fahrnerlabs.nomadtrack.ui.resources.stats_days_by_country
import com.fahrnerlabs.nomadtrack.ui.resources.stats_empty_countries
import com.fahrnerlabs.nomadtrack.ui.resources.comp_schengen_rolling_window
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.Icons
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.components.InlineEmptyState
import com.fahrnerlabs.nomadtrack.ui.components.StatCard
import com.fahrnerlabs.nomadtrack.ui.components.SkeletonRows
import com.fahrnerlabs.nomadtrack.ui.components.rememberSkeletonGraceExpired
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import com.fahrnerlabs.nomadtrack.ui.model.CountryStatUi
import com.fahrnerlabs.nomadtrack.ui.model.SchengenUi
import com.fahrnerlabs.nomadtrack.ui.model.StatsUiState
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import com.fahrnerlabs.nomadtrack.ui.util.periodLabel
import com.fahrnerlabs.nomadtrack.ui.util.projectionLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    state: StatsUiState,
    onMapClick: () -> Unit,
    onPlanTripClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val periodText = state.period?.let { periodLabel(it) } ?: "—"
    val graceExpired = rememberSkeletonGraceExpired()
    Scaffold(
        modifier = modifier.padding(contentPadding).nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(stringResource(Res.string.stats_title))
                        Text(
                            text = periodText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.stats_back),
                        )
                    }
                },
                actions = {
                    androidx.compose.material3.IconButton(onClick = onMapClick) {
                        Icon(
                            imageVector = Icons.Filled.Place,
                            contentDescription = stringResource(Res.string.stats_country_map),
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = innerPadding,
    ) {
        item {
            SummaryCard(
                totalDays = state.totalDaysTracked,
                countriesVisited = state.countriesVisited,
                periodLabel = periodText,
            )
        }
        item {
            androidx.compose.material3.OutlinedButton(
                onClick = onPlanTripClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                androidx.compose.material3.Icon(
                    androidx.compose.material.icons.Icons.Outlined.Luggage,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Text(stringResource(Res.string.planner_stats_entry))
            }
        }
        if (state.schengenApplies) {
            item { SchengenCard(state.schengen) }
        }
        item {
            Text(
                text = stringResource(Res.string.stats_days_by_country, periodText),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        if (state.countries.isEmpty()) {
            item {
                if (!graceExpired) {
                    SkeletonRows(count = 3, modifier = Modifier.padding(vertical = 8.dp))
                } else {
                    EmptyCountries()
                }
            }
        } else {
            items(state.countries, key = { it.countryCode }) { country ->
                Column(Modifier.animateItem()) {
                    CountryStatRow(country, period = state.period)
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
    }
}

@Composable
private fun SummaryCard(totalDays: Int, countriesVisited: Int, periodLabel: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StatBlock(value = totalDays.toString(), label = stringResource(Res.string.stats_tracked_days_label))
            StatBlock(value = countriesVisited.toString(), label = stringResource(Res.string.stats_countries_label))
            StatBlock(value = periodLabel, label = stringResource(Res.string.stats_period_label))
        }
    }
}

@Composable
private fun StatBlock(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun SchengenCard(schengen: SchengenUi) {
    val windowLabel = stringResource(Res.string.comp_schengen_rolling_window)
    val nextFullLabel = schengen.nextFullAllowanceEpochMs?.let { epochMs ->
        stringResource(Res.string.stats_next_full, formatDayMonth(epochMs))
    }
    val caption = if (nextFullLabel != null) {
        "$windowLabel · $nextFullLabel"
    } else {
        windowLabel
    }
    StatCard(
        title = stringResource(Res.string.stats_schengen_title),
        valueLabel = "${schengen.daysInWindow} / ${schengen.threshold}",
        ratio = schengen.ratio,
        caption = caption,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

@Composable
private fun CountryStatRow(country: CountryStatUi, period: StatsPeriod?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = countryCodeToFlag(country.countryCode),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.size(32.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = country.countryName,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "${country.days} / ${country.threshold}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { country.ratio },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
            )
            val projLabel = projectionLabel(
                projection = country.projection,
                period = period,
                threshold = country.threshold,
            )
            projLabel?.let { label ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyCountries() {
    InlineEmptyState(
        icon = Icons.Outlined.Insights,
        text = stringResource(Res.string.stats_empty_countries),
    )
}
