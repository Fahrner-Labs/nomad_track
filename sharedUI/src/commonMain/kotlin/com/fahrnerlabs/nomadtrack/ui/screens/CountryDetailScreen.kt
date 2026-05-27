package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.components.SharedCountryFlag
import com.fahrnerlabs.nomadtrack.ui.components.StayRow
import com.fahrnerlabs.nomadtrack.ui.model.CountryDetailUiState
import com.fahrnerlabs.nomadtrack.ui.model.CountryVisaSummaryUi
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountryDetailScreen(
    state: CountryDetailUiState,
    onBack: () -> Unit,
    onStayClick: (Long) -> Unit,
    onVisaClick: (Long) -> Unit,
    onAddVisaClick: (countryCode: String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.padding(contentPadding).nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(state.countryName) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onBack) {
                        Text(
                            text = "‹",
                            style = MaterialTheme.typography.headlineMedium,
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding,
        ) {
            item { HeroCard(state) }
            if (state.projectionLabel != null) {
                item {
                    Spacer(Modifier.height(8.dp))
                    InfoCard(
                        emoji = "📅",
                        title = "183-day rule · ${state.periodLabel}",
                        body = "${state.daysThisPeriod} days · ${state.projectionLabel}",
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            if (state.isSchengen) {
                item {
                    Spacer(Modifier.height(8.dp))
                    val schengenBody = buildString {
                        append("${state.schengenDaysInWindow ?: 0} / 90 days in the rolling 180-day window.")
                        state.schengenNextFullAllowanceEpochMs?.let { ms ->
                            append("\nNext 90 d available: ${formatDayMonth(ms)}.")
                        }
                    }
                    InfoCard(
                        emoji = "🇪🇺",
                        title = "Schengen area",
                        body = schengenBody,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Visas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(8.dp))
            }
            val active = state.activeVisa
            if (active != null) {
                item {
                    VisaRow(visa = active, onClick = { onVisaClick(active.id) })
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
            items(state.pastVisas, key = { it.id }) { visa ->
                VisaRow(visa = visa, onClick = { onVisaClick(visa.id) })
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            }
            if (active == null && state.pastVisas.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "No visa on file for ${state.countryName}.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { onAddVisaClick(state.countryCode) }) {
                                Text("Add visa")
                            }
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Stays (${state.stays.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(8.dp))
            }
            if (state.stays.isEmpty()) {
                item {
                    Text(
                        text = "No recorded stays yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            } else {
                items(state.stays, key = { it.id }) { stay ->
                    StayRow(
                        stay = stay,
                        modifier = Modifier
                            .clickable { onStayClick(stay.id) }
                            .padding(horizontal = 16.dp),
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "${state.evidenceCount} evidence item${if (state.evidenceCount == 1) "" else "s"} across these stays",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun HeroCard(state: CountryDetailUiState) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SharedCountryFlag(
                countryCode = state.countryCode,
                transitionKey = "country-flag-${state.countryCode}",
                style = MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.countryName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${state.countryCode} · ${state.periodLabel}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.size(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = state.daysThisPeriod.toString(),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "days this ${if (state.periodLabel.startsWith("tax")) "tax year" else "year"}",
                    style = MaterialTheme.typography.labelMedium,
                )
                if (state.daysLifetime != state.daysThisPeriod) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${state.daysLifetime} d lifetime",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoCard(emoji: String, title: String, body: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(text = emoji, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(text = body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun VisaRow(visa: CountryVisaSummaryUi, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val title = buildString {
                append(visa.typeLabel)
                if (visa.isSchengenScope) append(" · Schengen")
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (visa.isActiveNow) FontWeight.SemiBold else FontWeight.Normal,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${formatDayMonth(visa.validFromEpochMs)} – ${formatDayMonth(visa.validUntilEpochMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (visa.isActiveNow) {
            Text(
                text = "${visa.daysRemaining} d left",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
