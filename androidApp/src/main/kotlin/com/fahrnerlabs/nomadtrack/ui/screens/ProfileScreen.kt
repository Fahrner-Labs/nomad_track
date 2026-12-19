package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.isSchengenExempt
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.personalDocumentStatusLevel
import com.fahrnerlabs.nomadtrack.ui.components.Chevron
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadgeDefaults
import com.fahrnerlabs.nomadtrack.ui.components.IconLeadRow
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import com.fahrnerlabs.nomadtrack.ui.components.SettingsDivider
import com.fahrnerlabs.nomadtrack.ui.components.SettingsGroup
import com.fahrnerlabs.nomadtrack.ui.model.PersonalDocumentUi
import com.fahrnerlabs.nomadtrack.ui.model.ProfileUiState
import com.fahrnerlabs.nomadtrack.ui.theme.LocalStatusThresholds
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    actions: ProfileScreenActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    ScreenScaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = stringResource(R.string.profile_title),
                onNavigationClick = actions.onBack,
            )
        },
    ) { innerPadding ->
        if (state.isLoading) {
            ProfileLoadingContent(
                contentPadding = innerPadding.plusBottom(24.dp),
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            ProfileContent(
                state = state,
                actions = actions,
                contentPadding = innerPadding.plusBottom(24.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProfileContent(
    state: ProfileUiState,
    actions: ProfileScreenActions,
    contentPadding: PaddingValues,
) {
    val documentsRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val (active, expired) = state.documents.partition { !it.isExpired }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ProfileCard(citizenships = state.citizenships)
        YourRecordGroup(
            documentsCount = state.documents.size,
            crossingsCount = state.borderCrossingsThisYear,
            onStatsClick = actions.onStatsClick,
            onDocumentsClick = {
                scope.launch { documentsRequester.bringIntoView() }
            },
        )
        PersonalDocumentsGroup(
            active = active,
            hasDocuments = state.documents.isNotEmpty(),
            actions = actions,
            modifier = Modifier.bringIntoViewRequester(documentsRequester),
        )
        if (expired.isNotEmpty()) {
            ExpiredDocumentsGroup(
                expired = expired,
                onDocumentClick = actions.onDocumentClick,
            )
        }
        AppGroup(onSettingsClick = actions.onSettingsClick)
    }
}

@Composable
private fun ProfileCard(
    citizenships: List<String>,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val citizenshipLabel = pluralStringResource(
        R.plurals.profile_citizenship_label,
        citizenships.size.coerceAtLeast(1),
    )
    KitCard(
        modifier = modifier.fillMaxWidth().testTag("profile_card"),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(colors.badge),
                    contentAlignment = Alignment.Center,
                ) {
                    NomadIcon(
                        icon = NomadIcons.User,
                        contentDescription = null,
                        tint = colors.muted,
                        size = 28.dp,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = citizenshipLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                    )
                    Spacer(Modifier.height(4.dp))
                    if (citizenships.isEmpty()) {
                        Text(
                            text = stringResource(R.string.profile_citizenship_none),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.ink,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            citizenships.forEach { code ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CountryBadge(
                                        countryCode = code,
                                        size = CountryBadgeDefaults.rowSize,
                                    )
                                    Text(
                                        text = CountryCatalog.nameFor(code),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.profile_citizenships_caption),
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
            )
            if (isSchengenExempt(citizenships.toSet())) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.profile_schengen_exempt),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.good,
                )
            }
        }
    }
}

@Composable
private fun YourRecordGroup(
    documentsCount: Int,
    crossingsCount: Int,
    onStatsClick: () -> Unit,
    onDocumentsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsGroup(title = stringResource(R.string.profile_record_section), modifier = modifier) {
        ProfileActionRow(
            icon = NomadIcons.ChartNoAxesCombined,
            title = stringResource(R.string.profile_stats_title),
            subtitle = stringResource(R.string.profile_stats_subtitle),
            onClick = onStatsClick,
            modifier = Modifier.testTag("profile_statistics_row"),
        )
        SettingsDivider()
        ProfileActionRow(
            icon = NomadIcons.ContactRound,
            title = stringResource(R.string.profile_documents_title),
            subtitle = pluralStringResource(
                R.plurals.profile_documents_count,
                documentsCount,
                documentsCount,
            ),
            onClick = onDocumentsClick,
            modifier = Modifier.testTag("profile_documents_row"),
        )
        SettingsDivider()
        IconLeadRow(
            icon = NomadIcons.ArrowLeftRight,
            title = stringResource(R.string.profile_crossings_title),
            subtitle = crossingsSubtitle(crossingsCount),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("profile_crossings_row"),
        )
    }
}

@Composable
private fun crossingsSubtitle(count: Int): String =
    if (count == 0) {
        stringResource(R.string.profile_crossings_none_this_year)
    } else {
        pluralStringResource(R.plurals.profile_crossings_this_year, count, count)
    }

@Composable
private fun PersonalDocumentsGroup(
    active: List<PersonalDocumentUi>,
    hasDocuments: Boolean,
    actions: ProfileScreenActions,
    modifier: Modifier = Modifier,
) {
    SettingsGroup(title = stringResource(R.string.profile_documents_title), modifier = modifier) {
        if (!hasDocuments) {
            EmptyDocumentsContent(onAddDocumentClick = actions.onAddDocumentClick)
        } else {
            ProfileActionRow(
                icon = NomadIcons.Plus,
                title = stringResource(R.string.profile_add_document),
                subtitle = stringResource(R.string.profile_documents_add_subtitle),
                onClick = actions.onAddDocumentClick,
                modifier = Modifier.testTag("profile_add_document_row"),
            )
            active.forEach { doc ->
                SettingsDivider()
                DocumentRow(
                    doc = doc,
                    onClick = { actions.onDocumentClick(doc.id) },
                )
            }
        }
    }
}

@Composable
private fun ExpiredDocumentsGroup(
    expired: List<PersonalDocumentUi>,
    onDocumentClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsGroup(title = stringResource(R.string.profile_expired_section), modifier = modifier) {
        expired.forEachIndexed { index, doc ->
            if (index > 0) SettingsDivider()
            DocumentRow(doc = doc, onClick = { onDocumentClick(doc.id) })
        }
    }
}

@Composable
private fun EmptyDocumentsContent(onAddDocumentClick: () -> Unit) {
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp)
            .testTag("profile_empty_documents"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NomadIcon(
            icon = NomadIcons.ContactRound,
            contentDescription = null,
            tint = colors.muted,
            size = 36.dp,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.profile_no_documents_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.profile_no_documents_caption),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        NomadButton(
            text = stringResource(R.string.profile_add_document),
            onClick = onAddDocumentClick,
            modifier = Modifier.testTag("profile_empty_add_document"),
            style = NomadButtonStyle.Secondary,
        )
    }
}

@Composable
private fun AppGroup(
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsGroup(title = stringResource(R.string.profile_app_section), modifier = modifier) {
        ProfileActionRow(
            icon = NomadIcons.Settings,
            title = stringResource(R.string.settings_title),
            subtitle = stringResource(R.string.profile_settings_subtitle),
            onClick = onSettingsClick,
            modifier = Modifier.testTag("profile_settings_row"),
        )
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconLeadRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        trailing = { Chevron() },
        modifier = modifier.heightIn(min = 48.dp),
    )
}

@Composable
private fun DocumentRow(
    doc: PersonalDocumentUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    val status = personalDocumentStatusLevel(
        type = doc.type,
        daysRemaining = doc.daysRemaining,
        thresholds = LocalStatusThresholds.current,
    )
    val statusColor = when (status) {
        StatusLevel.DANGER -> colors.danger
        StatusLevel.WARNING -> colors.warning
        StatusLevel.GOOD, StatusLevel.NORMAL -> colors.muted
    }
    val statusIcon: ImageVector? = when (status) {
        StatusLevel.DANGER -> NomadIcons.StatusDanger
        StatusLevel.WARNING -> NomadIcons.StatusWarn
        StatusLevel.GOOD, StatusLevel.NORMAL -> null
    }
    val statusLabel = statusLevelLabel(status)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("profile_document_row")
            .semantics(mergeDescendants = true) { contentDescription = statusLabel }
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CountryBadge(
            countryCode = doc.countryCode,
            size = CountryBadgeDefaults.rowSize,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${doc.type.displayLabel()} · ${doc.countryName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            val subtitle = documentSubtitle(doc)
            if (subtitle.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (statusIcon != null) {
                    NomadIcon(
                        icon = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        size = 16.dp,
                    )
                }
                Text(
                    text = documentStatusLabel(doc),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = statusColor,
                )
            }
        }
        Chevron()
    }
}

@Composable
private fun documentSubtitle(doc: PersonalDocumentUi): String = buildString {
    doc.documentNumber?.let { append(it) }
    if (doc.documentNumber != null && doc.validUntilEpochMs != null) append(" · ")
    doc.validUntilEpochMs?.let {
        append(stringResource(R.string.profile_doc_expires, formatDayMonth(it)))
    }
}

@Composable
private fun documentStatusLabel(doc: PersonalDocumentUi): String = when {
    doc.daysRemaining == null -> stringResource(R.string.profile_no_expiry)
    doc.isExpired -> stringResource(R.string.profile_expired_pill)
    else -> stringResource(R.string.profile_days_left, doc.daysRemaining)
}

@Composable
private fun ProfileLoadingContent(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    KitLoadingContent(
        testTag = "profile_loading",
        modifier = modifier.padding(contentPadding),
    )
}
