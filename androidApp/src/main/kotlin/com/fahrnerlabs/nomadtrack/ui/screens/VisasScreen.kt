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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.usecase.DocumentKind
import com.fahrnerlabs.nomadtrack.domain.usecase.ExpiredDocumentState
import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_THRESHOLD_DAYS
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.VisasDocumentSource
import com.fahrnerlabs.nomadtrack.domain.usecase.isLoud
import com.fahrnerlabs.nomadtrack.ui.components.Chevron
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadgeDefaults
import com.fahrnerlabs.nomadtrack.ui.components.LoudCard
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import com.fahrnerlabs.nomadtrack.ui.model.VisasDocumentUi
import com.fahrnerlabs.nomadtrack.ui.model.VisasSchengenUi
import com.fahrnerlabs.nomadtrack.ui.model.VisasUiState
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDate
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import com.fahrnerlabs.nomadtrack.ui.util.visaTitleLabel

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
        else -> stringResource(
            R.string.visas_summary_active_past,
            state.activeCount,
            state.past.size,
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
            state.documentCount == 0 -> VisasEmptyContent(
                contentPadding = innerPadding,
                onAddVisaClick = actions.onAddVisaClick,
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
private fun VisasEmptyContent(
    contentPadding: PaddingValues,
    onAddVisaClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        KitEmptyState(
            icon = NomadIcons.IdCard,
            title = stringResource(R.string.visas_empty_title),
            body = stringResource(R.string.visas_empty_caption),
            primaryLabel = stringResource(R.string.visas_add),
            onPrimary = onAddVisaClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun VisasContent(
    state: VisasUiState,
    contentPadding: PaddingValues,
    onAddVisaClick: () -> Unit,
    onDocumentClick: (VisasDocumentUi) -> Unit,
) {
    var pastExpanded by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("visas_list"),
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
        val noActiveDocuments = state.loud == null && state.schengen == null && state.sections.isEmpty()
        if (noActiveDocuments && state.past.isNotEmpty()) {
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
                        style = KitTitleStyle,
                        color = MaterialTheme.nomadColors.ink,
                    )
                    Text(
                        text = stringResource(R.string.visas_no_active_body),
                        style = KitBodyStyle,
                        color = MaterialTheme.nomadColors.muted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        state.schengen?.let { schengen ->
            item(key = "section-limit") {
                KitSectionLabel(
                    text = stringResource(R.string.visas_section_limit),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            item(key = "schengen-row") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    VisasSchengenRow(schengen = schengen)
                }
            }
        }
        state.sections.forEach { section ->
            item(key = "section-${section.kind}") {
                KitSectionLabel(
                    text = sectionTitle(section.kind),
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = if (state.loud != null || state.schengen != null) 4.dp else 0.dp,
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
private fun VisasSchengenRow(
    schengen: VisasSchengenUi,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val tinted = schengen.level.isLoud
    val container = when (schengen.level) {
        StatusLevel.DANGER -> colors.dangerCalmTint
        StatusLevel.WARNING -> colors.warningCalmTint
        StatusLevel.GOOD, StatusLevel.NORMAL -> colors.card
    }
    val lineColor = when (schengen.level) {
        StatusLevel.DANGER -> colors.danger
        StatusLevel.WARNING -> colors.warning
        StatusLevel.GOOD -> colors.good
        StatusLevel.NORMAL -> colors.muted
    }
    val levelLabel = statusLevelLabel(schengen.level)
    val lineText = if (schengen.daysLeft < 0) {
        stringResource(
            R.string.visas_schengen_line_over,
            schengen.daysUsed,
            SCHENGEN_THRESHOLD_DAYS,
            -schengen.daysLeft,
        )
    } else {
        stringResource(
            R.string.visas_schengen_line,
            schengen.daysUsed,
            SCHENGEN_THRESHOLD_DAYS,
            schengen.daysLeft,
        )
    }
    KitCard(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("visas_schengen_row")
            .semantics(mergeDescendants = true) { contentDescription = levelLabel },
        container = container,
        borderColor = if (tinted) container else colors.line,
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
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.visas_schengen_title),
                    style = KitTitleStyle,
                    color = colors.ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.visas_schengen_subtitle),
                    style = KitSubStyle,
                    color = colors.muted,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            statusIcon(schengen.level)?.let { icon ->
                NomadIcon(
                    icon = icon,
                    contentDescription = null,
                    tint = lineColor,
                    size = 18.dp,
                )
            }
            Text(
                text = lineText,
                style = KitBodyStyle.copy(
                    fontWeight = if (schengen.level == StatusLevel.NORMAL) {
                        FontWeight.Normal
                    } else {
                        FontWeight.SemiBold
                    },
                ),
                color = lineColor,
            )
        }
        if (schengen.citizenshipUnknown) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.visas_schengen_unknown),
                style = KitSubStyle,
                color = colors.muted,
            )
        }
        Spacer(Modifier.height(10.dp))
        TodayLimitBar(
            ratio = schengen.daysUsed.toFloat() / SCHENGEN_THRESHOLD_DAYS,
            level = schengen.level,
        )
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
                style = KitTitleStyle,
                fontWeight = FontWeight.Medium,
                color = colors.ink,
            )
            Text(
                text = stringResource(R.string.visas_past_caption),
                style = KitSubStyle,
                color = colors.muted,
            )
        }
        NomadIcon(
            icon = NomadIcons.ChevronDown,
            contentDescription = null,
            tint = colors.muted,
            size = 20.dp,
            modifier = Modifier.rotate(if (expanded) 180f else 0f),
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
    Box(modifier = modifier.fillMaxWidth().dashedBorder(colors.line, 16.dp)) {
        KitCard(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("visas_past_card"),
            container = Color.Transparent,
            borderColor = Color.Transparent,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        style = KitTitleStyle,
                        color = colors.ink,
                    )
                    if (expiryDate != null) {
                        Text(
                            text = stringResource(R.string.visas_subtitle_expired, expiryDate),
                            style = KitSubStyle,
                            color = colors.muted,
                        )
                    }
                    Text(
                        text = pastReason(doc),
                        style = KitSubStyle,
                        color = colors.muted,
                    )
                }
                Chevron()
            }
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

private fun Modifier.dashedBorder(color: Color, radius: Dp): Modifier = drawBehind {
    val strokeWidth = 1.dp.toPx()
    val dash = 4.dp.toPx()
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(radius.toPx(), radius.toPx()),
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
    val statusColor = when (doc.level) {
        StatusLevel.DANGER -> colors.danger
        StatusLevel.WARNING -> colors.warning
        StatusLevel.GOOD, StatusLevel.NORMAL -> colors.ink
    }
    val figure = loudFigure(doc)
    val stayRatio = stayBarRatio(doc)
    val levelLabel = statusLevelLabel(doc.level)
    LoudCard(
        label = documentTitle(doc),
        level = doc.level,
        icon = statusIcon(doc.level),
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("visas_loud_card")
            .semantics(mergeDescendants = true) { contentDescription = levelLabel },
    ) {
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = figure.big,
                style = KitFigureStyle,
                color = statusColor,
            )
            if (figure.unit.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = figure.unit,
                    style = KitFigureUnitStyle,
                    color = statusColor,
                    modifier = Modifier.padding(bottom = 5.dp),
                )
            }
        }
        Text(
            text = figure.supporting,
            style = KitBodyStyle,
            color = colors.supportingOnLoudFill,
        )
        if (stayRatio != null) {
            Spacer(Modifier.height(6.dp))
            TodayLimitBar(ratio = stayRatio, level = doc.level, onLoud = true)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(
                when (doc.source) {
                    VisasDocumentSource.VISA -> R.string.visas_open_visa
                    VisasDocumentSource.PERSONAL_DOCUMENT -> R.string.visas_open_document
                },
            ),
            style = KitBodyStyle,
            fontWeight = FontWeight.Medium,
            color = colors.accent,
        )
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
        StatusLevel.GOOD -> colors.good
        StatusLevel.NORMAL -> colors.muted
    }
    val levelLabel = statusLevelLabel(doc.level)
    val stayRatio = stayBarRatio(doc)
    KitCard(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("visas_document_row")
            .semantics(mergeDescendants = true) { contentDescription = levelLabel },
        container = container,
        borderColor = if (tinted) container else colors.line,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                    style = KitTitleStyle,
                    color = titleColor,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = documentSubtitle(doc),
                    style = KitSubStyle,
                    color = subtitleColor,
                )
            }
            Chevron()
        }
        Spacer(Modifier.height(8.dp))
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
                style = KitBodyStyle,
                fontWeight = FontWeight.SemiBold,
                color = lineColor,
            )
        }
        if (stayRatio != null) {
            Spacer(Modifier.height(8.dp))
            TodayLimitBar(ratio = stayRatio, level = doc.level)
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
        repeat(3) { index ->
            KitCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.track),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        SkeletonBlock(
                            modifier = Modifier.fillMaxWidth(if (index == 0) 0.7f else 0.55f),
                            height = 12,
                        )
                        Spacer(Modifier.height(8.dp))
                        SkeletonBlock(
                            modifier = Modifier.fillMaxWidth(if (index == 0) 0.9f else 0.75f),
                            height = 10,
                        )
                    }
                }
            }
        }
    }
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
