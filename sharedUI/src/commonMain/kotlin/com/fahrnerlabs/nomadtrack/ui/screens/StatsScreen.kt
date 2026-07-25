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
import com.fahrnerlabs.nomadtrack.ui.model.CountryStatUi
import com.fahrnerlabs.nomadtrack.ui.model.SchengenUi
import com.fahrnerlabs.nomadtrack.ui.model.StatsUiState
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    state: StatsUiState,
    onMapClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.padding(contentPadding).nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text("Stats")
                        Text(
                            text = state.periodLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    androidx.compose.material3.IconButton(onClick = onMapClick) {
                        Icon(
                            imageVector = Icons.Filled.Place,
                            contentDescription = "Country map",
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
                periodLabel = state.periodLabel,
            )
        }
        if (state.schengenApplies) {
            item { SchengenCard(state.schengen) }
        }
        item {
            Text(
                text = "Days by country (${state.periodLabel})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        if (state.countries.isEmpty()) {
            item { EmptyCountries() }
        } else {
            items(state.countries, key = { it.countryCode }) { country ->
                CountryStatRow(country)
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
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
            StatBlock(value = totalDays.toString(), label = "tracked days")
            StatBlock(value = countriesVisited.toString(), label = "countries")
            StatBlock(value = periodLabel, label = "period")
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
    val caption = buildString {
        append(schengen.windowLabel)
        schengen.nextFullAllowanceEpochMs?.let { epochMs ->
            append(" · Next 90 d: ")
            append(formatDayMonth(epochMs))
        }
    }
    StatCard(
        title = "Schengen 90 / 180",
        valueLabel = "${schengen.daysInWindow} / ${schengen.threshold}",
        ratio = schengen.ratio,
        caption = caption,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

@Composable
private fun CountryStatRow(country: CountryStatUi) {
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
            country.projectionLabel?.let { label ->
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
        text = "No stays in this calendar year yet.",
    )
}
