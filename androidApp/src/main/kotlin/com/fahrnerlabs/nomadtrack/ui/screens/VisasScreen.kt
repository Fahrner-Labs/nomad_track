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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.usecase.DocumentKind
import com.fahrnerlabs.nomadtrack.domain.usecase.ExpiredDocumentState
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.VisasDocumentSource
import com.fahrnerlabs.nomadtrack.domain.usecase.isLoud
import com.fahrnerlabs.nomadtrack.ui.components.Chevron
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadgeDefaults
import com.fahrnerlabs.nomadtrack.ui.components.EmptyState
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.model.VisasDocumentUi
import com.fahrnerlabs.nomadtrack.ui.model.VisasUiState
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import com.fahrnerlabs.nomadtrack.ui.util.visaTitleLabel
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons

@Composable
fun VisasScreen(
    state: VisasUiState,
    actions: VisasScreenActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val colors = MaterialTheme.nomadColors
    val subtitle = when {
        state.isLoading || state.documentCount == 0 -> null
        state.past.isNotEmpty() -> stringResource(
            R.string.visas_summary_active_past,
            state.activeCount,
            state.past.size,
        )
        else -> pluralStringResource(
            R.plurals.visas_document_count,
            state.documentCount,
            state.documentCount,
        )
    }
    ScreenScaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.TopLevel(
                title = stringResource(R.string.visas_title),
                onProfileClick = actions.onProfileClick,
                onSettingsClick = actions.onSettingsClick,
                subtitle = subtitle,
                subtitleContent = if (state.isLoading) {
                    {
                        Box(
                            modifier = Modifier
                                .width(120.dp)
                                .height(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.track),
                        )
                    }
                } else {
                    null
                },
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> VisasLoadingContent(
                contentPadding = innerPadding,
                modifier = Modifier.fillMaxSize(),
            )
            state.documentCount == 0 -> EmptyState(
                icon = NomadIcons.IdCard,
                title = stringResource(R.string.visas_empty_title),
                caption = stringResource(R.string.visas_empty_caption),
                contentPadding = innerPadding.plusBottom(24.dp),
                actionLabel = stringResource(R.string.visas_add),
                onAction = actions.onAddVisaClick,
            )
            else -> VisasContent(
                state = state,
                contentPadding = innerPadding.plusBottom(24.dp),
                onAddVisaClick = actions.onAddVisaClick,
                onDocumentClick = { doc ->
                    when (doc.source) {
                        VisasDocumentSource.VISA -> actions.onVisaClick(doc.id)
                        VisasDocumentSource.PERSONAL_DOCUMENT -> actions.onPersonalDocumentClick(doc.id)
                    }
                },
            )
        }
    }
}

@Composable
private fun VisasContent(
    state: VisasUiState,
    contentPadding: PaddingValues,
    onAddVisaClick: () -> Unit,
    onDocumentClick: (VisasDocumentUi) -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    var pastExpanded by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "visas-add") {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                NomadButton(
                    text = stringResource(R.string.visas_add),
                    onClick = onAddVisaClick,
                    modifier = Modifier.testTag("visas_add_button"),
                    style = if (state.loud != null) {
                        NomadButtonStyle.Secondary
                    } else {
                        NomadButtonStyle.Primary
                    },
                    block = true,
                    leadingIcon = {
                        NomadIcon(
                            icon = NomadIcons.Plus,
                            contentDescription = null,
                            size = 18.dp,
                        )
                    },
                )
            }
        }
        state.loud?.let { doc ->
            item(key = "loud-${doc.source}-${doc.id}") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    VisasLoudCard(doc = doc, onClick = { onDocumentClick(doc) })
                }
            }
        }
        if (state.loud == null && state.sections.isEmpty() && state.past.isNotEmpty()) {
            item(key = "visas-no-active") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("visas_no_active"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.visas_no_active_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink,
                    )
                    Text(
                        text = stringResource(R.string.visas_no_active_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
        state.sections.forEach { section ->
            item(key = "section-${section.kind}") {
                SectionLabel(
                    text = sectionTitle(section.kind),
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = if (state.loud != null) 4.dp else 0.dp,
                    ),
                )
            }
            items(section.documents, key = { "${it.source}-${it.id}" }) { doc ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    VisasDocumentRow(doc = doc, onClick = { onDocumentClick(doc) })
                }
            }
        }
        if (state.past.isNotEmpty()) {
            item(key = "visas-past-toggle") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    VisasPastToggle(
                        count = state.past.size,
                        expanded = pastExpanded,
                        onClick = { pastExpanded = !pastExpanded },
                    )
                }
            }
            if (pastExpanded) {
                items(state.past, key = { "past-${it.source}-${it.id}" }) { doc ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        VisasPastCard(doc = doc, onClick = { onDocumentClick(doc) })
                    }
                }
            }
        }
    }
}

@Composable
private fun VisasPastToggle(
    count: Int,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag("visas_past_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NomadIcon(
            icon = NomadIcons.Archive,
            contentDescription = null,
            tint = colors.muted,
            size = 20.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.visas_past_title, count),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = colors.ink,
            )
            Text(
                text = stringResource(R.string.visas_past_caption),
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
            )
        }
        NomadIcon(
            icon = NomadIcons.ChevronRight,
            contentDescription = null,
            tint = colors.muted,
            size = 20.dp,
            modifier = Modifier.rotate(if (expanded) -90f else 90f),
        )
    }
}

@Composable
private fun VisasPastCard(
    doc: VisasDocumentUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val expiryDate = doc.validUntilEpochMs?.let { formatFullDate(it) }
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("visas_past_card")
            .dashedBorder(colors.line),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = colors.ink),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CountryBadge(
                countryCode = doc.countryCode,
                size = CountryBadgeDefaults.rowSize,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = documentTitle(doc),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.ink,
                )
                if (expiryDate != null) {
                    Text(
                        text = stringResource(R.string.visas_subtitle_expired, expiryDate),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                    )
                }
                Text(
                    text = pastReason(doc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                )
            }
            Chevron()
        }
    }
}

@Composable
private fun pastReason(doc: VisasDocumentUi): String = when (doc.expiredState) {
    ExpiredDocumentState.QUIET_SUPERSEDED -> stringResource(
        when (doc.source) {
            VisasDocumentSource.VISA -> R.string.visas_past_reason_replaced_visa
            VisasDocumentSource.PERSONAL_DOCUMENT -> R.string.visas_past_reason_replaced_document
        },
    )
    ExpiredDocumentState.QUIET_NOT_RELEVANT -> if (doc.isSchengenScope) {
        stringResource(R.string.visas_past_reason_not_schengen)
    } else {
        stringResource(R.string.visas_past_reason_not_here, doc.countryName)
    }
    ExpiredDocumentState.NEEDS_ATTENTION, null -> ""
}

private fun Modifier.dashedBorder(color: Color): Modifier = drawBehind {
    val strokeWidth = 1.dp.toPx()
    val dash = 4.dp.toPx()
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
        style = Stroke(
            width = strokeWidth,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash), 0f),
        ),
    )
}

@Composable
private fun VisasLoudCard(
    doc: VisasDocumentUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val container = when (doc.level) {
        StatusLevel.DANGER -> colors.dangerLoudFill
        StatusLevel.WARNING -> colors.warningLoudFill
        StatusLevel.GOOD, StatusLevel.NORMAL -> colors.card
    }
    val statusColor = when (doc.level) {
        StatusLevel.DANGER -> colors.danger
        StatusLevel.WARNING -> colors.warning
        StatusLevel.GOOD, StatusLevel.NORMAL -> colors.ink
    }
    val figure = loudFigure(doc)
    val stayRatio = stayBarRatio(doc)
    val levelLabel = statusLevelLabel(doc.level)
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("visas_loud_card")
            .semantics(mergeDescendants = true) { contentDescription = levelLabel },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = colors.ink),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                statusIcon(doc.level)?.let { icon ->
                    NomadIcon(
                        icon = icon,
                        contentDescription = null,
                        tint = statusColor,
                        size = 18.dp,
                    )
                }
                Text(
                    text = documentTitle(doc).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = statusColor,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = figure.big,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor,
                )
                if (figure.unit.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = figure.unit,
                        style = MaterialTheme.typography.bodyLarge,
                        color = statusColor,
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = figure.supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.supportingOnLoudFill,
            )
            if (stayRatio != null) {
                Spacer(Modifier.height(12.dp))
                TodayLimitBar(ratio = stayRatio, level = doc.level)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(
                    when (doc.source) {
                        VisasDocumentSource.VISA -> R.string.visas_open_visa
                        VisasDocumentSource.PERSONAL_DOCUMENT -> R.string.visas_open_document
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.accent,
            )
        }
    }
}

@Composable
private fun VisasDocumentRow(
    doc: VisasDocumentUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val tinted = doc.level.isLoud
    val container = when (doc.level) {
        StatusLevel.DANGER -> colors.dangerCalmTint
        StatusLevel.WARNING -> colors.warningCalmTint
        StatusLevel.GOOD, StatusLevel.NORMAL -> colors.card
    }
    val titleColor = when (doc.level) {
        StatusLevel.DANGER -> colors.danger
        StatusLevel.WARNING -> colors.warning
        StatusLevel.GOOD, StatusLevel.NORMAL -> colors.ink
    }
    val subtitleColor = if (tinted) colors.supportingOnLoudFill else colors.muted
    val lineColor = when (doc.level) {
        StatusLevel.DANGER -> colors.danger
        StatusLevel.WARNING -> colors.warning
        StatusLevel.GOOD, StatusLevel.NORMAL -> colors.good
    }
    val levelLabel = statusLevelLabel(doc.level)
    val stayRatio = stayBarRatio(doc)
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("visas_document_row")
            .semantics(mergeDescendants = true) { contentDescription = levelLabel },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = colors.ink),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CountryBadge(
                    countryCode = doc.countryCode,
                    size = CountryBadgeDefaults.rowSize,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = documentTitle(doc),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = titleColor,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = documentSubtitle(doc),
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                    )
                }
                Chevron()
            }
            if (stayRatio != null) {
                Spacer(Modifier.height(12.dp))
                TodayLimitBar(ratio = stayRatio, level = doc.level)
            }
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                statusIcon(doc.level)?.let { icon ->
                    NomadIcon(
                        icon = icon,
                        contentDescription = null,
                        tint = lineColor,
                        size = 18.dp,
                    )
                }
                Text(
                    text = documentStatusLine(doc),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = lineColor,
                )
            }
        }
    }
}

@Composable
private fun VisasLoadingContent(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val loadingLabel = stringResource(R.string.visas_loading)
    Column(
        modifier = modifier
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("visas_loading")
            .semantics(mergeDescendants = true) { contentDescription = loadingLabel },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                GreyBlock(width = 120, height = 11)
                Spacer(Modifier.height(10.dp))
                GreyBlock(width = 150, height = 34)
                Spacer(Modifier.height(10.dp))
                GreyBlock(width = 240, height = 14)
                Spacer(Modifier.height(16.dp))
                GreyBlock(modifier = Modifier.fillMaxWidth(), height = 8)
            }
        }
        repeat(3) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = colors.card, contentColor = colors.ink),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GreyBlock(modifier = Modifier.size(40.dp), height = 40, circle = true)
                    Column(modifier = Modifier.weight(1f)) {
                        GreyBlock(width = 140, height = 14)
                        Spacer(Modifier.height(8.dp))
                        GreyBlock(width = 100, height = 11)
                    }
                }
            }
        }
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

@Composable
private fun sectionTitle(kind: DocumentKind): String = stringResource(
    when (kind) {
        DocumentKind.STAY_PERMISSION -> R.string.visas_section_stay_permission
        DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA -> R.string.visas_section_residence
        DocumentKind.PASSPORT -> R.string.visas_section_passport
        DocumentKind.OTHER_DOCUMENT -> R.string.visas_section_other
    },
)

@Composable
private fun documentTitle(doc: VisasDocumentUi): String {
    val typeLabel = when (doc.source) {
        VisasDocumentSource.VISA -> visaTitleLabel(
            (doc.visaType ?: VisaType.OTHER).displayLabel(),
            doc.isSchengenScope,
        )
        VisasDocumentSource.PERSONAL_DOCUMENT ->
            (doc.personalDocumentType ?: PersonalDocumentType.OTHER).displayLabel()
    }
    return stringResource(R.string.visas_document_title, doc.countryName, typeLabel)
}

@Composable
private fun documentSubtitle(doc: VisasDocumentUi): String {
    val date = doc.validUntilEpochMs?.let { formatFullDate(it) }
    if (doc.kind == DocumentKind.STAY_PERMISSION && doc.maxStayDays != null && date != null) {
        val expired = doc.daysLeft != null && doc.daysLeft < 0
        return if (expired) {
            stringResource(R.string.visas_subtitle_stay_permission_expired, doc.maxStayDays, date)
        } else {
            stringResource(R.string.visas_subtitle_stay_permission, doc.maxStayDays, date)
        }
    }
    return when {
        date == null -> stringResource(R.string.visas_subtitle_no_expiry)
        doc.daysLeft != null && doc.daysLeft < 0 -> stringResource(R.string.visas_subtitle_expired, date)
        doc.level.isLoud -> stringResource(R.string.visas_subtitle_expires, date)
        else -> stringResource(R.string.visas_subtitle_valid_until, date)
    }
}

@Composable
private fun documentStatusLine(doc: VisasDocumentUi): String {
    val stayLeft = stayDaysLeft(doc)
    val stayDriving = stayIsDriving(doc)
    if (stayDriving && stayLeft != null) {
        return if (stayLeft < 0) {
            val over = -stayLeft
            pluralStringResource(R.plurals.visas_overstay, over, over)
        } else {
            pluralStringResource(R.plurals.visas_days_left_stay, stayLeft, stayLeft)
        }
    }
    val days = doc.daysLeft ?: return stringResource(R.string.visas_valid_no_expiry)
    return when {
        days < 0 -> {
            val over = -days
            pluralStringResource(R.plurals.visas_expired_days_ago, over, over)
        }
        days == 0 -> stringResource(R.string.visas_expires_today)
        doc.level == StatusLevel.GOOD -> pluralStringResource(R.plurals.visas_valid_days_left, days, days)
        else -> pluralStringResource(R.plurals.visas_expires_in, days, days)
    }
}

@Composable
private fun loudFigure(doc: VisasDocumentUi): LoudFigure {
    val stayLeft = stayDaysLeft(doc)
    if (stayIsDriving(doc) && stayLeft != null) {
        if (stayLeft < 0) {
            val over = -stayLeft
            return LoudFigure(
                big = over.toString(),
                unit = pluralStringResource(R.plurals.visas_days_over_unit, over),
                supporting = stringResource(
                    R.string.visas_supporting_overstay,
                    doc.daysUsedOnStay ?: 0,
                    doc.maxStayDays ?: 0,
                ),
            )
        }
        val used = doc.daysUsedOnStay ?: 0
        val total = doc.maxStayDays ?: 0
        val supporting = doc.entryEpochMs?.let { entry ->
            stringResource(R.string.visas_supporting_stay, used, total, formatDayMonth(entry))
        } ?: stringResource(R.string.visas_supporting_stay_no_date, used, total)
        return LoudFigure(
            big = stayLeft.toString(),
            unit = pluralStringResource(R.plurals.visas_days_left_stay_unit, stayLeft),
            supporting = supporting,
        )
    }
    val days = doc.daysLeft ?: return LoudFigure(
        big = "",
        unit = "",
        supporting = stringResource(R.string.visas_subtitle_no_expiry),
    )
    return when {
        days < 0 -> {
            val over = -days
            LoudFigure(
                big = over.toString(),
                unit = pluralStringResource(R.plurals.visas_days_ago_unit, over),
                supporting = doc.validUntilEpochMs?.let {
                    stringResource(R.string.visas_supporting_expired_at, formatFullDate(it))
                } ?: stringResource(R.string.visas_subtitle_no_expiry),
            )
        }
        days == 0 -> LoudFigure(
            big = "0",
            unit = pluralStringResource(R.plurals.visas_days_until_expiry_unit, 0),
            supporting = stringResource(R.string.visas_expires_today),
        )
        else -> LoudFigure(
            big = days.toString(),
            unit = pluralStringResource(R.plurals.visas_days_until_expiry_unit, days),
            supporting = doc.validUntilEpochMs?.let {
                stringResource(R.string.visas_supporting_valid_until, formatFullDate(it))
            } ?: pluralStringResource(R.plurals.visas_expires_in, days, days),
        )
    }
}

private fun stayDaysLeft(doc: VisasDocumentUi): Int? {
    val max = doc.maxStayDays ?: return null
    val used = doc.daysUsedOnStay ?: return null
    return max - used
}

private fun stayIsDriving(doc: VisasDocumentUi): Boolean {
    if (doc.kind != DocumentKind.STAY_PERMISSION) return false
    val stayLevel = doc.stayLevel ?: return false
    if (doc.daysUsedOnStay == null) return false
    return doc.expiryLevel <= stayLevel
}

private fun stayBarRatio(doc: VisasDocumentUi): Float? {
    if (doc.kind != DocumentKind.STAY_PERMISSION) return null
    val max = doc.maxStayDays ?: return null
    val used = doc.daysUsedOnStay ?: return null
    return if (max > 0) (used.toFloat() / max).coerceIn(0f, 1f) else null
}

private fun statusIcon(level: StatusLevel): ImageVector? = when (level) {
    StatusLevel.WARNING -> NomadIcons.StatusWarn
    StatusLevel.DANGER -> NomadIcons.StatusDanger
    StatusLevel.GOOD -> NomadIcons.StatusGood
    StatusLevel.NORMAL -> null
}

private data class LoudFigure(
    val big: String,
    val unit: String,
    val supporting: String,
)
