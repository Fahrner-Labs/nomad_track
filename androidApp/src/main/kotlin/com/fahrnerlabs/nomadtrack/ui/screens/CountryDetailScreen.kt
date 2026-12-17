package com.fahrnerlabs.nomadtrack.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.usecase.RESIDENCY_THRESHOLD_DAYS
import com.fahrnerlabs.nomadtrack.domain.usecase.ResidencyProjection
import com.fahrnerlabs.nomadtrack.domain.usecase.StayDateChange
import com.fahrnerlabs.nomadtrack.domain.usecase.StayDateField
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.isLoud
import com.fahrnerlabs.nomadtrack.ui.components.AddStaySheet
import com.fahrnerlabs.nomadtrack.ui.components.Chevron
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadgeDefaults
import com.fahrnerlabs.nomadtrack.ui.components.LoudCard
import com.fahrnerlabs.nomadtrack.ui.components.NoVisaCard
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import com.fahrnerlabs.nomadtrack.ui.components.StayFormActions
import com.fahrnerlabs.nomadtrack.ui.components.StayFormState
import com.fahrnerlabs.nomadtrack.ui.model.CountryDetailStayUi
import com.fahrnerlabs.nomadtrack.ui.model.CountryDetailUiState
import com.fahrnerlabs.nomadtrack.ui.model.CountryVisaSummaryUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayChartUi
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import com.fahrnerlabs.nomadtrack.ui.util.noVisaNeededLabel
import com.fahrnerlabs.nomadtrack.ui.util.periodLabel
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import com.fahrnerlabs.nomadtrack.ui.util.visaTitleLabel
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons

@Composable
fun CountryDetailScreen(
    state: CountryDetailUiState,
    busy: Boolean,
    actions: CountryDetailScreenActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var addStayOpen by remember { mutableStateOf(false) }
    ScreenScaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            CountryHeader(state = state, onBack = actions.onBack)
        },
    ) { innerPadding ->
        when {
            state.isLoading -> CountryLoadingContent(
                contentPadding = innerPadding,
                modifier = Modifier.fillMaxSize(),
            )
            state.isEmpty -> CountryEmptyContent(
                state = state,
                onAddStayClick = { addStayOpen = true },
                contentPadding = innerPadding,
                modifier = Modifier.fillMaxSize(),
            )
            else -> CountryContent(
                state = state,
                actions = actions,
                onAddStayClick = { addStayOpen = true },
                contentPadding = innerPadding,
            )
        }
    }

    if (addStayOpen) {
        var submitError by remember(addStayOpen) { mutableStateOf<String?>(null) }
        val saveFailed = stringResource(R.string.country_save_failed)
        val openStayCountry = state.stays
            .firstOrNull { it.exitEpochMs == null }
            ?.let { state.countryCode }
        AddStaySheet(
            state = StayFormState(
                busy = busy,
                stateKey = "country-add-stay-${state.countryCode}",
                initialCountryCode = state.countryCode,
                currentOpenStayCountry = openStayCountry,
                submitError = submitError,
            ),
            actions = StayFormActions(
                onCancel = { addStayOpen = false },
                onSubmit = { country, entry, exit, notes ->
                    submitError = null
                    actions.onAddStay(country, entry, exit, notes) { result ->
                        if (result.isSuccess) {
                            addStayOpen = false
                        } else {
                            submitError = result.exceptionOrNull()?.message ?: saveFailed
                        }
                    }
                },
            ),
        )
    }
}

@Composable
private fun CountryHeader(
    state: CountryDetailUiState,
    onBack: () -> Unit,
) {
    ScreenHeader.Pushed(
        title = state.countryName,
        onNavigationClick = onBack,
        subtitle = if (state.isLoading) {
            null
        } else {
            state.period?.let { period ->
                stringResource(R.string.country_header_subtitle, periodLabel(period))
            }
        },
        subtitleContent = if (state.isLoading) {
            { SkeletonBlock(width = 150, height = 12) }
        } else {
            null
        },
        titleLeading = {
            CountryBadge(
                countryCode = state.countryCode,
                size = CountryBadgeDefaults.countryHeaderSize,
                contentDescription = null,
                modifier = Modifier.testTag("country_header_flag"),
            )
        },
    )
}

@Composable
private fun CountryContent(
    state: CountryDetailUiState,
    actions: CountryDetailScreenActions,
    onAddStayClick: () -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding.plusBottom(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "limit") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                CountryLimitCard(state = state)
            }
        }
        state.chart?.let { chart ->
            item(key = "chart") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    CountryChartCard(state = state, chart = chart)
                }
            }
        }
        item(key = "stays-title") {
            KitSectionLabel(
                text = stringResource(R.string.country_stays_section, state.stays.size),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        item(key = "stays") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                CountryStaysCard(
                    state = state,
                    onStayClick = actions.onStayClick,
                )
            }
        }
        item(key = "add-stay") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                NomadButton(
                    text = stringResource(R.string.country_add_stay),
                    onClick = onAddStayClick,
                    style = if (state.limitStatus.isLoud) {
                        NomadButtonStyle.Secondary
                    } else {
                        NomadButtonStyle.Primary
                    },
                )
            }
        }
        if (state.isSchengen) {
            item(key = "schengen") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    CountrySchengenCard(state = state)
                }
            }
        }
        item(key = "visas-title") {
            KitSectionLabel(
                text = stringResource(R.string.country_visas_section),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        item(key = "visas") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                CountryVisasSection(
                    state = state,
                    onVisaClick = actions.onVisaClick,
                    onAddVisaClick = actions.onAddVisaClick,
                )
            }
        }
        item(key = "evidence") {
            Text(
                text = pluralStringResource(
                    R.plurals.country_evidence_across_stays,
                    state.evidenceCount,
                    state.evidenceCount,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.nomadColors.muted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun CountryLimitCard(
    state: CountryDetailUiState,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val level = state.limitStatus
    val loud = level.isLoud
    val statusColor = when (level) {
        StatusLevel.WARNING -> colors.warning
        StatusLevel.DANGER -> colors.danger
        StatusLevel.GOOD, StatusLevel.NORMAL -> colors.ink
    }
    val supportingColor = if (loud) colors.supportingOnLoudFill else colors.muted
    val levelLabel = statusLevelLabel(level)
    val limitReached = state.daysThisPeriod >= RESIDENCY_THRESHOLD_DAYS
    val daysLeft = (RESIDENCY_THRESHOLD_DAYS - 1 - state.daysThisPeriod).coerceAtLeast(0)
    val ratio = if (RESIDENCY_THRESHOLD_DAYS > 0) {
        state.daysThisPeriod.toFloat() / RESIDENCY_THRESHOLD_DAYS
    } else {
        0f
    }
    val supportText = when {
        limitReached -> stringResource(
            R.string.country_limit_reached,
            state.daysThisPeriod,
            state.countryName,
        )
        state.chart == null -> stringResource(R.string.country_little_data, state.recordedDays)
        else -> {
            val daysLeftText = pluralStringResource(
                R.plurals.country_limit_days_left,
                daysLeft,
                daysLeft,
            )
            val projectionText = countryProjectionText(state.projection, state.period)
            if (projectionText != null) "$daysLeftText · $projectionText" else daysLeftText
        }
    }
    val cardModifier = modifier
        .fillMaxWidth()
        .testTag("country_limit_card")
        .semantics(mergeDescendants = true) { contentDescription = levelLabel }
    val body: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = state.daysThisPeriod.toString(),
                style = KitFigureStyle,
                color = statusColor,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.country_limit_of_days, RESIDENCY_THRESHOLD_DAYS),
                style = KitFigureUnitStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Normal),
                color = if (loud) statusColor else colors.muted,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        TodayLimitBar(ratio = ratio, level = level, onLoud = loud, showLimitMarker = true)
        Spacer(Modifier.height(10.dp))
        Text(
            text = supportText,
            style = KitBodyStyle,
            color = supportingColor,
            modifier = Modifier.testTag("country_limit_support"),
        )
        if (state.daysLifetime != state.daysThisPeriod) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.country_days_lifetime, state.daysLifetime),
                style = KitSubStyle,
                color = supportingColor,
                modifier = Modifier.testTag("country_limit_lifetime"),
            )
        }
    }
    if (loud) {
        LoudCard(
            label = stringResource(R.string.country_limit_label),
            level = level,
            icon = if (level == StatusLevel.DANGER) NomadIcons.StatusDanger else NomadIcons.StatusWarn,
            modifier = cardModifier,
            content = body,
        )
    } else {
        KitCard(
            modifier = cardModifier,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(
                text = stringResource(R.string.country_limit_label).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = colors.muted,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(8.dp))
            body()
        }
    }
}

@Composable
private fun countryProjectionText(
    projection: ResidencyProjection?,
    period: StatsPeriod?,
): String? = when (projection) {
    is ResidencyProjection.CrossesIn -> stringResource(
        R.string.country_limit_projection_crosses,
        formatDayMonth(projection.date),
    )
    ResidencyProjection.NeverThisYear -> period?.let {
        stringResource(R.string.country_limit_projection_never, periodLabel(it))
    }
    else -> null
}

@Composable
private fun CountryChartCard(
    state: CountryDetailUiState,
    chart: TodayChartUi,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val periodText = state.period?.let { periodLabel(it) }.orEmpty()
    val chartDescription = stringResource(
        R.string.today_chart_description,
        state.daysThisPeriod,
        RESIDENCY_THRESHOLD_DAYS,
    )
    KitCard(
        modifier = modifier.testTag("country_chart_card"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = stringResource(R.string.country_chart_title, periodText).uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = colors.muted,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(6.dp))
        TodayChart(
            chart = chart,
            loud = false,
            description = chartDescription,
        )
    }
}

@Composable
private fun CountryStaysCard(
    state: CountryDetailUiState,
    onStayClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    KitCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
    ) {
        if (state.stays.isEmpty()) {
            Text(
                text = stringResource(R.string.country_no_stays),
                style = KitBodyStyle,
                color = colors.muted,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
            state.stays.forEachIndexed { index, stay ->
                if (index > 0) {
                    HorizontalDivider(color = colors.line)
                }
                CountryStayRow(
                    stay = stay,
                    onClick = { onStayClick(stay.id) },
                )
            }
        }
    }
}

@Composable
private fun CountryStayRow(
    stay: CountryDetailStayUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val nowLabel = stringResource(R.string.comp_now)
    val range = buildString {
        append(formatDayMonth(stay.entryEpochMs))
        append(" – ")
        append(stay.exitEpochMs?.let { formatDayMonth(it) } ?: nowLabel)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
            .testTag("country_stay_row_${stay.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = range,
                style = KitTitleStyle,
                color = colors.ink,
            )
            Spacer(Modifier.height(2.dp))
            when {
                stay.changes.isNotEmpty() -> EditedStayLine(changes = stay.changes)
                stay.isEdited -> {
                    val edited = stringResource(R.string.country_stay_edited)
                    Text(
                        text = "${stayStatusLabel(stay.confidence)} · $edited",
                        style = KitSubStyle,
                        color = colors.muted,
                    )
                }
                else -> Text(
                    text = stayStatusLabel(stay.confidence),
                    style = KitSubStyle,
                    color = colors.muted,
                )
            }
        }
        Text(
            text = stringResource(R.string.country_stay_duration, stay.durationDays),
            style = KitTitleStyle.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
        )
        Chevron()
    }
}

@Composable
private fun EditedStayLine(
    changes: List<StayDateChange>,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val editedLabel = stringResource(R.string.country_stay_edited)
    val rendered = mutableListOf<RenderedStayChange>()
    for (change in changes) {
        val label = stringResource(
            when (change.field) {
                StayDateField.ENTRY -> R.string.country_stay_entered
                StayDateField.EXIT -> R.string.country_stay_departed
            },
        )
        val current = formatDayMonth(change.current)
        val previous = formatDayMonth(change.previous)
        rendered += RenderedStayChange(
            label = label,
            current = current,
            previous = previous,
            spokenWas = stringResource(R.string.country_stay_was, previous),
        )
    }
    val visual = buildAnnotatedString {
        rendered.forEachIndexed { index, change ->
            if (index > 0) append(" · ")
            append(change.label)
            append(' ')
            append(change.current)
            append(' ')
            withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = colors.muted)) {
                append(change.previous)
            }
        }
        append(" · ")
        append(editedLabel)
    }
    val spoken = rendered.joinToString(separator = ". ") { change ->
        "${change.label} ${change.current}, ${change.spokenWas}"
    } + ", $editedLabel"
    Text(
        text = visual,
        style = KitSubStyle,
        color = colors.muted,
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
    )
}

private data class RenderedStayChange(
    val label: String,
    val current: String,
    val previous: String,
    val spokenWas: String,
)

@Composable
private fun stayStatusLabel(confidence: StayConfidence): String = stringResource(
    when (confidence) {
        StayConfidence.VERIFIED -> R.string.country_stay_verified
        StayConfidence.HIGH -> R.string.country_stay_high
        StayConfidence.MEDIUM -> R.string.country_stay_medium
        StayConfidence.LOW -> R.string.country_stay_low
    },
)

@Composable
private fun CountrySchengenCard(
    state: CountryDetailUiState,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val windowLine = stringResource(
        R.string.country_schengen_window,
        state.schengenDaysInWindow ?: 0,
    )
    val nextLine = state.schengenNextFullAllowanceEpochMs?.let { ms ->
        stringResource(R.string.country_schengen_next, formatDayMonth(ms))
    }
    KitCard(
        modifier = modifier.testTag("country_schengen_card"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CountryBadge(
                countryCode = "EU",
                size = CountryBadgeDefaults.rowSize,
                contentDescription = null,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.country_schengen_title),
                    style = KitTitleStyle,
                    color = colors.ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = windowLine,
                    style = KitSubStyle,
                    color = colors.muted,
                )
                if (nextLine != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = nextLine,
                        style = KitSubStyle,
                        color = colors.muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun CountryVisasSection(
    state: CountryDetailUiState,
    onVisaClick: (Long) -> Unit,
    onAddVisaClick: (countryCode: String) -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    val active = state.activeVisa
    if (active != null || state.pastVisas.isNotEmpty()) {
        KitCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
            if (active != null) {
                VisaRow(visa = active, onClick = { onVisaClick(active.id) })
            }
            state.pastVisas.forEachIndexed { index, visa ->
                if (active != null || index > 0) {
                    HorizontalDivider(color = colors.line)
                }
                VisaRow(visa = visa, onClick = { onVisaClick(visa.id) })
            }
        }
    } else {
        val noVisaNeeded = noVisaNeededLabel(state.countryCode, state.citizenships)
        if (noVisaNeeded != null) {
            Text(
                text = noVisaNeeded,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        } else {
            NoVisaCard(
                message = stringResource(R.string.country_no_visa_on_file, state.countryName),
                onAddVisa = { onAddVisaClick(state.countryCode) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun VisaRow(
    visa: CountryVisaSummaryUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
            .testTag("country_visa_row_${visa.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val title = visaTitleLabel(visa.type.displayLabel(), visa.isSchengenScope)
            Text(
                text = title,
                style = KitTitleStyle.copy(
                    fontWeight = if (visa.isActiveNow) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = colors.ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${formatDayMonth(visa.validFromEpochMs)} – ${formatDayMonth(visa.validUntilEpochMs)}",
                style = KitSubStyle,
                color = colors.muted,
            )
        }
        if (visa.isActiveNow) {
            Text(
                text = stringResource(R.string.country_visa_days_left, visa.daysRemaining),
                style = MaterialTheme.typography.labelMedium,
                color = colors.accent,
            )
        }
        Chevron()
    }
}

@Composable
private fun CountryEmptyContent(
    state: CountryDetailUiState,
    onAddStayClick: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        KitEmptyState(
            icon = NomadIcons.MapPin,
            title = stringResource(R.string.country_empty_title, state.countryName),
            body = stringResource(R.string.country_empty_body),
            primaryLabel = stringResource(R.string.country_add_stay),
            onPrimary = onAddStayClick,
        )
    }
}

@Composable
private fun CountryLoadingContent(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    KitLoadingContent(
        testTag = "country_loading",
        modifier = modifier.padding(contentPadding),
    )
}
