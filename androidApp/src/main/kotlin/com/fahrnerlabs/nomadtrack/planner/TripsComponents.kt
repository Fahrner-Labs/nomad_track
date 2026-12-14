package com.fahrnerlabs.nomadtrack.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dangerous
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.localizedShortMonthName
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.TripVisaStatus
import com.fahrnerlabs.nomadtrack.domain.usecase.isLoud
import com.fahrnerlabs.nomadtrack.ui.components.Chevron
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadgeDefaults
import com.fahrnerlabs.nomadtrack.ui.model.PlannedTripUi
import com.fahrnerlabs.nomadtrack.ui.model.TripLineUi
import com.fahrnerlabs.nomadtrack.ui.model.TripLoudUi
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import kotlinx.datetime.LocalDate

@Composable
internal fun TripListCard(
    trip: PlannedTripUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val lengthDays = (trip.endDate.toEpochDays() - trip.startDate.toEpochDays()).toInt() + 1
    val range = tripRangeLabel(trip.startDate, trip.endDate)
    val subtitle = "$range · " +
        pluralStringResource(R.plurals.planner_trip_length, lengthDays, lengthDays)
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().testTag("trip_row_${trip.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CountryBadge(
                    countryCode = trip.countryCode,
                    size = CountryBadgeDefaults.rowSize,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.planner_planned_label).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                        color = colors.muted,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = trip.countryName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                    )
                }
                Chevron()
            }
            trip.lines.forEach { line ->
                if (line is TripLineUi.Visa && line.status == TripVisaStatus.NO_VISA_NEEDED) {
                    return@forEach
                }
                Spacer(Modifier.height(10.dp))
                TripProjectionLine(line)
            }
        }
    }
}

@Composable
private fun TripProjectionLine(line: TripLineUi) {
    val colors = MaterialTheme.nomadColors
    val text = tripLineText(line)
    if (!line.level.isLoud) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
        )
        return
    }
    val color = when (line.level) {
        StatusLevel.DANGER -> colors.danger
        StatusLevel.WARNING -> colors.warning
        StatusLevel.GOOD -> colors.good
        StatusLevel.NORMAL -> colors.muted
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        tripStatusIcon(line.level)?.let { icon ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = color,
        )
    }
}

@Composable
private fun tripLineText(line: TripLineUi): String = when (line) {
    is TripLineUi.Visa -> when (line.status) {
        TripVisaStatus.COVERED -> stringResource(
            R.string.planner_line_visa_valid_until,
            line.visaValidUntil?.let(::formatTripDate).orEmpty(),
        )
        TripVisaStatus.EXPIRES_BEFORE_TRIP -> stringResource(R.string.planner_line_visa_expires_before)
        TripVisaStatus.NEEDS_VISA -> stringResource(R.string.planner_line_visa_needed)
        TripVisaStatus.NO_VISA_NEEDED -> ""
    }
    is TripLineUi.Schengen -> when {
        line.daysOver > 0 -> pluralStringResource(
            R.plurals.planner_line_schengen_breach,
            line.daysOver,
            line.daysOver,
        )
        line.level.isLoud -> stringResource(
            R.string.planner_line_schengen_left,
            line.projectedDays,
            line.limit,
            line.daysLeft.coerceAtLeast(0),
        )
        else -> stringResource(
            R.string.planner_line_schengen,
            line.projectedDays,
            line.limit,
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
        else -> colors.ink
    }
    val levelLabel = tripStatusLabel(loud.level)
    val content = loudContent(loud)
    val actionLabel = loudActionLabel(loud)
    val onAction = loudAction(loud, actions)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("trips_loud")
            .semantics { contentDescription = levelLabel },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = colors.ink),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tripStatusIcon(loud.level)?.let { icon ->
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = content.title.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = statusColor,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = content.big,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = content.unit,
                    style = MaterialTheme.typography.bodyLarge,
                    color = statusColor,
                    modifier = Modifier.padding(bottom = 5.dp),
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = content.supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.supportingOnLoudFill,
            )
            content.levelLine?.let { levelLine ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = levelLine,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor,
                )
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp).testTag("trips_loud_action"),
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
            ) {
                Text(actionLabel)
            }
        }
    }
}

private data class LoudContent(
    val title: String,
    val big: String,
    val unit: String,
    val supporting: String,
    val levelLine: String?,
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
            levelLine = null,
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
        levelLine = null,
    )
    is TripLoudUi.SchengenAfterTrips -> {
        val context = stringResource(
            R.string.planner_loud_schengen_sub,
            loud.trip.countryName,
            tripRangeLabel(loud.trip.startDate, loud.trip.endDate),
            loud.projectedDays,
            loud.limit,
        )
        if (loud.daysOver > 0) {
            LoudContent(
                title = stringResource(R.string.planner_loud_schengen_title),
                big = loud.daysOver.toString(),
                unit = pluralStringResource(R.plurals.planner_loud_days_over_unit, loud.daysOver, loud.daysOver),
                supporting = context,
                levelLine = pluralStringResource(
                    R.plurals.planner_line_schengen_breach,
                    loud.daysOver,
                    loud.daysOver,
                ),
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
                supporting = context,
                levelLine = null,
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
                levelLine = null,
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
                levelLine = null,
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
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Text(
                    text = stringResource(R.string.planner_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    color = colors.ink,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.planner_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.planner_footer_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onPlanTripClick,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("trips_plan_button"),
                ) {
                    Text(stringResource(R.string.planner_plan_trip))
                }
            }
        }
    }
}

@Composable
internal fun TripsLoadingContent(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.nomadColors
    val loadingLabel = stringResource(R.string.planner_loading)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { contentDescription = loadingLabel },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                TripGreyBlock(width = 120, height = 12)
                Spacer(Modifier.height(14.dp))
                TripGreyBlock(width = 150, height = 32)
                Spacer(Modifier.height(10.dp))
                TripGreyBlock(width = 240, height = 14)
            }
        }
        repeat(2) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TripGreyBlock(modifier = Modifier.size(40.dp), height = 40, circle = true)
                    Column(modifier = Modifier.weight(1f)) {
                        TripGreyBlock(width = 60, height = 10)
                        Spacer(Modifier.height(8.dp))
                        TripGreyBlock(width = 140, height = 16)
                        Spacer(Modifier.height(8.dp))
                        TripGreyBlock(width = 180, height = 12)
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
            .clip(if (circle) CircleShape else RoundedCornerShape(6.dp))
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
    StatusLevel.WARNING -> Icons.Outlined.WarningAmber
    StatusLevel.DANGER -> Icons.Outlined.Dangerous
    StatusLevel.GOOD -> Icons.Outlined.CheckCircle
    StatusLevel.NORMAL -> null
}

internal fun tripRangeLabel(start: LocalDate, end: LocalDate): String {
    return when {
        start.year == end.year && start.monthNumber == end.monthNumber ->
            "${start.dayOfMonth} – ${end.dayOfMonth} ${shortMonth(end)} ${end.year}"
        start.year == end.year ->
            "${start.dayOfMonth} ${shortMonth(start)} – ${end.dayOfMonth} ${shortMonth(end)} ${end.year}"
        else ->
            "${start.dayOfMonth} ${shortMonth(start)} ${start.year} – " +
                "${end.dayOfMonth} ${shortMonth(end)} ${end.year}"
    }
}

private fun formatTripDate(date: LocalDate): String =
    "${date.dayOfMonth} ${shortMonth(date)} ${date.year}"

private fun formatTripDateWithinYear(date: LocalDate, year: Int): String =
    if (date.year == year) "${date.dayOfMonth} ${shortMonth(date)}" else formatTripDate(date)

private fun shortMonth(date: LocalDate): String =
    localizedShortMonthName(date.monthNumber) ?: date.monthNumber.toString()
