package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.components.StayRow
import com.fahrnerlabs.nomadtrack.ui.model.CurrentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.OverviewSampleData
import com.fahrnerlabs.nomadtrack.ui.model.OverviewUiState
import com.fahrnerlabs.nomadtrack.ui.model.Rule183Ui
import com.fahrnerlabs.nomadtrack.ui.model.SchengenUi
import com.fahrnerlabs.nomadtrack.ui.model.VisaPromptUi
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import com.fahrnerlabs.nomadtrack.ui.util.formatRelativeMinutes
import kotlin.time.Clock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewScreen(
    state: OverviewUiState,
    onSeeAllStaysClick: () -> Unit,
    on183DayCardClick: () -> Unit,
    onSchengenCardClick: () -> Unit,
    onStayClick: (Long) -> Unit,
    onAddVisaClick: (countryCode: String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.padding(contentPadding).nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text("Today")
                        state.currentStay?.let { current ->
                            Text(
                                text = "in ${current.countryName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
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
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                AnimatedVisibility(
                    visible = state.visaPrompt != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    state.visaPrompt?.let { prompt ->
                        Column {
                            VisaPromptCard(
                                prompt = prompt,
                                onClick = { onAddVisaClick(prompt.countryCode) },
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
                CurrentStayCard(state.currentStay)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Rule183Card(
                        rule = state.rule183,
                        onClick = on183DayCardClick,
                        modifier = Modifier.weight(1f),
                    )
                    SchengenCard(
                        schengen = state.schengen,
                        onClick = onSchengenCardClick,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Recent stays",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        items(state.recentStays, key = { it.id }) { stay ->
            StayRow(
                stay = stay,
                modifier = Modifier
                    .clickable { onStayClick(stay.id) }
                    .padding(horizontal = 16.dp),
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
        }
        item {
            Box(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                OutlinedButton(onClick = onSeeAllStaysClick) {
                    Text("See all stays")
                }
            }
        }
    }
    }
}

@Composable
private fun CurrentStayCard(currentStay: CurrentStayUi?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (currentStay != null) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            contentColor = if (currentStay != null) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        ),
    ) {
        if (currentStay == null) {
            Row(
                modifier = Modifier.padding(20.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "📡", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.size(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Waiting for first fix",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Enable tracking from Settings if this stays empty.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            return@Card
        }
        Row(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = countryCodeToFlag(currentStay.countryCode),
                style = MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentStay.countryName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                val sinceLabel = buildString {
                    currentStay.cityLabel?.let { append(it).append(" · ") }
                    append("since ").append(formatDayMonth(currentStay.sinceEpochMs))
                }
                Text(text = sinceLabel, style = MaterialTheme.typography.bodyMedium)
                currentStay.lastPingEpochMs?.let { ping ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "📍 last ping ${formatRelativeMinutes(ping, Clock.System.now().toEpochMilliseconds())}",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Spacer(Modifier.size(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = currentStay.daysInCountry.toString(),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "days",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun Rule183Card(rule: Rule183Ui, onClick: () -> Unit, modifier: Modifier = Modifier) {
    StatCard(
        title = "183-day rule",
        valueLabel = "${rule.daysInWindow} / ${rule.threshold}",
        ratio = rule.ratio,
        caption = rule.windowLabel,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun SchengenCard(schengen: SchengenUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    StatCard(
        title = "Schengen",
        valueLabel = "${schengen.daysInWindow} / ${schengen.threshold}",
        ratio = schengen.ratio,
        caption = schengen.windowLabel,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun StatCard(
    title: String,
    valueLabel: String,
    ratio: Float,
    caption: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (container, onContainer) = when {
        ratio >= STAT_CARD_CRITICAL -> MaterialTheme.colorScheme.errorContainer to
            MaterialTheme.colorScheme.onErrorContainer
        ratio >= STAT_CARD_WARNING -> MaterialTheme.colorScheme.tertiaryContainer to
            MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.surface to MaterialTheme.colorScheme.onSurface
    }
    Card(
        modifier = modifier,
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = container,
            contentColor = onContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = onContainer.copy(alpha = 0.75f),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.labelMedium,
                color = onContainer.copy(alpha = 0.75f),
            )
        }
    }
}

private const val STAT_CARD_WARNING = 0.8f
private const val STAT_CARD_CRITICAL = 0.95f

@Composable
private fun VisaPromptCard(prompt: VisaPromptUi, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = countryCodeToFlag(prompt.countryCode),
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "No visa on file for ${prompt.countryName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Tap to add visa details, or mark \"no visa needed\" to silence this.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Suppress("UnusedPrivateMember")
@Composable
private fun OverviewScreenPreviewHelper() {
    OverviewScreen(
        state = OverviewSampleData.state,
        onSeeAllStaysClick = {},
        on183DayCardClick = {},
        onSchengenCardClick = {},
        onStayClick = {},
        onAddVisaClick = {},
    )
}
