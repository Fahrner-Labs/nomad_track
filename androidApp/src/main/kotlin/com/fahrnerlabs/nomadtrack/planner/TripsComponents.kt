package com.fahrnerlabs.nomadtrack.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.localizedShortMonthName
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.TripVisaStatus
import com.fahrnerlabs.nomadtrack.domain.usecase.isLoud
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadgeDefaults
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.model.PlannedTripUi
import com.fahrnerlabs.nomadtrack.ui.model.PlannerUiState
import com.fahrnerlabs.nomadtrack.ui.model.TripLineUi
import com.fahrnerlabs.nomadtrack.ui.model.TripLoudUi
import com.fahrnerlabs.nomadtrack.ui.model.TripOverlapUi
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import kotlinx.datetime.LocalDate

private val TripTitleStyle = TextStyle(
    fontSize = 16.sp,
    lineHeight = 21.sp,
    fontWeight = FontWeight.Medium,
)
private val TripSubStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 17.5.sp,
)
private val TripLabelStyle = TextStyle(
    fontSize = 12.sp,
    lineHeight = 15.6.sp,
)
private val TripSectionStyle = TextStyle(
    fontSize = 12.sp,
    lineHeight = 15.6.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.4.sp,
)
private val TripLineStyle = TextStyle(
    fontSize = 14.sp,
    lineHeight = 18.2.sp,
)

@Composable
internal fun TripSectionLabel(text: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.nomadColors
    Text(
        text = text.uppercase(),
        style = TripSectionStyle,
        color = colors.muted,
        modifier = modifier.padding(vertical = 4.dp),
    )
}

@Composable
internal fun TripStatusTag(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val colors = MaterialTheme.nomadColors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.badge)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        icon?.let {
            NomadIcon(
                icon = it,
                contentDescription = null,
                tint = colors.muted,
                size = 12.dp,
            )
        }
        Text(
            text = text,
            style = TripLabelStyle.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp,
            ),
            color = colors.muted,
        )
    }
}

@Composable
internal fun TripLevelLine(
    level: StatusLevel,
    text: String,
    modifier: Modifier = Modifier,
    iconOverride: ImageVector? = null,
) {
    val colors = MaterialTheme.nomadColors
    val loud = level.isLoud
    val color = when (level) {
        StatusLevel.DANGER -> colors.danger
        StatusLevel.WARNING -> colors.warning
        StatusLevel.GOOD -> colors.good
        StatusLevel.NORMAL -> colors.muted
    }
    val icon = iconOverride ?: tripStatusIcon(level)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        icon?.let {
            NomadIcon(
                icon = it,
                contentDescription = null,
                tint = color,
                size = 18.dp,
                modifier = Modifier.padding(top = 1.dp),
            )
        }
        Text(
            text = text,
            style = TripLineStyle.copy(fontWeight = if (loud) FontWeight.SemiBold else FontWeight.Normal),
            color = color,
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TripListCard(
    trip: PlannedTripUi,
    onClick: () -> Unit,
    noRecordedDays: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val danger = trip.lines.any { it.level == StatusLevel.DANGER }
    val container = if (danger) colors.dangerCalmTint else colors.card
    val border = if (danger) colors.dangerCalmTint else colors.line
    val hasOverlap = trip.lines.any { it is TripLineUi.Overlap }
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("trip_row_${trip.id}"),
        shape = RoundedCornerShape(16.dp),
        color = container,
        contentColor = colors.ink,
        border = BorderStroke(1.dp, border),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CountryBadge(
                    countryCode = trip.countryCode,
                    size = CountryBadgeDefaults.rowSize,
                )
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TripStatusTag(text = stringResource(R.string.planner_planned_label))
                        if (hasOverlap) {
                            TripStatusTag(
                                text = stringResource(R.string.planner_overlap_tag),
                                icon = NomadIcons.Layers,
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = trip.countryName,
                        style = TripTitleStyle,
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tripDateWithLength(trip.startDate, trip.endDate),
                        style = TripSubStyle,
                        color = colors.muted,
                    )
                }
                NomadIcon(
                    icon = NomadIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.muted,
                    size = 20.dp,
                )
            }
            trip.lines.forEach { line ->
                if (line is TripLineUi.Visa && line.status == TripVisaStatus.NO_VISA_NEEDED) {
                    return@forEach
                }
                TripProjectionLine(line = line, noRecordedDays = noRecordedDays)
            }
        }
    }
}

@Composable
internal fun TripProjectionLine(
    line: TripLineUi,
    noRecordedDays: Boolean,
    modifier: Modifier = Modifier,
) {
    when (line) {
        is TripLineUi.Overlap -> {
            val overlap = line.overlap
            val text = overlapLineText(
                overlap = overlap,
                thisCountryName = line.thisCountryName,
                inEditor = false,
            )
            TripLevelLine(
                level = StatusLevel.NORMAL,
                text = text,
                modifier = modifier,
                iconOverride = NomadIcons.Layers,
            )
        }
        else -> {
            val text = tripLineText(line, noRecordedDays)
            val iconOverride = if (line is TripLineUi.Schengen && line.isNoDataInfo(noRecordedDays)) {
                NomadIcons.Info
            } else {
                null
            }
            val level = if (iconOverride != null) StatusLevel.NORMAL else line.level
            TripLevelLine(
                level = level,
                text = text,
                modifier = modifier.padding(top = 8.dp),
                iconOverride = iconOverride,
            )
        }
    }
}

private fun TripLineUi.Schengen.isNoDataInfo(noRecordedDays: Boolean): Boolean =
    noRecordedDays && daysOver <= 0 && !level.isLoud

@Composable
private fun tripLineText(line: TripLineUi, noRecordedDays: Boolean): String = when (line) {
    is TripLineUi.Visa -> when (line.status) {
        TripVisaStatus.COVERED -> stringResource(R.string.planner_line_visa_valid)
        TripVisaStatus.EXPIRES_BEFORE_TRIP -> stringResource(R.string.planner_line_visa_expires_before)
        TripVisaStatus.NEEDS_VISA -> stringResource(R.string.planner_line_visa_needed)
        TripVisaStatus.NO_VISA_NEEDED -> ""
    }
    is TripLineUi.Schengen -> when {
        noRecordedDays -> stringResource(
            R.string.planner_line_schengen_no_data,
            line.projectedDays,
            line.limit,
        )
        line.daysOver > 0 -> stringResource(
            R.string.planner_line_schengen_over,
            line.projectedDays,
            line.limit,
            line.daysOver,
        )
        else -> stringResource(
            R.string.planner_line_schengen_left,
            line.projectedDays,
            line.limit,
            line.daysLeft.coerceAtLeast(0),
        )
    }
    is TripLineUi.Residency -> if (line.projectedDays >= line.threshold) {
        stringResource(
            R.string.planner_line_residency_limit,
            line.projectedDays,
            line.countryName,
        )
    } else {
        stringResource(
            R.string.planner_line_residency_warning,
            line.projectedDays,
            line.threshold,
        )
    }
    is TripLineUi.Overlap -> overlapLineText(line.overlap, line.thisCountryName, inEditor = false)
}

@Composable
internal fun overlapLineText(
    overlap: TripOverlapUi,
    thisCountryName: String,
    inEditor: Boolean,
): String {
    val otherRange = tripRangeLabel(overlap.otherStartDate, overlap.otherEndDate)
    val overlapRange = tripRangeLabel(overlap.overlapStart, overlap.overlapEnd)
    return when {
        !overlap.thisTripCountsOverlap -> pluralStringResource(
            R.plurals.planner_overlap_earlier,
            overlap.overlapDays,
            overlap.otherCountryName,
            otherRange,
            overlap.overlapDays,
            overlapRange,
            thisCountryName,
            overlap.thisTripDays,
        )
        inEditor && overlap.thisTripStartsLater -> pluralStringResource(
            R.plurals.planner_editor_overlap_later,
            overlap.overlapDays,
            overlap.otherCountryName,
            otherRange,
            overlap.overlapDays,
            overlapRange,
            thisCountryName,
        )
        else -> pluralStringResource(
            R.plurals.planner_overlap_counted,
            overlap.overlapDays,
            overlap.otherCountryName,
            otherRange,
            overlap.overlapDays,
            overlapRange,
            thisCountryName,
        )
    }
}

@Composable
internal fun TripProgressTrack(
    progress: Float,
    fillColor: Color,
    trackColor: Color,
    markerColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .padding(vertical = 3.dp),
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = radius)
        val filled = (size.width * progress.coerceIn(0f, 1f)).coerceAtLeast(0f)
        if (filled > 0f) {
            drawRoundRect(
                color = fillColor,
                size = Size(filled, size.height),
                cornerRadius = radius,
            )
        }
        if (markerColor != Color.Transparent) {
            drawLine(
                color = markerColor,
                start = Offset(size.width - 1.dp.toPx(), -3.dp.toPx()),
                end = Offset(size.width - 1.dp.toPx(), size.height + 3.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
            )
        }
    }
}

@Composable
internal fun TripInfoNotice(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.muted),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            NomadIcon(
                icon = NomadIcons.Info,
                contentDescription = null,
                tint = colors.muted,
                size = 20.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = TripLineStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.ink,
                )
                Text(
                    text = body,
                    style = TripLineStyle,
                    color = colors.ink,
                )
            }
        }
    }
}

@Composable
internal fun TripsLoudCard(
    loud: TripLoudUi,
    actions: PlannerScreenActions,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val container = when (loud.level) {
        StatusLevel.DANGER -> colors.dangerLoudFill
        StatusLevel.WARNING -> colors.warningLoudFill
        StatusLevel.GOOD, StatusLevel.NORMAL -> colors.card
    }
    val statusColor = when (loud.level) {
        StatusLevel.DANGER -> colors.danger
        StatusLevel.WARNING -> colors.warning
        StatusLevel.GOOD -> colors.good
        StatusLevel.NORMAL -> colors.ink
    }
    val levelLabel = tripStatusLabel(loud.level)
    val content = loudContent(loud)
    val actionLabel = loudActionLabel(loud)
    val onAction = loudAction(loud, actions)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("trips_loud")
            .semantics { contentDescription = levelLabel },
        shape = RoundedCornerShape(20.dp),
        color = container,
        contentColor = colors.ink,
    ) {
        Column(modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 16.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tripStatusIcon(loud.level)?.let { icon ->
                    NomadIcon(
                        icon = icon,
                        contentDescription = null,
                        tint = statusColor,
                        size = 22.dp,
                    )
                }
                Text(
                    text = content.title,
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 18.2.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = statusColor,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = content.big,
                    style = TextStyle(
                        fontSize = 34.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.4).sp,
                    ),
                    color = colors.ink,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = content.unit,
                    style = TextStyle(
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = colors.supportingOnLoudFill,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            content.progress?.let { progress ->
                TripProgressTrack(
                    progress = progress,
                    fillColor = statusColor,
                    trackColor = Color.Black.copy(alpha = 0.2f),
                    markerColor = colors.supportingOnLoudFill,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = content.supporting,
                style = TextStyle(fontSize = 14.sp, lineHeight = 19.6.sp),
                color = colors.supportingOnLoudFill,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("trips_loud_action")
                    .clickable(role = Role.Button, onClick = onAction),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = actionLabel,
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 18.2.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.ink,
                )
            }
        }
    }
}

private data class LoudContent(
    val title: String,
    val big: String,
    val unit: String,
    val supporting: String,
    val progress: Float? = null,
)

@Composable
private fun loudContent(loud: TripLoudUi): LoudContent = when (loud) {
    is TripLoudUi.VisaBeforeTrip -> {
        val referenceYear = loud.trip.startDate.year
        LoudContent(
            title = stringResource(R.string.planner_loud_visa_title, loud.trip.countryName),
            big = loud.daysTooLate.toString(),
            unit = pluralStringResource(R.plurals.planner_loud_visa_unit, loud.daysTooLate, loud.daysTooLate),
            supporting = stringResource(
                R.string.planner_loud_visa_sub,
                formatTripDateWithinYear(loud.visaValidUntil, referenceYear),
                formatTripDateWithinYear(loud.trip.startDate, referenceYear),
            ),
        )
    }
    is TripLoudUi.VisaNeeded -> LoudContent(
        title = stringResource(R.string.planner_loud_visa_needed_title, loud.trip.countryName),
        big = loud.daysUntilStart.coerceAtLeast(0).toString(),
        unit = pluralStringResource(
            R.plurals.planner_loud_days_until_trip_unit,
            loud.daysUntilStart,
            loud.daysUntilStart,
        ),
        supporting = stringResource(R.string.planner_loud_visa_needed_sub),
    )
    is TripLoudUi.SchengenAfterTrips -> {
        val range = tripRangeLabel(loud.trip.startDate, loud.trip.endDate)
        val progress = (loud.projectedDays.toFloat() / loud.limit.toFloat()).coerceIn(0f, 1f)
        if (loud.daysOver > 0) {
            LoudContent(
                title = stringResource(R.string.planner_loud_schengen_title),
                big = loud.daysOver.toString(),
                unit = pluralStringResource(R.plurals.planner_loud_days_over_unit, loud.daysOver, loud.daysOver),
                supporting = stringResource(
                    R.string.planner_loud_schengen_over_sub,
                    loud.trip.countryName,
                    range,
                    loud.limit,
                    (loud.breachDate ?: loud.trip.endDate).let(::formatTripDate),
                ),
                progress = progress,
            )
        } else {
            val left = loud.daysLeft.coerceAtLeast(0)
            LoudContent(
                title = stringResource(R.string.planner_loud_schengen_title),
                big = left.toString(),
                unit = pluralStringResource(
                    R.plurals.planner_loud_schengen_unit,
                    left,
                    loud.trip.countryName,
                ),
                supporting = stringResource(
                    R.string.planner_loud_schengen_sub,
                    loud.trip.countryName,
                    range,
                    loud.projectedDays,
                    loud.limit,
                ),
                progress = progress,
            )
        }
    }
    is TripLoudUi.ResidencyLimit -> {
        val left = loud.daysLeft.coerceAtLeast(0)
        if (loud.reached) {
            LoudContent(
                title = stringResource(R.string.planner_loud_residency_title, loud.trip.countryName),
                big = loud.projectedDays.toString(),
                unit = stringResource(R.string.planner_days_unit),
                supporting = stringResource(
                    R.string.planner_line_residency_limit,
                    loud.projectedDays,
                    loud.trip.countryName,
                ),
            )
        } else {
            LoudContent(
                title = stringResource(R.string.planner_loud_residency_title, loud.trip.countryName),
                big = left.toString(),
                unit = pluralStringResource(R.plurals.planner_loud_days_left_unit, left, left),
                supporting = stringResource(
                    R.string.planner_loud_residency_sub,
                    loud.projectedDays,
                    loud.threshold,
                ),
            )
        }
    }
}

@Composable
private fun loudActionLabel(loud: TripLoudUi): String = when (loud) {
    is TripLoudUi.VisaBeforeTrip -> if (loud.visaId != null) {
        stringResource(R.string.planner_open_visa)
    } else {
        stringResource(R.string.planner_open_trip)
    }
    else -> stringResource(R.string.planner_open_trip)
}

private fun loudAction(loud: TripLoudUi, actions: PlannerScreenActions): () -> Unit =
    when (loud) {
        is TripLoudUi.VisaBeforeTrip -> {
            val visaId = loud.visaId
            if (visaId != null) {
                { actions.onVisaClick(visaId) }
            } else {
                { actions.onTripClick(loud.trip.tripId) }
            }
        }
        else -> ({ actions.onTripClick(loud.trip.tripId) })
    }

@Composable
internal fun TripsEmptyState(
    onPlanTripClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 8.dp)
            .padding(top = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.track),
            contentAlignment = Alignment.Center,
        ) {
            NomadIcon(
                icon = NomadIcons.Luggage,
                contentDescription = null,
                tint = colors.muted,
                size = 26.dp,
            )
        }
        Text(
            text = stringResource(R.string.planner_empty_title),
            style = TripTitleStyle,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.planner_empty_body),
            style = TripLineStyle,
            color = colors.muted,
            textAlign = TextAlign.Center,
        )
        NomadButton(
            text = stringResource(R.string.planner_plan_trip),
            onClick = onPlanTripClick,
            modifier = Modifier.testTag("trips_plan_button"),
            leadingIcon = {
                NomadIcon(NomadIcons.Plus, contentDescription = null, size = 18.dp)
            },
        )
    }
}

@Composable
internal fun TripsLoadingContent(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.nomadColors
    val loadingLabel = stringResource(R.string.planner_loading)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .semantics { contentDescription = loadingLabel },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(2) { index ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.line),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TripGreyBlock(modifier = Modifier.size(40.dp), height = 40, circle = true)
                    Column(modifier = Modifier.weight(1f)) {
                        TripGreyBlock(width = if (index == 0) 130 else 100, height = 14)
                        Spacer(Modifier.height(8.dp))
                        TripGreyBlock(modifier = Modifier.fillMaxWidth(0.85f), height = 12)
                    }
                }
            }
        }
    }
}

@Composable
internal fun TripGreyBlock(
    modifier: Modifier = Modifier,
    width: Int = 0,
    height: Int,
    circle: Boolean = false,
) {
    val colors = MaterialTheme.nomadColors
    val widthModifier = if (width > 0) modifier.width(width.dp) else modifier
    Box(
        modifier = widthModifier
            .height(height.dp)
            .clip(if (circle) RoundedCornerShape(50) else RoundedCornerShape(4.dp))
            .background(colors.track),
    )
}

@Composable
internal fun tripStatusLabel(level: StatusLevel): String = stringResource(
    when (level) {
        StatusLevel.GOOD -> R.string.status_level_good
        StatusLevel.NORMAL -> R.string.status_level_normal
        StatusLevel.WARNING -> R.string.status_level_warning
        StatusLevel.DANGER -> R.string.status_level_danger
    },
)

private fun tripStatusIcon(level: StatusLevel): ImageVector? = when (level) {
    StatusLevel.WARNING -> NomadIcons.StatusWarn
    StatusLevel.DANGER -> NomadIcons.StatusDanger
    StatusLevel.GOOD -> NomadIcons.StatusGood
    StatusLevel.NORMAL -> null
}

@Composable
internal fun tripDateWithLength(start: LocalDate, end: LocalDate): String {
    val days = (end.toEpochDays() - start.toEpochDays()).toInt() + 1
    return "${tripRangeLabel(start, end)} · ${pluralStringResource(R.plurals.planner_trip_length, days, days)}"
}

internal fun tripRangeLabel(start: LocalDate, end: LocalDate): String = when {
    start.year == end.year ->
        "${start.day} ${shortMonth(start)} – ${end.day} ${shortMonth(end)} ${end.year}"
    else ->
        "${start.day} ${shortMonth(start)} ${start.year} – " +
            "${end.day} ${shortMonth(end)} ${end.year}"
}

internal fun formatTripDate(date: LocalDate): String =
    "${date.day} ${shortMonth(date)} ${date.year}"

internal fun formatTripDateWithinYear(date: LocalDate, year: Int): String =
    if (date.year == year) "${date.day} ${shortMonth(date)}" else formatTripDate(date)

internal fun shortMonth(date: LocalDate): String =
    localizedShortMonthName(date.month.ordinal + 1) ?: (date.month.ordinal + 1).toString()

internal fun PlannerUiState.hasOverlap(): Boolean =
    trips.any { trip -> trip.lines.any { it is TripLineUi.Overlap } }
