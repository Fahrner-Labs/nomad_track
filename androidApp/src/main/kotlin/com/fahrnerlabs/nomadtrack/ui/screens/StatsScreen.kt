package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.localizedShortMonthName
import com.fahrnerlabs.nomadtrack.domain.usecase.STATS_CHARTS_MIN_RECORDED_DAYS
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.chartsAvailable
import com.fahrnerlabs.nomadtrack.ui.components.AddStaySheet
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadgeDefaults
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.components.StayFormActions
import com.fahrnerlabs.nomadtrack.ui.components.StayFormState
import com.fahrnerlabs.nomadtrack.ui.model.CountryStatUi
import com.fahrnerlabs.nomadtrack.ui.model.MonthStatUi
import com.fahrnerlabs.nomadtrack.ui.model.StatsUiState
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.periodLabel
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    state: StatsUiState,
    busy: Boolean,
    actions: StatsScreenActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var addStayOpen by remember { mutableStateOf(false) }
    Scaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.stats_title))
                        if (state.isLoading) {
                            GreyBlock(
                                width = 120,
                                height = 12,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        } else {
                            state.period?.let { period ->
                                Text(
                                    text = periodLabel(period),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = actions.onBack,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.stats_back),
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> StatsLoadingContent(
                contentPadding = innerPadding,
                modifier = Modifier.fillMaxSize(),
            )
            state.countries.isEmpty() -> StatsEmptyState(
                onAddPastStayClick = { addStayOpen = true },
                onCheckTrackingClick = actions.onCheckTrackingClick,
                contentPadding = innerPadding,
                modifier = Modifier.fillMaxSize(),
            )
            else -> StatsContent(
                state = state,
                contentPadding = innerPadding,
            )
        }
    }

    if (addStayOpen) {
        var submitError by remember(addStayOpen) { mutableStateOf<String?>(null) }
        val saveFailed = stringResource(R.string.stats_save_failed)
        AddStaySheet(
            state = StayFormState(
                busy = busy,
                stateKey = "stats-add-stay",
                currentOpenStayCountry = state.currentOpenStayCountry,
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
private fun StatsContent(
    state: StatsUiState,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding.plusBottom(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "summary") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                StatsSummaryCard(state = state)
            }
        }
        item(key = "countries-title") {
            SectionLabel(
                text = stringResource(R.string.stats_days_by_country),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        item(key = "countries") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                if (state.countries.isEmpty()) {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.nomadColors.card,
                            contentColor = MaterialTheme.nomadColors.ink,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.stats_empty_countries),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.nomadColors.muted,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    StatsCountriesCard(countries = state.countries)
                }
            }
        }
        if (chartsAvailable(state.recordedDays)) {
            item(key = "months-title") {
                SectionLabel(
                    text = stringResource(R.string.stats_days_per_month),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            item(key = "months-chart") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    StatsMonthlyChartCard(months = state.daysByMonth)
                }
            }
        }
    }
}

@Composable
private fun StatsSummaryCard(
    state: StatsUiState,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val littleData = !chartsAvailable(state.recordedDays)
    Card(
        modifier = modifier.fillMaxWidth().testTag("stats_summary"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            if (littleData) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    StatsFigure(
                        label = stringResource(R.string.stats_countries_label),
                        value = state.countriesVisited.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    StatsFigure(
                        label = stringResource(R.string.stats_days_recorded_label),
                        value = state.totalDaysTracked.toString(),
                        unit = stringResource(R.string.stats_days_unit),
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = {
                        (state.recordedDays.toFloat() / STATS_CHARTS_MIN_RECORDED_DAYS).coerceIn(0f, 1f)
                    },
                    color = colors.muted,
                    trackColor = colors.track,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .testTag("stats_little_progress"),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(
                        R.string.stats_little_data_sentence,
                        state.recordedDays,
                        STATS_CHARTS_MIN_RECORDED_DAYS,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    StatsFigure(
                        label = stringResource(R.string.stats_countries_label),
                        value = state.countriesVisited.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    StatsFigure(
                        label = stringResource(R.string.stats_days_recorded_label),
                        value = state.totalDaysTracked.toString(),
                        unit = stringResource(R.string.stats_days_unit),
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    StatsFigure(
                        label = stringResource(R.string.stats_border_crossings_label),
                        value = state.borderCrossings.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    StatsFigure(
                        label = stringResource(R.string.stats_longest_stay_label),
                        value = state.longestStayDays.toString(),
                        unit = stringResource(R.string.stats_days_unit),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsFigure(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
) {
    val colors = MaterialTheme.nomadColors
    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = colors.muted,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
            )
            if (unit != null) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun StatsCountriesCard(
    countries: List<CountryStatUi>,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink),
    ) {
        Column {
            countries.forEachIndexed { index, country ->
                if (index > 0) {
                    HorizontalDivider(color = colors.line)
                }
                StatsCountryRow(country = country)
            }
        }
    }
}

@Composable
private fun StatsCountryRow(
    country: CountryStatUi,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val warning = country.level == StatusLevel.WARNING
    val loud = warning && country.isLoud
    val container = when {
        loud -> colors.warningLoudFill
        warning -> colors.warningCalmTint
        else -> colors.card
    }
    val figureColor = if (warning) colors.warning else colors.ink
    val unitColor = if (warning) colors.warning else colors.muted
    val barColor = if (warning) colors.warning else colors.muted
    val rowModifier = modifier
        .fillMaxWidth()
        .background(container)
        .testTag(if (loud) "stats_country_warning" else "stats_country_row")
        .padding(horizontal = 16.dp, vertical = 12.dp)
    Column(modifier = rowModifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CountryBadge(
                countryCode = country.countryCode,
                size = CountryBadgeDefaults.rowSize,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = country.countryName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (warning) colors.warning else colors.ink,
                )
                if (warning) {
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = colors.warning,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = countryWarningLine(country),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.warning,
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = country.days.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = figureColor,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.stats_days_unit),
                    style = MaterialTheme.typography.bodyMedium,
                    color = unitColor,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { country.ratio },
            color = barColor,
            trackColor = colors.track,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
        )
    }
}

@Composable
private fun countryWarningLine(country: CountryStatUi): String {
    val daysLeft = country.threshold - country.days
    return if (daysLeft <= 0) {
        stringResource(R.string.stats_limit_reached, country.days, country.threshold)
    } else {
        pluralStringResource(R.plurals.stats_warning_days_left, daysLeft, daysLeft)
    }
}

@Composable
private fun StatsMonthlyChartCard(
    months: List<MonthStatUi>,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val highest = months.maxOfOrNull { it.days } ?: 0
    val average = if (months.isEmpty()) 0 else (months.sumOf { it.days }.toFloat() / months.size).roundToInt()
    val description = stringResource(R.string.stats_month_chart_description, average, highest)
    val averageLabel = stringResource(R.string.stats_chart_average, average)
    val firstMonthLabel = months.firstOrNull()?.let { monthLabel(it.month) }.orEmpty()
    val lastMonthLabel = months.lastOrNull()?.let { monthLabel(it.month) }.orEmpty()
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(
        color = colors.muted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
    )
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .height(160.dp)
                .testTag("stats_month_chart")
                .semantics { contentDescription = description },
        ) {
            val left = 32.dp.toPx()
            val right = size.width - 6.dp.toPx()
            val top = 12.dp.toPx()
            val bottom = size.height - 24.dp.toPx()
            val plotWidth = (right - left).coerceAtLeast(1f)
            val plotHeight = (bottom - top).coerceAtLeast(1f)
            val maxValue = maxOf(highest, average, 1).toFloat()

            fun yOf(value: Float): Float =
                bottom - plotHeight * (value / maxValue).coerceIn(0f, 1f)

            val axisWidth = 1.dp.toPx()
            drawLine(
                color = colors.line,
                start = Offset(left, top),
                end = Offset(left, bottom),
                strokeWidth = axisWidth,
            )
            drawLine(
                color = colors.line,
                start = Offset(left, bottom),
                end = Offset(right, bottom),
                strokeWidth = axisWidth,
            )

            val slot = plotWidth / months.size.coerceAtLeast(1)
            val barWidth = slot * 0.55f
            val barRadius = CornerRadius(3.dp.toPx())
            months.forEachIndexed { index, month ->
                if (month.days <= 0) return@forEachIndexed
                val barHeight = plotHeight * (month.days / maxValue).coerceIn(0f, 1f)
                val x = left + index * slot + (slot - barWidth) / 2f
                drawRoundRect(
                    color = colors.muted,
                    topLeft = Offset(x, bottom - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = barRadius,
                )
            }

            val averageY = yOf(average.toFloat())
            drawLine(
                color = colors.ink,
                start = Offset(left, averageY),
                end = Offset(right, averageY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(4.dp.toPx(), 4.dp.toPx()),
                    0f,
                ),
            )

            fun drawLabel(
                text: String,
                x: Float,
                y: Float,
                alignRight: Boolean = false,
            ) {
                if (text.isEmpty()) return
                val layout = textMeasurer.measure(text, labelStyle)
                val offsetX = if (alignRight) x - layout.size.width else x
                drawText(layout, topLeft = Offset(offsetX, y))
            }

            drawLabel(
                text = maxOf(highest, 1).toString(),
                x = left - 6.dp.toPx(),
                y = top - 6.dp.toPx(),
                alignRight = true,
            )
            drawLabel(
                text = "0",
                x = left - 6.dp.toPx(),
                y = bottom - 8.dp.toPx(),
                alignRight = true,
            )
            drawLabel(firstMonthLabel, left, bottom + 6.dp.toPx())
            drawLabel(lastMonthLabel, right, bottom + 6.dp.toPx(), alignRight = true)
            drawLabel(
                text = averageLabel,
                x = right,
                y = (averageY - 16.dp.toPx()).coerceAtLeast(2.dp.toPx()),
                alignRight = true,
            )
        }
    }
}

private fun monthLabel(month: Int): String =
    localizedShortMonthName(month) ?: month.toString()

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatsEmptyState(
    onAddPastStayClick: () -> Unit,
    onCheckTrackingClick: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = modifier
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Text(
                    text = stringResource(R.string.stats_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    color = colors.ink,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.stats_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                )
                Spacer(Modifier.height(16.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Button(
                        onClick = onAddPastStayClick,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.stats_empty_add_past_stay))
                    }
                    TextButton(
                        onClick = onCheckTrackingClick,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.stats_empty_check_tracking))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsLoadingContent(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val loadingLabel = stringResource(R.string.stats_loading)
    Column(
        modifier = modifier
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("stats_loading")
            .semantics { contentDescription = loadingLabel },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    LoadingFigure(modifier = Modifier.weight(1f))
                    LoadingFigure(modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    LoadingFigure(modifier = Modifier.weight(1f))
                    LoadingFigure(modifier = Modifier.weight(1f))
                }
            }
        }
        SectionLabel(text = stringResource(R.string.stats_days_by_country))
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                repeat(3) { index ->
                    if (index > 0) Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GreyBlock(modifier = Modifier.size(40.dp), height = 40, circle = true)
                        Column(modifier = Modifier.weight(1f)) {
                            GreyBlock(width = 120, height = 14)
                            Spacer(Modifier.height(10.dp))
                            GreyBlock(modifier = Modifier.fillMaxWidth(), height = 8)
                        }
                        GreyBlock(width = 44, height = 22)
                    }
                }
            }
        }
        SectionLabel(text = stringResource(R.string.stats_days_per_month))
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink),
        ) {
            Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                GreyBlock(modifier = Modifier.fillMaxWidth(), height = 140)
            }
        }
    }
}

@Composable
private fun LoadingFigure(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        GreyBlock(width = 80, height = 11)
        Spacer(Modifier.height(8.dp))
        GreyBlock(width = 64, height = 28)
    }
}

@Composable
private fun GreyBlock(
    modifier: Modifier = Modifier,
    width: Int = 0,
    height: Int,
    circle: Boolean = false,
) {
    val colors = MaterialTheme.nomadColors
    val base = if (width > 0) modifier.width(width.dp) else modifier
    Box(
        modifier = base
            .height(height.dp)
            .clip(if (circle) CircleShape else RoundedCornerShape(6.dp))
            .background(colors.track),
    )
}
