package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.ui.model.RecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.StayWeakDaysUi
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.formatDateRange
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

private val StayTitleStyle = TextStyle(
    fontSize = 16.sp,
    lineHeight = 21.sp,
    fontWeight = FontWeight.Medium,
)

private val StaySubStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 17.5.sp,
)

private val StayTagStyle = TextStyle(
    fontSize = 11.sp,
    lineHeight = 14.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.4.sp,
)

private val StayWeakLineStyle = TextStyle(
    fontSize = 14.sp,
    lineHeight = 18.2.sp,
    fontWeight = FontWeight.SemiBold,
)

/**
 * One stay as the kit list card (docs/design/FAH-707/mockup.html `stays`): flag, name,
 * date range and days, confidence tag; in the Needs attention filter the weak-days line.
 */
@Composable
@Suppress("LongParameterList")
fun StayRow(
    stay: RecentStayUi,
    modifier: Modifier = Modifier,
    weakDays: StayWeakDaysUi? = null,
    showWeakDays: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.nomadColors
    val shape = RoundedCornerShape(16.dp)
    val cardModifier = modifier
        .fillMaxWidth()
        .testTag("stay_row_${stay.id}")
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CountryBadge(
                countryCode = stay.countryCode,
                size = CountryBadgeDefaults.rowSize,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stay.countryName,
                    style = StayTitleStyle,
                    color = colors.ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stayMetaLine(stay),
                    style = StaySubStyle,
                    color = colors.muted,
                )
                Spacer(Modifier.height(6.dp))
                StayConfidenceTag(confidence = stay.confidence)
                if (showWeakDays && weakDays != null) {
                    Spacer(Modifier.height(8.dp))
                    StayWeakDaysLine(weakDays = weakDays)
                }
            }
            NomadIcon(
                icon = NomadIcons.ChevronRight,
                contentDescription = null,
                tint = colors.muted,
                size = 20.dp,
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = cardModifier,
            shape = shape,
            color = colors.card,
            contentColor = colors.ink,
            border = BorderStroke(1.dp, colors.line),
        ) { content() }
    } else {
        Surface(
            modifier = cardModifier,
            shape = shape,
            color = colors.card,
            contentColor = colors.ink,
            border = BorderStroke(1.dp, colors.line),
        ) { content() }
    }
}

@Composable
private fun stayMetaLine(stay: RecentStayUi): String {
    val zone = TimeZone.currentSystemDefault()
    val nowLabel = stringResource(R.string.comp_now)
    val entryDate = Instant.fromEpochMilliseconds(stay.entryEpochMs).toLocalDateTime(zone).date
    val exitDate = stay.exitEpochMs?.let { epoch ->
        Instant.fromEpochMilliseconds(epoch).toLocalDateTime(zone).date
    }
    val range = if (exitDate == null) {
        "${formatFullDate(entryDate)} – $nowLabel"
    } else {
        formatDateRange(entryDate, exitDate)
    }
    val days = pluralStringResource(R.plurals.stays_days, stay.durationDays, stay.durationDays)
    return "$range · $days"
}

@Composable
private fun StayConfidenceTag(confidence: StayConfidence) {
    val colors = MaterialTheme.nomadColors
    val (container, content) = when (confidence) {
        StayConfidence.VERIFIED, StayConfidence.HIGH -> colors.goodTint to colors.good
        StayConfidence.MEDIUM -> colors.badge to colors.muted
        StayConfidence.LOW -> colors.warningCalmTint to colors.warning
    }
    val label = stringResource(R.string.stays_confidence, confidence.bandLabel())
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(container)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (confidence == StayConfidence.LOW) {
            NomadIcon(
                icon = NomadIcons.StatusWarn,
                contentDescription = null,
                tint = content,
                size = 12.dp,
            )
        }
        Text(text = label, style = StayTagStyle, color = content)
    }
}

@Composable
private fun StayWeakDaysLine(weakDays: StayWeakDaysUi) {
    val colors = MaterialTheme.nomadColors
    val range = formatDateRange(weakDays.firstDate, weakDays.lastDate)
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        NomadIcon(
            icon = NomadIcons.StatusWarn,
            contentDescription = null,
            tint = colors.warning,
            size = 18.dp,
            modifier = Modifier.padding(top = 1.dp),
        )
        Text(
            text = pluralStringResource(
                R.plurals.stays_weak_days,
                weakDays.count,
                weakDays.count,
                range,
            ),
            style = StayWeakLineStyle,
            color = colors.warning,
            modifier = Modifier.weight(1f),
        )
    }
}
