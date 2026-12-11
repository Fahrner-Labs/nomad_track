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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.pluralStringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.overview_title
import com.fahrnerlabs.nomadtrack.ui.resources.overview_in_country
import com.fahrnerlabs.nomadtrack.ui.resources.overview_unfilled_days_title
import com.fahrnerlabs.nomadtrack.ui.resources.overview_recent_stays_title
import com.fahrnerlabs.nomadtrack.ui.resources.overview_see_all_stays
import com.fahrnerlabs.nomadtrack.ui.resources.overview_save_failed
import com.fahrnerlabs.nomadtrack.ui.resources.overview_visa_expires_today
import com.fahrnerlabs.nomadtrack.ui.resources.overview_visa_expires_tomorrow
import com.fahrnerlabs.nomadtrack.ui.resources.overview_visa_expires_in_days
import com.fahrnerlabs.nomadtrack.ui.resources.overview_visa_more_expiring
import com.fahrnerlabs.nomadtrack.ui.resources.overview_visa_check_options
import com.fahrnerlabs.nomadtrack.ui.resources.overview_weak_days_title
import com.fahrnerlabs.nomadtrack.ui.resources.overview_weak_days_subtitle
import com.fahrnerlabs.nomadtrack.ui.resources.overview_gap_unfilled_days
import com.fahrnerlabs.nomadtrack.ui.resources.overview_gap_fill
import com.fahrnerlabs.nomadtrack.ui.resources.overview_waiting_first_fix
import com.fahrnerlabs.nomadtrack.ui.resources.overview_waiting_caption
import com.fahrnerlabs.nomadtrack.ui.resources.overview_since
import com.fahrnerlabs.nomadtrack.ui.resources.overview_last_ping
import com.fahrnerlabs.nomadtrack.ui.resources.overview_days_label
import com.fahrnerlabs.nomadtrack.ui.resources.overview_detected_in
import com.fahrnerlabs.nomadtrack.ui.resources.overview_confirming_stay
import com.fahrnerlabs.nomadtrack.ui.resources.overview_rule183_title
import com.fahrnerlabs.nomadtrack.ui.resources.overview_rule183_home
import com.fahrnerlabs.nomadtrack.ui.resources.overview_rule183_set_home
import com.fahrnerlabs.nomadtrack.ui.resources.overview_backup_never
import com.fahrnerlabs.nomadtrack.ui.resources.overview_backup_today
import com.fahrnerlabs.nomadtrack.ui.resources.overview_backup_yesterday
import com.fahrnerlabs.nomadtrack.ui.resources.overview_backup_days_ago
import com.fahrnerlabs.nomadtrack.ui.resources.overview_backup_days_ago_stale
import com.fahrnerlabs.nomadtrack.ui.resources.overview_schengen_title
import com.fahrnerlabs.nomadtrack.ui.resources.overview_schengen_next_full
import com.fahrnerlabs.nomadtrack.ui.resources.overview_no_visa_on_file
import com.fahrnerlabs.nomadtrack.ui.resources.overview_no_visa_caption
import com.fahrnerlabs.nomadtrack.ui.resources.comp_schengen_rolling_window
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import com.fahrnerlabs.nomadtrack.ui.components.HeroStat
import com.fahrnerlabs.nomadtrack.ui.components.HeroCard
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.components.AddStaySheet
import com.fahrnerlabs.nomadtrack.ui.components.BannerSeverity
import com.fahrnerlabs.nomadtrack.ui.components.StatCard
import com.fahrnerlabs.nomadtrack.ui.components.StatusBanner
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
import com.fahrnerlabs.nomadtrack.ui.model.Rule183WindowUi
import com.fahrnerlabs.nomadtrack.ui.model.SchengenUi
import com.fahrnerlabs.nomadtrack.ui.model.VisaPromptUi
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import kotlin.time.Instant
import com.fahrnerlabs.nomadtrack.ui.components.AccountAvatarAction
import com.fahrnerlabs.nomadtrack.ui.components.SkeletonRows
import com.fahrnerlabs.nomadtrack.ui.components.SkeletonList
import com.fahrnerlabs.nomadtrack.ui.components.rememberSkeletonGraceExpired
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.formatRelativeMinutes
import com.fahrnerlabs.nomadtrack.ui.util.periodLabel
import com.fahrnerlabs.nomadtrack.ui.util.projectionLabel
import kotlin.time.Clock

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongParameterList")
// TODO(FAH-613): remove this suppression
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
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onFillGap: (
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant,
        notes: String?,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    // Injectable so previews and screenshot tests pin the "last ping" label.
    clock: Clock = Clock.System,
) {
    var fillPrefill by remember { mutableStateOf<GapUi?>(null) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val graceExpired = rememberSkeletonGraceExpired()
    Scaffold(
        // Frost underlap (brief batch 7): pad only the top; the list draws
    // beneath the translucent nav bar and pads its own bottom instead.
        modifier = modifier
            .padding(top = contentPadding.calculateTopPadding())
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(stringResource(Res.string.overview_title))
                        val headlineCountry = state.pendingStay?.countryName
                            ?: state.currentStay?.countryName
                        headlineCountry?.let { name ->
                            Text(
                                text = stringResource(Res.string.overview_in_country, name),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    AccountAvatarAction(
                        onProfileClick = onProfileClick,
                        onSettingsClick = onSettingsClick,
                    )
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
    if (state.isLoading) {
        // First emission hasn't landed yet — show the skeleton rather than the
        // "waiting for the first ping" empty state, which reads as data loss.
        SkeletonList(contentPadding = innerPadding)
    } else {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = innerPadding.plusBottom(contentPadding.calculateBottomPadding() + 16.dp),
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
                    clock = clock,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Rule183Card(
                        rule = state.rule183,
                        onClick = on183DayCardClick,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.schengenApplies) {
                        SchengenCard(
                            schengen = state.schengen,
                            onClick = onSchengenCardClick,
                            modifier = Modifier.weight(1f),
                        )
                    }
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
                        text = stringResource(Res.string.overview_unfilled_days_title),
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
                    text = stringResource(Res.string.overview_recent_stays_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        if (state.recentStays.isEmpty() && !graceExpired) {
            item { SkeletonRows(count = 3, modifier = Modifier.padding(vertical = 8.dp)) }
        }
        items(state.recentStays, key = { it.id }) { stay ->
            Column(Modifier.animateItem()) {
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
            Box(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                OutlinedButton(onClick = onSeeAllStaysClick) {
                    Text(stringResource(Res.string.overview_see_all_stays))
                }
            }
        }
    }
    }
    }

    fillPrefill?.let { gap ->
        var fillError by remember(gap) { mutableStateOf<String?>(null) }
        val saveFailed = stringResource(Res.string.overview_save_failed)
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
                            fillError = result.exceptionOrNull()?.message ?: saveFailed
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
    val headline = when (visa.daysRemaining) {
        0 -> stringResource(Res.string.overview_visa_expires_today, visa.countryName)
        1 -> stringResource(Res.string.overview_visa_expires_tomorrow, visa.countryName)
        else -> stringResource(Res.string.overview_visa_expires_in_days, visa.countryName, visa.daysRemaining)
    }
    StatusBanner(
        lead = Icons.Outlined.Badge,
        title = headline,
        subtitle = if (visa.moreCount > 0) {
            stringResource(Res.string.overview_visa_more_expiring, visa.moreCount)
        } else {
            stringResource(Res.string.overview_visa_check_options)
        },
        severity = BannerSeverity.WARNING,
        onClick = onClick,
    )
}

@Composable
private fun WeakDaysRow(count: Int, lookbackDays: Int, onClick: () -> Unit) {
    StatusBanner(
        lead = Icons.Outlined.WarningAmber,
        title = pluralStringResource(Res.plurals.overview_weak_days_title, count, count, lookbackDays),
        subtitle = stringResource(Res.string.overview_weak_days_subtitle),
        severity = BannerSeverity.WARNING,
        onClick = onClick,
    )
}

@Composable
private fun BackupStatusRow(status: BackupStatusUi, onClick: () -> Unit) {
    // Only "never backed up" is critical (design brief §4) — a stale backup is
    // a reminder, not an emergency.
    val severity = when (status.severity) {
        BackupSeverity.NEVER -> BannerSeverity.CRITICAL
        BackupSeverity.STALE, BackupSeverity.AGING -> BannerSeverity.WARNING
        BackupSeverity.FRESH -> BannerSeverity.INFO
    }
    val ageDays = status.ageDays
    val title = when {
        ageDays == null -> stringResource(Res.string.overview_backup_never)
        ageDays == 0 -> stringResource(Res.string.overview_backup_today)
        ageDays == 1 -> stringResource(Res.string.overview_backup_yesterday)
        ageDays < 30 -> pluralStringResource(Res.plurals.overview_backup_days_ago, ageDays, ageDays)
        else -> stringResource(Res.string.overview_backup_days_ago_stale, ageDays)
    }
    StatusBanner(
        lead = if (severity == BannerSeverity.INFO) Icons.Outlined.Archive else Icons.Outlined.WarningAmber,
        title = title,
        severity = severity,
        onClick = onClick,
    )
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
                    text = pluralStringResource(Res.plurals.overview_gap_unfilled_days, gap.dayCount, gap.dayCount),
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
                text = stringResource(Res.string.overview_gap_fill),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun CurrentStayCard(
    currentStay: CurrentStayUi?,
    onCountryClick: (String) -> Unit,
    clock: Clock,
) {
    if (currentStay == null) {
        HeroCard(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            leading = {
                Icon(
                    imageVector = Icons.Outlined.Radar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(32.dp),
                )
            },
            center = {
                Text(
                    text = stringResource(Res.string.overview_waiting_first_fix),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(Res.string.overview_waiting_caption),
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
            val since = stringResource(Res.string.overview_since, formatDayMonth(currentStay.sinceEpochMs))
            val sinceLabel = buildString {
                currentStay.cityLabel?.let { append(it).append(" · ") }
                append(since)
            }
            Text(text = sinceLabel, style = MaterialTheme.typography.bodyMedium)
            currentStay.lastPingEpochMs?.let { ping ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        Res.string.overview_last_ping,
                        formatRelativeMinutes(ping, clock.now().toEpochMilliseconds()),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        },
        trailing = { HeroStat(value = currentStay.daysInCountry.toString(), label = stringResource(Res.string.overview_days_label)) },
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
                    text = stringResource(Res.string.overview_detected_in, pending.countryName),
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

@Composable
private fun pendingStayProgress(pending: PendingStayUi): String {
    val elapsedH = (pending.elapsedMs / 3_600_000L).coerceAtLeast(0)
    val minH = pending.minDurationMs / 3_600_000L
    return stringResource(
        Res.string.overview_confirming_stay,
        pending.pingCount,
        pending.minPings,
        elapsedH,
        minH,
    )
}

@Composable
private fun Rule183Card(rule: Rule183Ui, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val windowLabel = when (val w = rule.window) {
        is Rule183WindowUi.Country -> {
            val period = periodLabel(w.period)
            if (w.isHome) {
                "${w.countryCode} · ${stringResource(Res.string.overview_rule183_home)} · $period"
            } else {
                "${w.countryCode} · $period"
            }
        }
        Rule183WindowUi.NoHomeCountry -> stringResource(Res.string.overview_rule183_set_home)
        Rule183WindowUi.Empty -> "—"
    }
    val projection = projectionLabel(
        projection = rule.projection,
        period = (rule.window as? Rule183WindowUi.Country)?.period,
        threshold = rule.threshold,
    )
    val caption = buildString {
        append(windowLabel)
        append('\n')
        append(projection.orEmpty())
    }
    StatCard(
        title = stringResource(Res.string.overview_rule183_title),
        valueLabel = "${rule.daysInWindow} / ${rule.threshold}",
        ratio = rule.ratio,
        caption = caption,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun SchengenCard(schengen: SchengenUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val windowLabel = stringResource(Res.string.comp_schengen_rolling_window)
    val nextFullLabel = schengen.nextFullAllowanceEpochMs?.let { epochMs ->
        stringResource(Res.string.overview_schengen_next_full, formatDayMonth(epochMs))
    }
    val caption = buildString {
        append(windowLabel)
        append('\n')
        append(nextFullLabel.orEmpty())
    }
    StatCard(
        title = stringResource(Res.string.overview_schengen_title),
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
                    text = stringResource(Res.string.overview_no_visa_on_file, prompt.countryName),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(Res.string.overview_no_visa_caption),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Suppress("UnusedPrivateMember")
// TODO(FAH-613): remove this suppression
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
        onProfileClick = {},
        onSettingsClick = {},
        onFillGap = { _, _, _, _, _ -> },
        clock = OverviewSampleData.clock,
    )
}
