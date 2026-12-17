package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.backup.BACKUP_FORMAT_VERSION
import com.fahrnerlabs.nomadtrack.domain.backup.BackupInspection
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainSegment
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainVerification
import com.fahrnerlabs.nomadtrack.domain.model.localizedShortMonthName
import com.fahrnerlabs.nomadtrack.ui.components.HoldToConfirmButton
import com.fahrnerlabs.nomadtrack.ui.components.HoldToConfirmStrings
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.RestoreBadge
import com.fahrnerlabs.nomadtrack.ui.components.RestoreBadgeTone
import com.fahrnerlabs.nomadtrack.ui.components.RestoreBodyStyle
import com.fahrnerlabs.nomadtrack.ui.components.RestoreCard
import com.fahrnerlabs.nomadtrack.ui.components.RestoreChainRow
import com.fahrnerlabs.nomadtrack.ui.components.RestoreChoiceCard
import com.fahrnerlabs.nomadtrack.ui.components.RestoreDataRow
import com.fahrnerlabs.nomadtrack.ui.components.RestoreDivider
import com.fahrnerlabs.nomadtrack.ui.components.RestoreFileLine
import com.fahrnerlabs.nomadtrack.ui.components.RestoreHeadStyle
import com.fahrnerlabs.nomadtrack.ui.components.RestoreHiddenLoading
import com.fahrnerlabs.nomadtrack.ui.components.RestoreNotice
import com.fahrnerlabs.nomadtrack.ui.components.RestoreNoticeTone
import com.fahrnerlabs.nomadtrack.ui.components.RestoreProgressBar
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.RestoreSectionLabel
import com.fahrnerlabs.nomadtrack.ui.components.RestoreTechnicalDetails
import com.fahrnerlabs.nomadtrack.ui.components.RestoreTitleStyle
import com.fahrnerlabs.nomadtrack.ui.model.RestoreFailure
import com.fahrnerlabs.nomadtrack.ui.model.RestoreFailureAction
import com.fahrnerlabs.nomadtrack.ui.model.RestoreFailureKind
import com.fahrnerlabs.nomadtrack.ui.model.RestoreUiState
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.permission.rememberLocationPermissionsState
import java.text.NumberFormat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

@Composable
fun RestoreScreen(
    ui: RestoreUiState,
    actions: RestoreActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val colors = MaterialTheme.nomadColors
    BackHandler(enabled = ui is RestoreUiState.Restoring) {}
    BackHandler(enabled = ui is RestoreUiState.Done) { actions.onOpenToday() }
    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.page)
            .padding(contentPadding),
    ) {
        when (ui) {
            RestoreUiState.Idle -> IdleScreen(actions)
            is RestoreUiState.Checking -> CheckingScreen(ui, actions)
            is RestoreUiState.Summary -> SummaryScreen(ui, actions)
            is RestoreUiState.Restoring -> RestoringScreen(ui, actions)
            is RestoreUiState.Done -> DoneScreen(ui, actions)
            is RestoreUiState.Failed -> FailedScreen(ui, actions)
        }
    }
}

@Composable
private fun RestoreFrame(
    title: String?,
    onBack: (() -> Unit)?,
    backEnabled: Boolean = true,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
    contentAlignment: Alignment.Horizontal = Alignment.Start,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.nomadColors
    val showHeader = title != null && onBack != null
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.page)
            .then(if (showHeader) Modifier else Modifier.statusBarsPadding()),
    ) {
        if (title != null && onBack != null) {
            ScreenHeader.Pushed(
                title = title,
                onNavigationClick = onBack,
                navigationEnabled = backEnabled,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = contentAlignment,
            content = content,
        )
        if (actions != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = actions,
            )
        }
    }
}

@Composable
private fun IdleScreen(actions: RestoreActions) {
    RestoreFrame(
        title = stringResource(R.string.restore_title),
        onBack = actions.onBack,
        actions = {
            NomadButton(
                text = stringResource(R.string.restore_another_file),
                onClick = actions.onChooseAnotherFile,
                block = true,
                modifier = Modifier.testTag("restore_choose_file"),
            )
        },
    ) {}
}

@Composable
private fun CheckingScreen(ui: RestoreUiState.Checking, actions: RestoreActions) {
    RestoreFrame(
        title = stringResource(R.string.restore_title),
        onBack = actions.onBack,
        actions = {
            NomadButton(
                text = stringResource(R.string.restore_cancel),
                onClick = actions.onCancelChecking,
                style = NomadButtonStyle.Secondary,
                block = true,
                modifier = Modifier.testTag("restore_cancel"),
            )
        },
    ) {
        RestoreHiddenLoading(stringResource(R.string.restore_loading))
        RestoreFileLine(ui.fileName, Modifier.testTag("restore_file"))
        RestoreCard(
            modifier = Modifier
                .testTag("restore_checking_card")
                .semantics { liveRegion = LiveRegionMode.Polite },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(
                text = stringResource(R.string.restore_checking_title),
                style = RestoreTitleStyle,
                color = MaterialTheme.nomadColors.ink,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.restore_checking_body),
                style = RestoreBodyStyle,
                color = MaterialTheme.nomadColors.muted,
            )
            Spacer(Modifier.height(14.dp))
            RestoreProgressBar(
                label = stringResource(R.string.restore_checking_title),
                modifier = Modifier.testTag("restore_progress"),
            )
        }
    }
}

@Composable
private fun RestoringScreen(ui: RestoreUiState.Restoring, actions: RestoreActions) {
    RestoreFrame(
        title = stringResource(R.string.restore_title),
        onBack = actions.onBack,
        backEnabled = false,
    ) {
        RestoreHiddenLoading(stringResource(R.string.restore_loading))
        RestoreFileLine(ui.fileName, Modifier.testTag("restore_file"))
        RestoreCard(
            modifier = Modifier
                .testTag("restore_restoring_card")
                .semantics { liveRegion = LiveRegionMode.Polite },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(
                text = stringResource(R.string.restore_restoring_title),
                style = RestoreTitleStyle,
                color = MaterialTheme.nomadColors.ink,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.restore_restoring_body),
                style = RestoreBodyStyle,
                color = MaterialTheme.nomadColors.muted,
            )
            Spacer(Modifier.height(14.dp))
            RestoreProgressBar(
                label = stringResource(R.string.restore_restoring_title),
                modifier = Modifier.testTag("restore_progress"),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = restoringSummary(ui.inspection),
                style = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, lineHeight = 15.6.sp),
                color = MaterialTheme.nomadColors.muted,
            )
        }
    }
}

@Composable
private fun SummaryScreen(ui: RestoreUiState.Summary, actions: RestoreActions) {
    val colors = MaterialTheme.nomadColors
    val inspection = ui.inspection
    val chain = inspection.chain
    val firstBrokenDay = (chain as? ChainVerification.Segments)
        ?.segments
        ?.filterIsInstance<ChainSegment.Broken>()
        ?.minByOrNull { it.fromDay }
    RestoreFrame(
        title = stringResource(R.string.restore_title),
        onBack = actions.onBack,
        actions = {
            if (ui.databaseNotEmpty) {
                HoldToConfirmButton(
                    strings = HoldToConfirmStrings(
                        label = stringResource(R.string.restore_hold_label),
                        doneLabel = stringResource(R.string.restore_hold_done_label),
                        cancelledHint = stringResource(R.string.restore_hold_cancelled),
                        doneHint = stringResource(R.string.restore_hold_done_hint),
                        a11yActionLabel = stringResource(R.string.restore_hold_a11y_action),
                        confirmTitle = stringResource(R.string.restore_hold_dialog_title),
                        confirmBody = stringResource(R.string.restore_replaces_body),
                        confirmButtonLabel = stringResource(R.string.restore_hold_a11y_action),
                    ),
                    onConfirmed = actions.onRestore,
                    modifier = Modifier.testTag("restore_hold"),
                )
            } else {
                NomadButton(
                    text = stringResource(R.string.restore_do_restore),
                    onClick = actions.onRestore,
                    block = true,
                    modifier = Modifier.testTag("restore_do_restore"),
                )
            }
            NomadButton(
                text = stringResource(R.string.restore_another_file),
                onClick = actions.onChooseAnotherFile,
                style = NomadButtonStyle.Secondary,
                block = true,
                modifier = Modifier.testTag("restore_another"),
            )
        },
    ) {
        RestoreFileLine(ui.fileName, Modifier.testTag("restore_file"))
        SummaryReadableCard(inspection)
        if (ui.databaseNotEmpty) {
            RestoreNotice(
                icon = NomadIcons.StatusDanger,
                tone = RestoreNoticeTone.DANGER,
                title = stringResource(R.string.restore_replaces_title),
                body = stringResource(R.string.restore_replaces_body),
                modifier = Modifier.testTag("restore_replaces_warning"),
            )
        } else {
            Text(
                text = stringResource(R.string.restore_empty_data),
                style = RestoreBodyStyle,
                color = colors.muted,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .testTag("restore_empty_data"),
            )
        }
        RestoreSectionLabel(
            text = stringResource(R.string.restore_contains),
            modifier = Modifier
                .padding(start = 4.dp, end = 4.dp, top = 8.dp)
                .testTag("restore_contains"),
        )
        SummaryCountsCard(inspection)
        if (inspection.evidenceFilesMissing > 0) {
            RestoreNotice(
                icon = NomadIcons.StatusWarn,
                tone = RestoreNoticeTone.WARNING,
                title = pluralStringResource(
                    R.plurals.restore_missing_evidence_title,
                    inspection.evidenceFilesMissing,
                    inspection.evidenceFilesMissing,
                ),
                body = stringResource(R.string.restore_missing_evidence_body),
                modifier = Modifier.testTag("restore_evidence_warning"),
            )
        }
        if (firstBrokenDay != null) {
            RestoreNotice(
                icon = NomadIcons.StatusWarn,
                tone = RestoreNoticeTone.WARNING,
                title = stringResource(
                    R.string.restore_chain_broken_title,
                    formatRestoreDate(firstBrokenDay.fromDay),
                ),
                body = stringResource(R.string.restore_chain_broken_body),
                modifier = Modifier.testTag("restore_chain_warning"),
            )
        }
        SettingsNotice(inspection, Modifier.testTag("restore_settings_notice"))
        RestoreNotice(
            icon = NomadIcons.Info,
            tone = RestoreNoticeTone.INFO,
            title = stringResource(R.string.restore_not_part_title),
            body = stringResource(R.string.restore_not_part_body),
            modifier = Modifier.testTag("restore_not_part_notice"),
        )
    }
}

@Composable
private fun SummaryReadableCard(inspection: BackupInspection) {
    val colors = MaterialTheme.nomadColors
    val exported = formatRestoreDate(inspection.exportedAt)
    val first = inspection.firstCrossingAt
    val last = inspection.lastCrossingAt
    val covers = if (first != null && last != null) {
        stringResource(
            R.string.restore_covers,
            formatRestoreDate(first),
            formatRestoreDate(last),
        )
    } else {
        null
    }
    val exportedLine = stringResource(
        R.string.restore_format_exported,
        inspection.formatVersion,
        exported,
    )
    RestoreCard(
        modifier = Modifier.testTag("restore_readable_card"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NomadIcon(
                icon = NomadIcons.StatusGood,
                tint = colors.good,
                size = 20.dp,
            )
            Text(
                text = stringResource(R.string.restore_readable),
                style = RestoreBodyStyle.copy(fontWeight = FontWeight.Medium),
                color = colors.ink,
            )
        }
        Spacer(Modifier.height(6.dp))
        val label = if (covers != null) "$exportedLine\n$covers" else exportedLine
        Text(
            text = label,
            style = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, lineHeight = 15.6.sp),
            color = colors.muted,
        )
    }
}

@Composable
private fun SummaryCountsCard(inspection: BackupInspection) {
    val colors = MaterialTheme.nomadColors
    val rows = listOf(
        stringResource(R.string.restore_label_stays) to formatCount(inspection.staysDerived),
        stringResource(R.string.restore_label_crossings) to formatCount(inspection.crossings),
        stringResource(R.string.restore_label_pings) to formatCount(inspection.pings),
        stringResource(R.string.restore_label_visas) to formatCount(inspection.visas),
        stringResource(R.string.restore_label_documents) to formatCount(inspection.personalDocuments),
        stringResource(R.string.restore_label_trips) to formatCount(inspection.plannedTrips),
        stringResource(R.string.restore_label_evidence) to stringResource(
            R.string.restore_evidence_present,
            formatCount(inspection.evidenceFilesPresent),
            formatCount(inspection.evidenceRows),
        ),
    )
    val chain = inspection.chain
    val (chainIcon, chainColor, chainText) = when {
        chain == null -> Triple(
            NomadIcons.Info,
            colors.muted,
            stringResource(R.string.restore_chain_none),
        )
        chain is ChainVerification.Empty -> Triple(
            NomadIcons.Info,
            colors.muted,
            stringResource(R.string.restore_chain_empty),
        )
        chain is ChainVerification.Segments && chain.hasBroken -> Triple(
            NomadIcons.StatusWarn,
            colors.warning,
            stringResource(R.string.restore_chain_broken),
        )
        else -> Triple(
            NomadIcons.StatusGood,
            colors.good,
            stringResource(R.string.restore_chain_verified),
        )
    }
    RestoreCard(modifier = Modifier.testTag("restore_rows")) {
        rows.forEachIndexed { index, (label, value) ->
            if (index > 0) RestoreDivider()
            RestoreDataRow(
                label = label,
                value = value,
                valueIsZero = value == "0",
            )
        }
        RestoreDivider()
        RestoreChainRow(
            icon = chainIcon,
            iconColor = chainColor,
            text = chainText,
            modifier = Modifier.testTag("restore_chain_row"),
        )
    }
}

@Composable
private fun SettingsNotice(inspection: BackupInspection, modifier: Modifier = Modifier) {
    if (inspection.settingsIncluded) {
        RestoreNotice(
            icon = NomadIcons.Info,
            tone = RestoreNoticeTone.INFO,
            title = stringResource(R.string.restore_settings_included_title),
            body = stringResource(R.string.restore_settings_included_body),
            modifier = modifier,
        )
    } else {
        RestoreNotice(
            icon = NomadIcons.Info,
            tone = RestoreNoticeTone.INFO,
            title = stringResource(R.string.restore_settings_old_title),
            body = stringResource(R.string.restore_settings_old_body),
            modifier = modifier,
        )
    }
}

@Composable
private fun DoneScreen(ui: RestoreUiState.Done, actions: RestoreActions) {
    val colors = MaterialTheme.nomadColors
    val permissions = rememberLocationPermissionsState()
    val restoresTracking = ui.inspection.settingsIncluded && ui.inspection.trackingEnabled == true
    val showTrackingNotice = restoresTracking && !permissions.isTrackingReady
    RestoreFrame(
        title = null,
        onBack = null,
        actions = {
            NomadButton(
                text = stringResource(R.string.restore_open_today),
                onClick = actions.onOpenToday,
                block = true,
                modifier = Modifier.testTag("restore_open_today"),
            )
            NomadButton(
                text = stringResource(R.string.restore_setup_tracking),
                onClick = actions.onSetupTracking,
                style = NomadButtonStyle.Secondary,
                block = true,
                modifier = Modifier.testTag("restore_setup_tracking"),
            )
        },
        contentAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp),
    ) {
        RestoreBadge(
            icon = NomadIcons.StatusGood,
            tone = RestoreBadgeTone.GOOD,
            modifier = Modifier.testTag("restore_done_badge"),
        )
        Text(
            text = stringResource(R.string.restore_done_title),
            style = RestoreHeadStyle,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .testTag("restore_done_title")
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(
            text = stringResource(R.string.restore_done_body),
            style = RestoreBodyStyle,
            color = colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("restore_done_body"),
        )
        RestoreCard(
            modifier = Modifier.testTag("restore_done_summary"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        ) {
            val rows = listOf(
                stringResource(R.string.restore_label_stays) to formatCount(ui.counts.stays),
                stringResource(R.string.restore_label_crossings) to formatCount(ui.counts.crossings),
                stringResource(R.string.restore_label_documents) to formatCount(ui.counts.documents),
                stringResource(R.string.restore_label_trips) to formatCount(ui.counts.trips),
            )
            rows.forEachIndexed { index, (label, value) ->
                if (index > 0) RestoreDivider()
                RestoreDataRow(label = label, value = value, valueIsZero = value == "0")
            }
        }
        if (showTrackingNotice) {
            RestoreNotice(
                icon = NomadIcons.Info,
                tone = RestoreNoticeTone.INFO,
                title = stringResource(R.string.restore_tracking_title),
                body = stringResource(R.string.restore_tracking_body),
                modifier = Modifier.testTag("restore_tracking_notice"),
            )
        }
        SettingsNotice(ui.inspection, Modifier.testTag("restore_settings_notice"))
        RestoreNotice(
            icon = NomadIcons.Info,
            tone = RestoreNoticeTone.INFO,
            title = stringResource(R.string.restore_not_part_title),
            body = stringResource(R.string.restore_not_part_body),
            modifier = Modifier.testTag("restore_not_part_notice"),
        )
    }
}

@Composable
private fun FailedScreen(ui: RestoreUiState.Failed, actions: RestoreActions) {
    val colors = MaterialTheme.nomadColors
    val failure = ui.failure
    val copy = failureCopy(failure)
    val (icon, tone, liveRegionMode) = when (failure.kind) {
        RestoreFailureKind.UNKNOWN -> Triple(NomadIcons.StatusDanger, RestoreBadgeTone.DANGER, LiveRegionMode.Assertive)
        RestoreFailureKind.NO_DATA -> Triple(NomadIcons.Info, RestoreBadgeTone.INFO, LiveRegionMode.Polite)
        else -> Triple(NomadIcons.StatusWarn, RestoreBadgeTone.WARNING, LiveRegionMode.Polite)
    }
    val dataText = if (failure.dataUndone) {
        if (ui.databaseNotEmpty) {
            stringResource(R.string.restore_data_undone_existing)
        } else {
            stringResource(R.string.restore_data_undone)
        }
    } else {
        if (ui.databaseNotEmpty) {
            stringResource(R.string.restore_data_none_existing)
        } else {
            stringResource(R.string.restore_data_none)
        }
    }
    val primaryAction = when (failure.action) {
        RestoreFailureAction.RETRY -> actions.onRetry
        else -> actions.onChooseAnotherFile
    }
    RestoreFrame(
        title = stringResource(R.string.restore_title),
        onBack = actions.onBack,
        actions = {
            NomadButton(
                text = copy.action,
                onClick = primaryAction,
                block = true,
                modifier = Modifier.testTag("restore_problem_primary"),
            )
            NomadButton(
                text = stringResource(R.string.restore_back_to_start),
                onClick = actions.onBack,
                style = NomadButtonStyle.Secondary,
                block = true,
                modifier = Modifier.testTag("restore_problem_start"),
            )
        },
        contentAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
    ) {
        RestoreBadge(
            icon = icon,
            tone = tone,
            modifier = Modifier.testTag("restore_problem_badge"),
        )
        Text(
            text = copy.title,
            style = RestoreHeadStyle,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .testTag("restore_problem_title")
                .semantics { liveRegion = liveRegionMode },
        )
        Text(
            text = copy.body,
            style = RestoreBodyStyle,
            color = colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("restore_problem_body"),
        )
        RestoreCard(
            modifier = Modifier.testTag("restore_problem_card"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            FailureSection(stringResource(R.string.restore_label_data), dataText, first = true)
            FailureSection(stringResource(R.string.restore_label_file), stringResource(R.string.restore_file_untouched))
            FailureSection(stringResource(R.string.restore_label_do), copy.doText)
        }
        failure.technicalDetails?.takeIf { it.isNotBlank() }?.let { details ->
            RestoreTechnicalDetails(details = details)
        }
    }
}

@Composable
private fun FailureSection(label: String, body: String, first: Boolean = false) {
    val colors = MaterialTheme.nomadColors
    if (!first) {
        Spacer(Modifier.height(10.dp))
        RestoreDivider()
        Spacer(Modifier.height(10.dp))
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, lineHeight = 15.6.sp),
            color = colors.muted,
        )
        Text(
            text = body,
            style = RestoreBodyStyle,
            color = colors.ink,
        )
    }
}

private data class FailureCopy(
    val title: String,
    val body: String,
    val doText: String,
    val action: String,
)

@Composable
private fun failureCopy(failure: RestoreFailure): FailureCopy = when (failure.kind) {
    RestoreFailureKind.STORAGE -> FailureCopy(
        title = stringResource(R.string.restore_failure_storage_title),
        body = stringResource(R.string.restore_failure_storage_body),
        doText = stringResource(R.string.restore_failure_storage_do),
        action = stringResource(R.string.restore_failure_storage_action),
    )
    RestoreFailureKind.ACCESS -> FailureCopy(
        title = stringResource(R.string.restore_failure_access_title),
        body = stringResource(R.string.restore_failure_access_body),
        doText = stringResource(R.string.restore_failure_access_do),
        action = stringResource(R.string.restore_failure_access_action),
    )
    RestoreFailureKind.INVALID -> FailureCopy(
        title = stringResource(R.string.restore_failure_invalid_title),
        body = stringResource(R.string.restore_failure_invalid_body),
        doText = stringResource(R.string.restore_failure_invalid_do),
        action = stringResource(R.string.restore_failure_invalid_action),
    )
    RestoreFailureKind.EMPTY_FILE -> FailureCopy(
        title = stringResource(R.string.restore_failure_empty_title),
        body = stringResource(R.string.restore_failure_empty_body),
        doText = stringResource(R.string.restore_failure_empty_do),
        action = stringResource(R.string.restore_failure_empty_action),
    )
    RestoreFailureKind.NEWER_FORMAT -> FailureCopy(
        title = stringResource(R.string.restore_failure_newer_title),
        body = stringResource(
            R.string.restore_failure_newer_body,
            failure.backupFormatVersion ?: 0,
            BACKUP_FORMAT_VERSION,
        ),
        doText = stringResource(R.string.restore_failure_newer_do),
        action = stringResource(R.string.restore_failure_newer_action),
    )
    RestoreFailureKind.NO_DATA -> FailureCopy(
        title = stringResource(R.string.restore_failure_no_data_title),
        body = stringResource(R.string.restore_failure_no_data_body),
        doText = stringResource(R.string.restore_failure_no_data_do),
        action = stringResource(R.string.restore_failure_no_data_action),
    )
    RestoreFailureKind.UNKNOWN -> FailureCopy(
        title = stringResource(R.string.restore_failure_unknown_title),
        body = stringResource(R.string.restore_failure_unknown_body),
        doText = stringResource(R.string.restore_failure_unknown_do),
        action = stringResource(R.string.restore_failure_unknown_action),
    )
}

@Composable
private fun restoringSummary(inspection: BackupInspection): String = listOf(
    pluralStringResource(
        R.plurals.restore_count_stays,
        inspection.staysDerived,
        formatCount(inspection.staysDerived),
    ),
    pluralStringResource(
        R.plurals.restore_count_crossings,
        inspection.crossings,
        formatCount(inspection.crossings),
    ),
    pluralStringResource(
        R.plurals.restore_count_documents,
        inspection.personalDocuments,
        formatCount(inspection.personalDocuments),
    ),
    pluralStringResource(
        R.plurals.restore_count_trips,
        inspection.plannedTrips,
        formatCount(inspection.plannedTrips),
    ),
).joinToString(", ")

private fun formatCount(value: Int): String = NumberFormat.getIntegerInstance().format(value)

private val fallbackMonths = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

@Composable
private fun restoreMonth(monthNumber: Int): String =
    localizedShortMonthName(monthNumber) ?: fallbackMonths[monthNumber - 1]

@Composable
private fun formatRestoreDate(date: LocalDate): String = stringResource(
    R.string.restore_date_format,
    date.day,
    restoreMonth(date.month.ordinal + 1),
    date.year,
)

@Composable
private fun formatRestoreDate(instant: Instant): String {
    val dateTime = instant.toLocalDateTime(TimeZone.currentSystemDefault())
    return formatRestoreDate(dateTime.date)
}

@Composable
fun OnboardingWelcomeScreen(
    hasData: Boolean,
    onStartFresh: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.page),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 32.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            RestoreBadge(
                icon = NomadIcons.Globe,
                tone = RestoreBadgeTone.NEUTRAL,
                modifier = Modifier.testTag("onboarding_welcome_badge"),
            )
            Text(
                text = stringResource(R.string.onboarding_welcome_title),
                style = RestoreHeadStyle,
                color = colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("onboarding_welcome_title"),
            )
            Text(
                text = stringResource(R.string.onboarding_welcome_body),
                style = RestoreBodyStyle,
                color = colors.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("onboarding_welcome_body"),
            )
            Text(
                text = stringResource(R.string.onboarding_welcome_privacy),
                style = RestoreBodyStyle,
                color = colors.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("onboarding_welcome_privacy"),
            )
            Text(
                text = stringResource(R.string.onboarding_welcome_disclaimer),
                style = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, lineHeight = 15.6.sp),
                color = colors.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("onboarding_welcome_disclaimer"),
            )
        }
        if (hasData) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                NomadButton(
                    text = stringResource(R.string.onboarding_welcome_cta),
                    onClick = onStartFresh,
                    block = true,
                    modifier = Modifier.testTag("onboarding_get_started"),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RestoreSectionLabel(
                    text = stringResource(R.string.onboarding_begin),
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .testTag("onboarding_begin"),
                )
                RestoreChoiceCard(
                    icon = NomadIcons.CirclePlay,
                    title = stringResource(R.string.onboarding_fresh_title),
                    subtitle = stringResource(R.string.onboarding_fresh_subtitle),
                    onClick = onStartFresh,
                    modifier = Modifier.testTag("onboarding_fresh"),
                )
                RestoreChoiceCard(
                    icon = NomadIcons.History,
                    title = stringResource(R.string.onboarding_restore_title),
                    subtitle = stringResource(R.string.onboarding_restore_subtitle),
                    onClick = onRestore,
                    modifier = Modifier.testTag("onboarding_restore"),
                )
            }
        }
    }
}
