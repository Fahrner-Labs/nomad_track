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
import com.fahrnerlabs.nomadtrack.ui.components.HeroStat
import com.fahrnerlabs.nomadtrack.ui.components.HeroCard
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.components.AddStaySheet
import com.fahrnerlabs.nomadtrack.ui.components.Chevron
import com.fahrnerlabs.nomadtrack.ui.components.StatCard
import com.fahrnerlabs.nomadtrack.ui.components.StayRow
import com.fahrnerlabs.nomadtrack.ui.model.BackupSeverity
import com.fahrnerlabs.nomadtrack.ui.model.BackupStatusUi
import com.fahrnerlabs.nomadtrack.ui.model.CurrentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.GapUi
import com.fahrnerlabs.nomadtrack.ui.model.ExpiringVisaUi
import com.fahrnerlabs.nomadtrack.ui.model.OverviewSampleData
import com.fahrnerlabs.nomadtrack.ui.model.OverviewUiState
import com.fahrnerlabs.nomadtrack.ui.model.PendingStayUi
import com.fahrnerlabs.nomadtrack.ui.model.Rule183Ui
import com.fahrnerlabs.nomadtrack.ui.model.SchengenUi
import com.fahrnerlabs.nomadtrack.ui.model.VisaPromptUi
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import kotlin.time.Instant
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.formatRelativeMinutes
import kotlin.time.Clock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewScreen(
    state: OverviewUiState,
    busy: Boolean,
    onSeeAllStaysClick: () -> Unit,
    on183DayCardClick: () -> Unit,
    onSchengenCardClick: () -> Unit,
    onStayClick: (Long) -> Unit,
    onCountryClick: (countryCode: String) -> Unit,
    onAddVisaClick: (countryCode: String) -> Unit,
    onBackupStatusClick: () -> Unit,
    onWeakDaysClick: () -> Unit,
    onVisaExpiryClick: (visaId: Long) -> Unit,
    onFillGap: (
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant,
        notes: String?,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var fillPrefill by remember { mutableStateOf<GapUi?>(null) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.padding(contentPadding).nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text("Today")
                        val headlineCountry = state.pendingStay?.countryName
                            ?: state.currentStay?.countryName
                        headlineCountry?.let { name ->
                            Text(
                                text = "in $name",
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
                AnimatedVisibility(
                    visible = state.pendingStay != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    state.pendingStay?.let { pending ->
                        Column {
                            PendingStayBanner(pending)
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
                CurrentStayCard(
                    currentStay = state.currentStay,
                    onCountryClick = { code -> onCountryClick(code) },
                )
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
                state.backupStatus?.let { status ->
                    Spacer(Modifier.height(12.dp))
                    BackupStatusRow(status = status, onClick = onBackupStatusClick)
                }
                state.expiringVisa?.let { visa ->
                    Spacer(Modifier.height(12.dp))
                    ExpiringVisaRow(
                        visa = visa,
                        onClick = { onVisaExpiryClick(visa.visaId) },
                    )
                }
                if (state.weakDaysCount > 0) {
                    Spacer(Modifier.height(12.dp))
                    WeakDaysRow(
                        count = state.weakDaysCount,
                        lookbackDays = state.weakDaysLookbackDays,
                        onClick = onWeakDaysClick,
                    )
                }
                if (state.gaps.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Unfilled days",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.gaps.forEach { gap ->
                            GapRow(gap = gap, onClick = { fillPrefill = gap })
                        }
                    }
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

    fillPrefill?.let { gap ->
        var fillError by remember(gap) { mutableStateOf<String?>(null) }
        AddStaySheet(
            busy = busy,
            onDismiss = { fillPrefill = null },
            onSubmit = { country, entry, exit, notes ->
                // Gap-fill always has an explicit exit date — the UI never produces
                // a stillHere gap. Reject the open-stay case defensively.
                if (exit == null) {
                    fillPrefill = null
                } else {
                    fillError = null
                    onFillGap(country, entry, exit, notes) { result ->
                        if (result.isSuccess) {
                            fillPrefill = null
                        } else {
                            fillError = result.exceptionOrNull()?.message ?: "Couldn't save the stay."
                        }
                    }
                }
            },
            submitError = fillError,
            initialEntryAt = Instant.fromEpochMilliseconds(gap.startEpochMs),
            initialExitAt = Instant.fromEpochMilliseconds(gap.endEpochMs),
            currentOpenStayCountry = state.currentStay?.countryCode,
            excludeDayMillisUtc = state.coveredDayMillisUtc,
        )
    }
}

/**
 * Above-the-fold visa-expiry warning (review §6.3.1): expiry previously only
 * surfaced as a Visas-tab badge and a one-shot notification — easy to miss on
 * the screen the user actually opens. Tap goes straight to the visa.
 */
@Composable
private fun ExpiringVisaRow(visa: ExpiringVisaUi, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = "🛂", style = MaterialTheme.typography.titleLarge)
            Column(modifier = Modifier.weight(1f)) {
                val headline = when (visa.daysRemaining) {
                    0 -> "${visa.countryName} visa expires today"
                    1 -> "${visa.countryName} visa expires tomorrow"
                    else -> "${visa.countryName} visa expires in ${visa.daysRemaining} days"
                }
                Text(
                    text = headline,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (visa.moreCount > 0) {
                        "${visa.moreCount} more expiring soon — check your options"
                    } else {
                        "Check your extension or exit options"
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Chevron()
        }
    }
}

@Composable
private fun WeakDaysRow(count: Int, lookbackDays: Int, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = "⚠️", style = MaterialTheme.typography.titleLarge)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$count weak day${if (count == 1) "" else "s"} in the last $lookbackDays days",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Attach evidence to strengthen them",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                text = "›",
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun BackupStatusRow(status: BackupStatusUi, onClick: () -> Unit) {
    val (container, contentColor, emoji) = when (status.severity) {
        BackupSeverity.NEVER -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "⚠️",
        )
        BackupSeverity.STALE -> Triple(
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
            MaterialTheme.colorScheme.onErrorContainer,
            "⚠️",
        )
        BackupSeverity.AGING -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            "📦",
        )
        BackupSeverity.FRESH -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "📦",
        )
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = container,
            contentColor = contentColor,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = emoji, style = MaterialTheme.typography.titleLarge)
            Text(
                text = status.label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "›",
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun GapRow(gap: GapUi, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${gap.dayCount} unfilled day${if (gap.dayCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                val label = if (gap.startEpochMs == gap.endEpochMs) {
                    formatDayMonth(gap.startEpochMs)
                } else {
                    "${formatDayMonth(gap.startEpochMs)} – ${formatDayMonth(gap.endEpochMs)}"
                }
                Text(text = label, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                text = "Fill →",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun CurrentStayCard(currentStay: CurrentStayUi?, onCountryClick: (String) -> Unit) {
    if (currentStay == null) {
        HeroCard(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            leading = { Text(text = "📡", style = MaterialTheme.typography.headlineLarge) },
            center = {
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
            },
        )
        return
    }
    HeroCard(
        onClick = { onCountryClick(currentStay.countryCode) },
        leading = {
            Text(
                text = countryCodeToFlag(currentStay.countryCode),
                style = MaterialTheme.typography.headlineLarge,
            )
        },
        center = {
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
        },
        trailing = { HeroStat(value = currentStay.daysInCountry.toString(), label = "days") },
    )
}

@Composable
private fun PendingStayBanner(pending: PendingStayUi) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
                text = countryCodeToFlag(pending.countryCode),
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Detected in ${pending.countryName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = pendingStayProgress(pending),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

private fun pendingStayProgress(pending: PendingStayUi): String {
    val pingsPart = "${pending.pingCount}/${pending.minPings} pings"
    val elapsedH = (pending.elapsedMs / 3_600_000L).coerceAtLeast(0)
    val minH = pending.minDurationMs / 3_600_000L
    val durationPart = "$elapsedH h / $minH h"
    return "Confirming stay · $pingsPart · $durationPart"
}

@Composable
private fun Rule183Card(rule: Rule183Ui, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val caption = buildString {
        append(rule.windowLabel)
        append('\n')
        append(rule.projectionLabel.orEmpty())
    }
    StatCard(
        title = "183-day rule",
        valueLabel = "${rule.daysInWindow} / ${rule.threshold}",
        ratio = rule.ratio,
        caption = caption,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun SchengenCard(schengen: SchengenUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val caption = buildString {
        append(schengen.windowLabel)
        append('\n')
        schengen.nextFullAllowanceEpochMs?.let { epochMs ->
            append("Next 90 d: ")
            append(formatDayMonth(epochMs))
        }
    }
    StatCard(
        title = "Schengen",
        valueLabel = "${schengen.daysInWindow} / ${schengen.threshold}",
        ratio = schengen.ratio,
        caption = caption,
        onClick = onClick,
        modifier = modifier,
    )
}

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
        busy = false,
        onSeeAllStaysClick = {},
        on183DayCardClick = {},
        onSchengenCardClick = {},
        onStayClick = {},
        onCountryClick = {},
        onAddVisaClick = {},
        onBackupStatusClick = {},
        onWeakDaysClick = {},
        onVisaExpiryClick = {},
        onFillGap = { _, _, _, _, _ -> },
    )
}
