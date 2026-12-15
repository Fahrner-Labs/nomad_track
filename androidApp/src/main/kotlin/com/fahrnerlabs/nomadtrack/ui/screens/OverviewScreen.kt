package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayDocumentKind
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayLimitKind
import com.fahrnerlabs.nomadtrack.ui.components.AccountAvatarAction
import com.fahrnerlabs.nomadtrack.ui.components.BannerSeverity
import com.fahrnerlabs.nomadtrack.ui.components.AddStaySheet
import com.fahrnerlabs.nomadtrack.ui.components.Chevron
import com.fahrnerlabs.nomadtrack.ui.components.ConfidenceChip
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadgeDefaults
import com.fahrnerlabs.nomadtrack.ui.components.StayFormActions
import com.fahrnerlabs.nomadtrack.ui.components.StayFormState
import com.fahrnerlabs.nomadtrack.ui.components.StatusBanner
import com.fahrnerlabs.nomadtrack.ui.model.BackupSeverity
import com.fahrnerlabs.nomadtrack.ui.model.BackupStatusUi
import com.fahrnerlabs.nomadtrack.ui.model.GapUi
import com.fahrnerlabs.nomadtrack.ui.model.OverviewUiState
import com.fahrnerlabs.nomadtrack.ui.model.PendingStayUi
import com.fahrnerlabs.nomadtrack.ui.model.RecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayItemUi
import com.fahrnerlabs.nomadtrack.ui.model.VisaPromptUi
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewScreen(
    state: OverviewUiState,
    busy: Boolean,
    actions: OverviewScreenActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    clock: Clock = Clock.System,
) {
    var fillPrefill by remember { mutableStateOf<GapUi?>(null) }
    var addStayOpen by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val nowMs = clock.now().toEpochMilliseconds()
    val dateLabel = formatDayMonth(nowMs)
    val headerSubtitle = when {
        state.recordedDays == 0 -> stringResource(R.string.today_header_day_one, dateLabel)
        state.isTrackingEnabled -> stringResource(R.string.today_header_tracking_on, dateLabel)
        else -> stringResource(R.string.today_header_tracking_off, dateLabel)
    }
    Scaffold(
        modifier = modifier
            .padding(contentPadding)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.overview_title))
                        if (state.isLoading) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .width(120.dp)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.nomadColors.track),
                            )
                        } else {
                            Text(
                                text = headerSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    AccountAvatarAction(
                        onProfileClick = actions.onProfileClick,
                        onSettingsClick = actions.onSettingsClick,
                    )
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> TodayLoadingContent(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
            !state.hasRecordedData() -> TodayEmptyState(
                isTrackingEnabled = state.isTrackingEnabled,
                onAddPastStayClick = { addStayOpen = true },
                onCheckTrackingClick = actions.onCheckTrackingClick,
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
            else -> TodayContent(
                state = state,
                actions = actions,
                onAddStayClick = { addStayOpen = true },
                onGapClick = { gap -> fillPrefill = gap },
                contentPadding = innerPadding,
            )
        }
    }

    val sheetGap = fillPrefill
    if (sheetGap != null || addStayOpen) {
        var submitError by remember(sheetGap, addStayOpen) { mutableStateOf<String?>(null) }
        val saveFailed = stringResource(R.string.overview_save_failed)
        AddStaySheet(
            state = StayFormState(
                busy = busy,
                stateKey = sheetGap?.let { it.startEpochMs to it.endEpochMs } ?: "add-stay",
                initialEntryAt = sheetGap?.let { Instant.fromEpochMilliseconds(it.startEpochMs) },
                initialExitAt = sheetGap?.let { Instant.fromEpochMilliseconds(it.endEpochMs) },
                currentOpenStayCountry = state.currentStay?.countryCode,
                excludeDayMillisUtc = state.coveredDayMillisUtc,
                submitError = submitError,
            ),
            actions = StayFormActions(
                onCancel = {
                    fillPrefill = null
                    addStayOpen = false
                },
                onSubmit = { country, entry, exit, notes ->
                    if (sheetGap != null && exit == null) {
                        fillPrefill = null
                    } else {
                        submitError = null
                        actions.onAddStay(country, entry, exit, notes) { result ->
                            if (result.isSuccess) {
                                fillPrefill = null
                                addStayOpen = false
                            } else {
                                submitError = result.exceptionOrNull()?.message ?: saveFailed
                            }
                        }
                    }
                },
            ),
        )
    }
}

private fun OverviewUiState.hasRecordedData(): Boolean =
    recordedDays > 0 || currentStay != null || recentStays.isNotEmpty() || todayLimits != null

@Composable
private fun TodayContent(
    state: OverviewUiState,
    actions: OverviewScreenActions,
    onAddStayClick: () -> Unit,
    onGapClick: (GapUi) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding.plusBottom(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!state.isTrackingEnabled) {
            item(key = "today-tracking-off") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    StatusBanner(
                        lead = Icons.Outlined.MyLocation,
                        title = stringResource(R.string.today_tracking_off),
                        subtitle = stringResource(R.string.today_tracking_off_setup_body),
                        severity = BannerSeverity.INFO,
                        onClick = actions.onSetupTrackingClick,
                        modifier = Modifier.testTag("today_tracking_off"),
                    )
                }
            }
        }
        val limits = state.todayLimits
        if (limits != null) {
            item(key = "today-hero") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TodayHeroCard(
                        item = limits.hero,
                        recordedDays = state.recordedDays,
                        onClick = limits.hero.action(actions),
                    )
                }
            }
            limits.others.forEachIndexed { index, item ->
                item(key = "today-row-$index") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        TodayQuietItemRow(item = item, onClick = item.action(actions))
                    }
                }
            }
            if (limits.allClear) {
                item(key = "today-all-clear") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        TodayAllClearRow()
                    }
                }
            }
        }
        if (state.daysByCountry.isNotEmpty()) {
            item(key = "today-summary") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TodaySummaryCard(items = state.daysByCountry, period = state.period)
                }
            }
        }
        state.currentStay?.let { stay ->
            item(key = "today-current-stay") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TodayCurrentStayCard(
                        stay = stay,
                        onCountryClick = { actions.onCountryClick(stay.countryCode) },
                        onAddStayClick = onAddStayClick,
                    )
                }
            }
        }
        if (state.documents.isNotEmpty()) {
            item(key = "today-documents") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TodayDocumentsCard(
                        documents = state.documents,
                        onDocumentClick = actions.onPersonalDocumentClick,
                    )
                }
            }
        }
        state.visaPrompt?.let { prompt ->
            item(key = "today-visa-prompt") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    VisaPromptCard(
                        prompt = prompt,
                        onClick = { actions.onAddVisaClick(prompt.countryCode) },
                    )
                }
            }
        }
        state.pendingStay?.let { pending ->
            item(key = "today-pending") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    PendingStayCard(pending = pending)
                }
            }
        }
        state.backupStatus?.let { status ->
            item(key = "today-backup") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    BackupStatusRow(status = status, onClick = actions.onBackupStatusClick)
                }
            }
        }
        if (state.weakDaysCount > 0) {
            item(key = "today-weak-days") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    WeakDaysRow(
                        count = state.weakDaysCount,
                        lookbackDays = state.weakDaysLookbackDays,
                        onClick = actions.onWeakDaysClick,
                    )
                }
            }
        }
        if (state.gaps.isNotEmpty()) {
            item(key = "today-gaps") {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = stringResource(R.string.overview_unfilled_days_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.gaps.forEach { gap ->
                            GapRow(gap = gap, onClick = { onGapClick(gap) })
                        }
                    }
                }
            }
        }
        if (state.recentStays.isNotEmpty()) {
            item(key = "today-recent-stays") {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = stringResource(R.string.overview_recent_stays_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(4.dp))
                    state.recentStays.forEachIndexed { index, stay ->
                        if (index > 0) {
                            HorizontalDivider(color = MaterialTheme.nomadColors.line)
                        }
                        TodayStayRow(stay = stay, onClick = { actions.onStayClick(stay.id) })
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = actions.onSeeAllStaysClick) {
                        Text(stringResource(R.string.overview_see_all_stays))
                    }
                }
            }
        } else {
            item(key = "today-see-all-stays") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    OutlinedButton(onClick = actions.onSeeAllStaysClick) {
                        Text(stringResource(R.string.overview_see_all_stays))
                    }
                }
            }
        }
    }
}

private fun TodayItemUi.action(actions: OverviewScreenActions): (() -> Unit)? = when (this) {
    is TodayItemUi.Limit -> when (kind) {
        TodayLimitKind.SCHENGEN -> actions.onSchengenCardClick
        TodayLimitKind.RULE_183 -> actions.on183DayCardClick
        TodayLimitKind.STAY_PERMISSION -> visaId?.let { id -> { actions.onVisaExpiryClick(id) } }
    }
    is TodayItemUi.Document -> when (kind) {
        TodayDocumentKind.VISA -> { { actions.onVisaExpiryClick(id) } }
        TodayDocumentKind.PERSONAL_DOCUMENT -> { { actions.onPersonalDocumentClick(id) } }
    }
}

@Composable
private fun TodayStayRow(stay: RecentStayUi, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CountryBadge(
            countryCode = stay.countryCode,
            size = CountryBadgeDefaults.rowSize,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stay.countryName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            val nowLabel = stringResource(R.string.comp_now)
            val range = buildString {
                append(formatDayMonth(stay.entryEpochMs))
                append(" – ")
                append(stay.exitEpochMs?.let { formatDayMonth(it) } ?: nowLabel)
            }
            Text(
                text = range,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${stay.durationDays}d",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            ConfidenceChip(stay.confidence)
        }
    }
}

@Composable
private fun VisaPromptCard(prompt: VisaPromptUi, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.nomadColors.card,
            contentColor = MaterialTheme.nomadColors.ink,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CountryBadge(
                countryCode = prompt.countryCode,
                size = CountryBadgeDefaults.rowSize,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.overview_no_visa_on_file, prompt.countryName),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.overview_no_visa_caption),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.nomadColors.muted,
                )
            }
            Chevron()
        }
    }
}

@Composable
private fun PendingStayCard(pending: PendingStayUi) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.nomadColors.card,
            contentColor = MaterialTheme.nomadColors.ink,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CountryBadge(
                countryCode = pending.countryCode,
                size = CountryBadgeDefaults.rowSize,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.overview_detected_in, pending.countryName),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = pendingStayProgress(pending),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.nomadColors.muted,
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
        R.string.overview_confirming_stay,
        pending.pingCount,
        pending.minPings,
        elapsedH,
        minH,
    )
}

@Composable
private fun WeakDaysRow(count: Int, lookbackDays: Int, onClick: () -> Unit) {
    QuietNoticeRow(
        icon = Icons.Outlined.WarningAmber,
        title = pluralStringResource(R.plurals.overview_weak_days_title, count, count, lookbackDays),
        subtitle = stringResource(R.string.overview_weak_days_subtitle),
        accent = MaterialTheme.nomadColors.warning,
        onClick = onClick,
    )
}

@Composable
private fun BackupStatusRow(status: BackupStatusUi, onClick: () -> Unit) {
    val accent: Color
    val icon: ImageVector
    val severity = when (status.severity) {
        BackupSeverity.NEVER -> {
            accent = MaterialTheme.nomadColors.danger
            icon = Icons.Outlined.WarningAmber
            BannerSeverity.CRITICAL
        }
        BackupSeverity.STALE, BackupSeverity.AGING -> {
            accent = MaterialTheme.nomadColors.warning
            icon = Icons.Outlined.WarningAmber
            BannerSeverity.WARNING
        }
        BackupSeverity.FRESH -> {
            accent = MaterialTheme.nomadColors.muted
            icon = Icons.Outlined.Archive
            BannerSeverity.INFO
        }
    }
    val ageDays = status.ageDays
    val title = when {
        ageDays == null -> stringResource(R.string.overview_backup_never)
        ageDays == 0 -> stringResource(R.string.overview_backup_today)
        ageDays == 1 -> stringResource(R.string.overview_backup_yesterday)
        ageDays < 30 -> pluralStringResource(R.plurals.overview_backup_days_ago, ageDays, ageDays)
        else -> stringResource(R.string.overview_backup_days_ago_stale, ageDays)
    }
    QuietNoticeRow(
        icon = icon,
        title = title,
        subtitle = null,
        accent = if (severity == BannerSeverity.INFO) accent else accent,
        onClick = onClick,
    )
}

@Composable
private fun QuietNoticeRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    accent: Color,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (accent == colors.muted) colors.ink else accent,
                )
                subtitle?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                    )
                }
            }
            Chevron()
        }
    }
}

@Composable
private fun GapRow(gap: GapUi, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.nomadColors.card,
            contentColor = MaterialTheme.nomadColors.ink,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pluralStringResource(R.plurals.overview_gap_unfilled_days, gap.dayCount, gap.dayCount),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                val label = if (gap.startEpochMs == gap.endEpochMs) {
                    formatDayMonth(gap.startEpochMs)
                } else {
                    "${formatDayMonth(gap.startEpochMs)} – ${formatDayMonth(gap.endEpochMs)}"
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.nomadColors.muted,
                )
            }
            Text(
                text = stringResource(R.string.overview_gap_fill),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.nomadColors.accent,
            )
        }
    }
}
