package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.usecase.NoSchengenForecastReason
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayDocumentKind
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayLimitKind
import com.fahrnerlabs.nomadtrack.domain.usecase.isLoud
import com.fahrnerlabs.nomadtrack.ui.components.Chevron
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadgeDefaults
import com.fahrnerlabs.nomadtrack.ui.components.IconTile
import com.fahrnerlabs.nomadtrack.ui.components.LoudCard
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.model.CountryDaysUi
import com.fahrnerlabs.nomadtrack.ui.model.CurrentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.DocumentCardUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayChartPointUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayChartUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayForecastUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayItemUi
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.ui.util.periodLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons

@Composable
internal fun TodayHeroCard(
    item: TodayItemUi,
    recordedDays: Int,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val loud = item.level.isLoud
    val levelLabel = statusLevelLabel(item.level)
    val statusColor = when (item.level) {
        StatusLevel.DANGER -> colors.danger
        StatusLevel.WARNING -> colors.warning
        else -> colors.ink
    }
    val title = todayItemTitle(item)
    val figure = todayHeroFigure(item)
    val icon = statusIcon(item.level)
    val heroModifier = modifier
        .fillMaxWidth()
        .testTag("today_hero")
        .semantics(mergeDescendants = true) { contentDescription = levelLabel }
    if (loud) {
        LoudCard(
            label = title,
            level = item.level,
            icon = icon,
            modifier = heroModifier,
            onClick = onClick,
        ) {
            TodayHeroDetails(
                item = item,
                recordedDays = recordedDays,
                figure = figure,
                loud = true,
                figureColor = statusColor,
                supportingColor = colors.supportingOnLoudFill,
            )
        }
    } else {
        val cardColors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink)
        val body: @Composable ColumnScope.() -> Unit = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = colors.muted,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(8.dp))
                TodayHeroDetails(
                    item = item,
                    recordedDays = recordedDays,
                    figure = figure,
                    loud = false,
                    figureColor = colors.ink,
                    supportingColor = colors.muted,
                )
            }
        }
        if (onClick != null) {
            Card(
                onClick = onClick,
                modifier = heroModifier,
                shape = RoundedCornerShape(16.dp),
                colors = cardColors,
                border = BorderStroke(1.dp, colors.line),
                content = { body() },
            )
        } else {
            Card(
                modifier = heroModifier,
                shape = RoundedCornerShape(16.dp),
                colors = cardColors,
                border = BorderStroke(1.dp, colors.line),
                content = { body() },
            )
        }
    }
}

@Composable
private fun ColumnScope.TodayHeroDetails(
    item: TodayItemUi,
    recordedDays: Int,
    figure: HeroFigure,
    loud: Boolean,
    figureColor: Color,
    supportingColor: Color,
) {
    val colors = MaterialTheme.nomadColors
    val forecastNote = if (item is TodayItemUi.Limit && item.forecast != null) {
        forecastText(item.forecast)
    } else {
        null
    }
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = figure.big,
            style = KitFigureStyle,
            color = figureColor,
        )
        if (figure.unit.isNotBlank()) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = figure.unit,
                style = if (loud) KitFigureUnitStyle else KitFigureUnitStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Normal),
                color = if (loud) figureColor else colors.muted,
                modifier = Modifier.weight(1f).padding(bottom = 4.dp),
            )
        }
    }
    Spacer(Modifier.height(2.dp))
    Text(
        text = figure.supporting,
        style = KitBodyStyle,
        color = supportingColor,
    )
    when {
        item is TodayItemUi.Limit && item.chart != null && recordedDays >= 14 -> {
            Spacer(Modifier.height(12.dp))
            val chartDescription = stringResource(
                R.string.today_chart_description,
                item.daysUsed,
                item.limitDays,
            )
            TodayChart(
                chart = item.chart,
                loud = loud,
                description = if (forecastNote != null) {
                    "$chartDescription. ${forecastNote.text}"
                } else {
                    chartDescription
                },
            )
            if (forecastNote != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = forecastNote,
                    style = KitSubStyle,
                    color = supportingColor,
                    modifier = Modifier.testTag("today_forecast_note"),
                )
            }
        }
        item is TodayItemUi.Limit -> {
            Spacer(Modifier.height(12.dp))
            TodayLimitBar(
                ratio = if (item.limitDays > 0) item.daysUsed.toFloat() / item.limitDays else 0f,
                level = item.level,
                onLoud = loud,
                showLimitMarker = true,
            )
            if (recordedDays < 14) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.schengen_forecast_none_little_data, recordedDays),
                    style = KitBodyStyle,
                    color = supportingColor,
                )
            } else if (forecastNote != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = forecastNote,
                    style = KitSubStyle,
                    color = supportingColor,
                    modifier = Modifier.testTag("today_forecast_note"),
                )
            }
        }
    }
}

@Composable
internal fun TodayQuietItemRow(
    item: TodayItemUi,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val loud = item.level.isLoud
    val levelLabel = statusLevelLabel(item.level)
    val title = todayItemTitle(item)
    val line = todayQuietRowLine(item)
    val icon = statusIcon(item.level)
    val lineColor = when (item.level) {
        StatusLevel.DANGER -> colors.danger
        StatusLevel.WARNING -> colors.warning
        StatusLevel.GOOD -> colors.good
        StatusLevel.NORMAL -> colors.muted
    }
    val container = when (item.level) {
        StatusLevel.DANGER -> colors.dangerCalmTint
        StatusLevel.WARNING -> colors.warningCalmTint
        StatusLevel.GOOD, StatusLevel.NORMAL -> colors.card
    }
    val rowModifier = modifier
        .fillMaxWidth()
        .testTag(if (item is TodayItemUi.Limit) "today_limit_row" else "today_document_row")
        .semantics(mergeDescendants = true) { contentDescription = levelLabel }
    KitCard(
        modifier = rowModifier,
        container = container,
        borderColor = if (container == colors.card) colors.line else container,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (icon != null) {
                NomadIcon(
                    icon = icon,
                    contentDescription = null,
                    tint = lineColor,
                    size = 18.dp,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = KitTitleStyle,
                    color = colors.ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = line,
                    style = KitBodyStyle.copy(
                        fontWeight = if (loud) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = lineColor,
                )
            }
            if (onClick != null) Chevron()
        }
        if (item is TodayItemUi.Limit) {
            Spacer(Modifier.height(8.dp))
            TodayLimitBar(
                ratio = if (item.limitDays > 0) item.daysUsed.toFloat() / item.limitDays else 0f,
                level = item.level,
                showLimitMarker = true,
            )
            val forecast = item.forecast
            if (
                forecast is TodayForecastUi.Unavailable &&
                forecast.reason != NoSchengenForecastReason.NOT_APPLICABLE &&
                forecast.reason != NoSchengenForecastReason.TOO_FEW_RECORDED_DAYS
            ) {
                forecastText(forecast)?.let { note ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.testTag("today_forecast_note"),
                    )
                }
            }
        }
    }
}

@Composable
internal fun TodayAllClearRow(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.nomadColors
    val goodLabel = statusLevelLabel(StatusLevel.GOOD)
    KitCard(
        modifier = modifier
            .testTag("today_all_clear")
            .semantics(mergeDescendants = true) { contentDescription = goodLabel },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NomadIcon(
                icon = NomadIcons.StatusGood,
                contentDescription = null,
                tint = colors.good,
                size = 18.dp,
            )
            Text(
                text = stringResource(R.string.today_all_clear),
                style = KitTitleStyle.copy(fontWeight = FontWeight.Normal),
                color = colors.ink,
            )
        }
    }
}

@Composable
internal fun TodayLimitBar(
    ratio: Float,
    level: StatusLevel,
    modifier: Modifier = Modifier,
    onLoud: Boolean = false,
    showLimitMarker: Boolean = false,
) {
    val colors = MaterialTheme.nomadColors
    val fill = when (level) {
        StatusLevel.DANGER -> colors.danger
        StatusLevel.WARNING -> colors.warning
        StatusLevel.GOOD, StatusLevel.NORMAL -> colors.muted
    }
    val markerColor = if (onLoud) colors.supportingOnLoudFill else colors.ink
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp),
    ) {
        LinearProgressIndicator(
            progress = { ratio.coerceIn(0f, 1f) },
            color = fill,
            trackColor = colors.track,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
        )
        if (showLimitMarker) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val x = size.width - 1.dp.toPx()
                drawLine(
                    color = markerColor,
                    start = androidx.compose.ui.geometry.Offset(x, -4.dp.toPx()),
                    end = androidx.compose.ui.geometry.Offset(x, size.height + 4.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()), 0f),
                )
            }
        }
    }
}

@Composable
internal fun TodaySummaryCard(
    items: List<CountryDaysUi>,
    period: StatsPeriod?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val label = if (period != null) {
        stringResource(R.string.today_days_per_country_period, periodLabel(period))
    } else {
        stringResource(R.string.today_days_per_country)
    }
    val singleColumn = LocalDensity.current.fontScale >= 1.5f
    KitCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = colors.muted,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(14.dp))
        val rows = if (singleColumn) items.map { listOf(it) } else items.chunked(2)
        rows.forEachIndexed { index, row ->
            if (index > 0) Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                row.forEach { item ->
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CountryBadge(
                            countryCode = item.countryCode,
                            size = CountryBadgeDefaults.rowSize,
                        )
                        Column {
                            Text(
                                text = item.countryName.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                color = colors.muted,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = item.days.toString(),
                                    style = KitFigureStyle,
                                    color = colors.ink,
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.today_summary_unit),
                                    style = KitFigureUnitStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Normal),
                                    color = colors.muted,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                )
                            }
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun TodayCurrentStayCard(
    stay: CurrentStayUi,
    onCountryClick: () -> Unit,
    onAddStayClick: () -> Unit,
    modifier: Modifier = Modifier,
    loud: Boolean = false,
) {
    val colors = MaterialTheme.nomadColors
    val sinceLabel = formatDayMonth(stay.sinceEpochMs)
    val sinceLine = stay.cityLabel?.let {
        stringResource(R.string.today_current_stay_since_city, sinceLabel, it)
    } ?: stringResource(R.string.today_current_stay_since, sinceLabel)
    val largeFont = LocalDensity.current.fontScale >= 1.5f
    val addLabel = stringResource(R.string.today_add_stay)
    val addButton: @Composable () -> Unit = {
        NomadButton(
            text = addLabel,
            onClick = onAddStayClick,
            style = if (loud) NomadButtonStyle.Secondary else NomadButtonStyle.Primary,
        )
    }
    val stayText: @Composable () -> Unit = {
        Column {
            Text(
                text = stringResource(R.string.today_current_stay_label).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = colors.muted,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(
                    R.string.today_current_stay_title,
                    stay.countryName,
                    stay.daysInCountry,
                ),
                style = KitTitleStyle,
                color = colors.ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = sinceLine,
                style = KitSubStyle,
                color = colors.muted,
            )
        }
    }
    KitCard(
        modifier = modifier,
        onClick = onCountryClick,
        contentPadding = PaddingValues(16.dp),
    ) {
        if (largeFont) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CountryBadge(
                        countryCode = stay.countryCode,
                        size = CountryBadgeDefaults.currentStaySize,
                    )
                    Column(modifier = Modifier.weight(1f)) { stayText() }
                }
                addButton()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CountryBadge(
                    countryCode = stay.countryCode,
                    size = CountryBadgeDefaults.currentStaySize,
                )
                Column(modifier = Modifier.weight(1f)) { stayText() }
                addButton()
            }
        }
    }
}

@Composable
internal fun TodayDocumentsCard(
    documents: List<DocumentCardUi>,
    onDocumentClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (documents.isEmpty()) return
    val colors = MaterialTheme.nomadColors
    KitCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = stringResource(R.string.today_documents_label).uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = colors.muted,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(4.dp))
        documents.forEachIndexed { index, document ->
            if (index > 0) {
                HorizontalDivider(color = colors.line, modifier = Modifier.padding(vertical = 2.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDocumentClick(document.id) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CountryBadge(
                    countryCode = document.countryCode,
                    size = CountryBadgeDefaults.rowSize,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            R.string.today_title_document,
                            document.type.displayLabel(),
                            document.countryName,
                        ),
                        style = KitTitleStyle,
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(2.dp))
                    val subtitle = when {
                        document.validUntilEpochMs == null ->
                            stringResource(R.string.today_document_no_expiry)
                        document.isExpired ->
                            stringResource(
                                R.string.today_document_expired,
                                formatFullDate(document.validUntilEpochMs),
                            )
                        else ->
                            stringResource(
                                R.string.today_document_valid_until,
                                formatFullDate(document.validUntilEpochMs),
                            )
                    }
                    Text(
                        text = subtitle,
                        style = KitSubStyle,
                        color = if (document.isExpired) colors.danger else colors.muted,
                    )
                }
                Chevron()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TodayEmptyState(
    isTrackingEnabled: Boolean,
    onAddPastStayClick: () -> Unit,
    onCheckTrackingClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KitCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.today_empty_title),
                    style = KitTitleStyle.copy(fontSize = 18.sp, lineHeight = 23.sp),
                    color = colors.ink,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.today_empty_body),
                    style = KitBodyStyle,
                    color = colors.muted,
                )
                Spacer(Modifier.height(16.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    NomadButton(
                        text = stringResource(R.string.today_empty_add_past_stay),
                        onClick = onAddPastStayClick,
                    )
                    NomadButton(
                        text = stringResource(R.string.today_empty_check_tracking),
                        onClick = onCheckTrackingClick,
                        style = NomadButtonStyle.Quiet,
                    )
                }
            }
        }
        KitCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconTile(icon = NomadIcons.MapPin)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (isTrackingEnabled) R.string.today_tracking_on else R.string.today_tracking_off,
                        ),
                        style = KitTitleStyle,
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            if (isTrackingEnabled) R.string.today_tracking_waiting else R.string.today_tracking_off_caption,
                        ),
                        style = KitSubStyle,
                        color = colors.muted,
                    )
                }
            }
        }
    }
}

@Composable
internal fun TodayLoadingContent(modifier: Modifier = Modifier) {
    KitLoadingContent(testTag = "today_loading", modifier = modifier)
}

@Composable
internal fun TodayChart(
    chart: TodayChartUi,
    loud: Boolean,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val lineColor = if (loud) colors.supportingOnLoudFill else colors.muted
    val axisColor = if (loud) colors.supportingOnLoudFill else colors.muted
    val dotColor = colors.ink
    val forecastLineColor = if (loud) colors.supportingOnLoudFill else colors.ink
    val forecastLabelColor = axisColor
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(
        color = axisColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
    )
    val todayLabel = stringResource(R.string.today_chart_today_label)
    val forecastLabel = stringResource(R.string.schengen_forecast_label)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .testTag("today_chart")
            .semantics { contentDescription = description },
    ) {
        val startLayout = textMeasurer.measure(formatChartDate(chart.windowStart), labelStyle)
        val endLayout = textMeasurer.measure(formatChartDate(chart.windowEnd), labelStyle)
        val todayLayout = textMeasurer.measure(todayLabel, labelStyle)
        val limitLayout = textMeasurer.measure(chart.limit.toString(), labelStyle)
        val forecastLabelLayout = textMeasurer.measure(
            forecastLabel,
            labelStyle.copy(color = forecastLabelColor),
        )
        val axisLabelGap = 6.dp.toPx()
        val axisLabelSpacing = 4.dp.toPx()
        val axisLabelHeight = maxOf(startLayout.size.height, endLayout.size.height, todayLayout.size.height)
        val bottomInset = maxOf(24.dp.toPx(), axisLabelHeight + axisLabelGap + 2.dp.toPx())
        val left = maxOf(34.dp.toPx(), limitLayout.size.width + 12.dp.toPx())
        val right = size.width - 6.dp.toPx()
        val hasForecast = chart.forecastPoints.isNotEmpty()
        val top = if (hasForecast) {
            maxOf(26.dp.toPx(), forecastLabelLayout.size.height + 8.dp.toPx())
        } else {
            8.dp.toPx()
        }
        val bottom = size.height - bottomInset
        val plotWidth = (right - left).coerceAtLeast(1f)
        val plotHeight = (bottom - top).coerceAtLeast(1f)
        val startDay = chart.windowStart.toEpochDays()
        val endDay = chart.windowEnd.toEpochDays().coerceAtLeast(startDay + 1)
        val maxValue = (chart.limit * 1.1f).coerceAtLeast(1f)

        fun xOf(date: LocalDate): Float {
            val fraction = (date.toEpochDays() - startDay).toFloat() / (endDay - startDay).toFloat()
            return left + plotWidth * fraction.coerceIn(0f, 1f)
        }

        fun yOf(value: Int): Float {
            val fraction = (value.toFloat() / maxValue).coerceIn(0f, 1f)
            return bottom - plotHeight * fraction
        }

        drawLine(
            color = axisColor,
            start = androidx.compose.ui.geometry.Offset(left, top),
            end = androidx.compose.ui.geometry.Offset(left, bottom),
            strokeWidth = 1.dp.toPx(),
        )
        drawLine(
            color = axisColor,
            start = androidx.compose.ui.geometry.Offset(left, bottom),
            end = androidx.compose.ui.geometry.Offset(right, bottom),
            strokeWidth = 1.dp.toPx(),
        )
        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()), 0f)
        val limitY = yOf(chart.limit)
        drawLine(
            color = axisColor,
            start = androidx.compose.ui.geometry.Offset(left, limitY),
            end = androidx.compose.ui.geometry.Offset(right, limitY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = dash,
        )

        fun drawSeries(points: List<TodayChartPointUi>, color: Color, width: Float, dashed: Boolean, dotAtToday: Boolean) {
            if (points.isEmpty()) return
            val path = androidx.compose.ui.graphics.Path()
            points.forEachIndexed { index, point ->
                val x = xOf(point.date)
                val y = yOf(point.count)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = width,
                    cap = StrokeCap.Round,
                    pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(1.dp.toPx(), 5.dp.toPx()), 0f) else null,
                ),
            )
            if (dotAtToday) {
                val todayPoint = points.lastOrNull { it.date <= chart.today } ?: points.last()
                drawCircle(
                    color = dotColor,
                    radius = 4.dp.toPx(),
                    center = androidx.compose.ui.geometry.Offset(xOf(todayPoint.date), yOf(todayPoint.count)),
                )
            }
        }

        drawSeries(chart.points, lineColor, 2.dp.toPx(), dashed = false, dotAtToday = true)
        if (hasForecast) {
            drawSeries(chart.forecastPoints, forecastLineColor, 2.5.dp.toPx(), dashed = true, dotAtToday = false)
        }

        fun drawLabel(text: String, x: Float, y: Float, alignRight: Boolean = false) {
            val layout = textMeasurer.measure(text, labelStyle)
            val offsetX = if (alignRight) x - layout.size.width else x
            drawText(layout, topLeft = androidx.compose.ui.geometry.Offset(offsetX, y))
        }

        if (hasForecast) {
            drawText(forecastLabelLayout, topLeft = androidx.compose.ui.geometry.Offset(left, 4.dp.toPx()))
            val end = chart.forecastPoints.last()
            val endX = xOf(end.date)
            val endY = yOf(end.count)
            drawCircle(
                color = forecastLineColor,
                radius = 3.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(endX, endY),
            )
            val dateLabel = formatForecastDate(end.date, chart.today)
            val dateLayout = textMeasurer.measure(dateLabel, labelStyle.copy(color = forecastLabelColor))
            val dateY = (endY - 16.dp.toPx()).coerceAtLeast(4.dp.toPx())
            drawText(
                dateLayout,
                topLeft = androidx.compose.ui.geometry.Offset(
                    (endX - 6.dp.toPx() - dateLayout.size.width).coerceAtLeast(left),
                    dateY,
                ),
            )
        }

        val axisLabelTop = bottom + axisLabelGap
        drawLabel(chart.limit.toString(), left - 6.dp.toPx(), limitY - 6.dp.toPx(), alignRight = true)
        drawLabel("0", left - 6.dp.toPx(), bottom - 8.dp.toPx(), alignRight = true)
        val labelPlan = planChartAxisLabels(
            left = left,
            right = right,
            todayX = xOf(chart.today),
            todayWidth = todayLayout.size.width.toFloat(),
            startWidth = startLayout.size.width.toFloat(),
            endWidth = endLayout.size.width.toFloat(),
            gap = axisLabelSpacing,
        )
        if (labelPlan.showStart) {
            drawText(startLayout, topLeft = androidx.compose.ui.geometry.Offset(left, axisLabelTop))
        }
        if (labelPlan.showEnd) {
            drawText(
                endLayout,
                topLeft = androidx.compose.ui.geometry.Offset(right - endLayout.size.width, axisLabelTop),
            )
        }
        drawText(todayLayout, topLeft = androidx.compose.ui.geometry.Offset(labelPlan.todayLeft, axisLabelTop))
    }
}

@Composable
internal fun statusLevelLabel(level: StatusLevel): String = stringResource(
    when (level) {
        StatusLevel.GOOD -> R.string.status_level_good
        StatusLevel.NORMAL -> R.string.status_level_normal
        StatusLevel.WARNING -> R.string.status_level_warning
        StatusLevel.DANGER -> R.string.status_level_danger
    },
)

@Composable
internal fun todayItemTitle(item: TodayItemUi): String = when (item) {
    is TodayItemUi.Limit -> when (item.kind) {
        TodayLimitKind.SCHENGEN -> stringResource(R.string.today_title_schengen)
        TodayLimitKind.RULE_183 -> item.countryName?.let {
            stringResource(R.string.today_title_rule183_country, it)
        } ?: stringResource(R.string.today_title_rule183)
        TodayLimitKind.STAY_PERMISSION -> stringResource(
            R.string.today_title_stay_permission,
            item.countryName ?: item.countryCode.orEmpty(),
        )
    }
    is TodayItemUi.Document -> when (item.kind) {
        TodayDocumentKind.VISA -> stringResource(R.string.today_title_visa, item.countryName)
        TodayDocumentKind.PERSONAL_DOCUMENT -> stringResource(
            R.string.today_title_document,
            item.documentType?.displayLabel().orEmpty(),
            item.countryName,
        )
    }
}

@Composable
private fun todayHeroFigure(item: TodayItemUi): HeroFigure = when (item) {
    is TodayItemUi.Limit -> when {
        item.kind == TodayLimitKind.RULE_183 && item.daysUsed >= item.limitDays -> HeroFigure(
            big = item.daysUsed.toString(),
            unit = stringResource(R.string.today_days_unit),
            supporting = stringResource(
                R.string.today_limit_reached,
                item.daysUsed,
                item.countryName ?: item.countryCode.orEmpty(),
            ),
        )
        item.kind != TodayLimitKind.RULE_183 && item.daysUsed > item.limitDays -> {
            val over = item.daysUsed - item.limitDays
            HeroFigure(
                big = over.toString(),
                unit = pluralStringResource(R.plurals.today_days_over_unit, over),
                supporting = stringResource(
                    R.string.today_overstay_sub,
                    item.daysUsed,
                    item.limitDays,
                ),
            )
        }
        else -> {
            val left = item.daysLeft.coerceAtLeast(0)
            val supporting = when (item.kind) {
                TodayLimitKind.SCHENGEN -> stringResource(
                    R.string.today_schengen_sub,
                    item.daysUsed,
                    item.limitDays,
                )
                TodayLimitKind.RULE_183 -> stringResource(
                    R.string.today_rule183_sub,
                    item.daysUsed,
                    item.limitDays,
                )
                TodayLimitKind.STAY_PERMISSION -> item.entryEpochMs?.let { entryMs ->
                    stringResource(
                        R.string.today_stay_permission_sub,
                        item.daysUsed,
                        item.limitDays,
                        formatDayMonth(entryMs),
                    )
                } ?: stringResource(
                    R.string.today_stay_permission_sub_no_date,
                    item.daysUsed,
                    item.limitDays,
                )
            }
            HeroFigure(
                big = left.toString(),
                unit = pluralStringResource(R.plurals.today_days_left_unit, left),
                supporting = supporting,
            )
        }
    }
    is TodayItemUi.Document -> when {
        item.daysLeft < 0 -> {
            val over = -item.daysLeft
            HeroFigure(
                big = over.toString(),
                unit = pluralStringResource(R.plurals.today_days_ago_unit, over),
                supporting = pluralStringResource(R.plurals.today_expired_days_ago, over, over),
            )
        }
        else -> HeroFigure(
            big = item.daysLeft.toString(),
            unit = pluralStringResource(R.plurals.today_days_until_expiry_unit, item.daysLeft),
            supporting = when {
                item.daysLeft == 0 -> stringResource(R.string.today_expires_today)
                item.validUntilEpochMs != null -> stringResource(
                    R.string.today_valid_until,
                    formatFullDate(item.validUntilEpochMs),
                )
                else -> ""
            },
        )
    }
}

@Composable
private fun todayQuietRowLine(item: TodayItemUi): String = when (item) {
    is TodayItemUi.Limit -> when {
        item.kind == TodayLimitKind.RULE_183 && item.daysUsed >= item.limitDays ->
            stringResource(
                R.string.today_limit_reached,
                item.daysUsed,
                item.countryName ?: item.countryCode.orEmpty(),
            )
        item.kind != TodayLimitKind.RULE_183 && item.daysUsed > item.limitDays -> {
            val over = item.daysUsed - item.limitDays
            pluralStringResource(R.plurals.today_overstay_line, over, over)
        }
        else -> when (item.kind) {
            TodayLimitKind.RULE_183 -> if (item.level.isLoud) {
                stringResource(
                    R.string.today_row_rule183_loud,
                    item.daysLeft.coerceAtLeast(0),
                    item.daysUsed,
                    item.limitDays,
                )
            } else {
                stringResource(R.string.today_row_rule183_normal, item.daysUsed, item.limitDays)
            }
            TodayLimitKind.SCHENGEN -> schengenRowLine(item)
            TodayLimitKind.STAY_PERMISSION -> if (item.level.isLoud) {
                stringResource(
                    R.string.today_row_stay_permission_loud,
                    item.daysLeft.coerceAtLeast(0),
                )
            } else {
                stringResource(
                    R.string.today_row_stay_permission_normal,
                    item.daysUsed,
                    item.limitDays,
                )
            }
        }
    }
    is TodayItemUi.Document -> when {
        item.daysLeft < 0 -> pluralStringResource(R.plurals.today_expired_days_ago, -item.daysLeft, -item.daysLeft)
        item.daysLeft == 0 -> stringResource(R.string.today_expires_today)
        item.validUntilEpochMs != null -> pluralStringResource(
            R.plurals.today_row_expires_in,
            item.daysLeft,
            item.daysLeft,
            formatFullDate(item.validUntilEpochMs),
        )
        else -> stringResource(R.string.today_row_expires_in_no_date, item.daysLeft)
    }
}

@Composable
private fun schengenRowLine(item: TodayItemUi.Limit): String = when (val forecast = item.forecast) {
    is TodayForecastUi.Estimate -> stringResource(
        R.string.schengen_forecast_row,
        item.daysLeft.coerceAtLeast(0),
        formatForecastDate(forecast.limitDate, forecast.today),
    )
    else -> stringResource(
        R.string.today_row_schengen,
        item.daysUsed,
        item.limitDays,
        item.daysLeft.coerceAtLeast(0),
    )
}

@Composable
private fun statusIcon(level: StatusLevel): ImageVector? = when (level) {
    StatusLevel.WARNING -> NomadIcons.StatusWarn
    StatusLevel.DANGER -> NomadIcons.StatusDanger
    StatusLevel.GOOD -> NomadIcons.StatusGood
    StatusLevel.NORMAL -> null
}

internal data class ChartAxisLabelPlan(
    val todayLeft: Float,
    val showStart: Boolean,
    val showEnd: Boolean,
)

/**
 * Places the Today label inside the plot and drops a start or end date label when it would
 * collide with Today (for example the end-of-year label on a calendar-year chart in December).
 */
internal fun planChartAxisLabels(
    left: Float,
    right: Float,
    todayX: Float,
    todayWidth: Float,
    startWidth: Float,
    endWidth: Float,
    gap: Float,
): ChartAxisLabelPlan {
    val maxTodayLeft = (right - todayWidth).coerceAtLeast(left)
    val todayLeft = (todayX - todayWidth / 2f).coerceIn(left, maxTodayLeft)
    val todayRight = todayLeft + todayWidth
    return ChartAxisLabelPlan(
        todayLeft = todayLeft,
        showStart = left + startWidth + gap <= todayLeft,
        showEnd = todayRight + gap <= right - endWidth,
    )
}

private fun formatChartDate(date: LocalDate): String =
    formatDayMonth(LocalDateTime(date, LocalTime(0, 0)))

private fun formatForecastDate(date: LocalDate, today: LocalDate): String {
    val dateTime = LocalDateTime(date, LocalTime(0, 0))
    return if (date.year == today.year) formatDayMonth(dateTime) else formatFullDate(dateTime)
}

@Composable
private fun forecastText(forecast: TodayForecastUi): AnnotatedString? = when (forecast) {
    is TodayForecastUi.Estimate -> {
        val limit = formatForecastDate(forecast.limitDate, forecast.today)
        val text = if (forecast.straightLineDate < forecast.limitDate) {
            stringResource(
                R.string.schengen_forecast_estimate_window,
                limit,
                formatForecastDate(forecast.straightLineDate, forecast.today),
            )
        } else {
            stringResource(R.string.schengen_forecast_estimate, limit)
        }
        boldLead(text, " · ", includeMarker = false)
    }
    is TodayForecastUi.Unavailable -> when (forecast.reason) {
        NoSchengenForecastReason.NOT_APPLICABLE,
        NoSchengenForecastReason.TOO_FEW_RECORDED_DAYS -> null
        NoSchengenForecastReason.NO_CURRENT_STAY ->
            boldLead(stringResource(R.string.schengen_forecast_none_no_current_stay), ". ", includeMarker = true)
        NoSchengenForecastReason.OUTSIDE_AREA ->
            boldLead(stringResource(R.string.schengen_forecast_none_outside), ". ", includeMarker = true)
        NoSchengenForecastReason.LIMIT_ALREADY_REACHED ->
            boldLead(stringResource(R.string.schengen_forecast_none_limit_reached), ". ", includeMarker = true)
        NoSchengenForecastReason.NOT_WITHIN_HORIZON ->
            AnnotatedString(stringResource(R.string.schengen_forecast_none_not_near))
    }
}

private fun boldLead(text: String, marker: String, includeMarker: Boolean): AnnotatedString {
    val index = text.indexOf(marker)
    if (index <= 0) return AnnotatedString(text)
    val leadEnd = if (includeMarker) index + 1 else index
    return buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
            append(text.substring(0, leadEnd))
        }
        append(text.substring(leadEnd))
    }
}

private data class HeroFigure(
    val big: String,
    val unit: String,
    val supporting: String,
)
