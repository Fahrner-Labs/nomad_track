package com.fahrnerlabs.nomadtrack.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.WarningLeadKind
import com.fahrnerlabs.nomadtrack.domain.usecase.WarningLeadUnit
import com.fahrnerlabs.nomadtrack.ui.components.Chevron
import com.fahrnerlabs.nomadtrack.ui.components.IconLeadRow
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadDialog
import com.fahrnerlabs.nomadtrack.ui.components.StatusBanner
import com.fahrnerlabs.nomadtrack.ui.components.BannerSeverity
import com.fahrnerlabs.nomadtrack.permission.findActivity
import com.fahrnerlabs.nomadtrack.permission.openAppSettings
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonSize
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.NumericSelector
import com.fahrnerlabs.nomadtrack.ui.components.SettingsDivider
import com.fahrnerlabs.nomadtrack.ui.components.SettingsGroup
import kotlin.math.roundToInt
import com.fahrnerlabs.nomadtrack.ui.components.IconTile
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold

data class RemindersAndWarningsUi(
    val warningLeads: StatusThresholds,
    val documentRemindersEnabled: Boolean,
    val visaRemindersEnabled: Boolean,
    val tripVisaRemindersEnabled: Boolean,
    val limitRemindersEnabled: Boolean,
    val notificationsGranted: Boolean = true,
)

data class RemindersAndWarningsActions(
    val onWarningLeadChange: (WarningLeadKind, Int) -> Unit,
    val onResetWarningLeads: () -> Unit,
    val onDocumentRemindersChange: (Boolean) -> Unit,
    val onVisaRemindersChange: (Boolean) -> Unit,
    val onTripVisaRemindersChange: (Boolean) -> Unit,
    val onLimitRemindersChange: (Boolean) -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun RemindersAndWarningsScreen(
    ui: RemindersAndWarningsUi,
    actions: RemindersAndWarningsActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var editingKind by remember { mutableStateOf<WarningLeadKind?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val notificationsOffTitle = stringResource(R.string.reminders_notifications_off_title)
    var pendingEnable by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showRationale by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pendingEnable?.invoke()
            pendingEnable = null
        } else if (!context.canAskForNotificationsAgain()) {
            showSettings = true
        } else {
            pendingEnable = null
        }
        showRationale = false
    }
    LaunchedEffect(ui.notificationsGranted) {
        if (ui.notificationsGranted && pendingEnable != null) {
            pendingEnable?.invoke()
            pendingEnable = null
            showSettings = false
            showRationale = false
        }
    }
    fun guardedToggle(desired: Boolean, onChange: (Boolean) -> Unit) {
        if (desired && !ui.notificationsGranted) {
            pendingEnable = { onChange(true) }
            showRationale = true
        } else {
            onChange(desired)
        }
    }
    ScreenScaffold(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = stringResource(R.string.reminders_title),
                onNavigationClick = actions.onBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!ui.notificationsGranted && remindersEnabled(ui)) {
                StatusBanner(
                    lead = NomadIcons.BellRing,
                    title = stringResource(R.string.reminders_notifications_off_title),
                    subtitle = stringResource(R.string.reminders_notifications_off_body),
                    severity = BannerSeverity.WARNING,
                    onClick = {
                        pendingEnable = null
                        showRationale = true
                    },
                    modifier = Modifier.semantics { contentDescription = notificationsOffTitle },
                )
            }
            WarnMeSection(
                thresholds = ui.warningLeads,
                onRowClick = { kind -> editingKind = kind },
            )
            RemindMeSection(ui = ui, actions = actions, guardedToggle = ::guardedToggle)
            FixedRulesCard()
            NomadButton(
                text = stringResource(R.string.reminders_reset_defaults),
                onClick = actions.onResetWarningLeads,
                style = NomadButtonStyle.Quiet,
                size = NomadButtonSize.Compact,
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showRationale) {
        NomadDialog(
            title = stringResource(R.string.reminders_notifications_dialog_title),
            body = stringResource(R.string.reminders_notifications_dialog_body),
            onDismissRequest = {
                showRationale = false
                pendingEnable = null
            },
            confirmLabel = stringResource(R.string.reminders_notifications_dialog_allow),
            onConfirm = {
                showRationale = false
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            statusMark = NomadIcons.BellRing,
            statusTint = MaterialTheme.colorScheme.primary,
            confirmStyle = NomadButtonStyle.Primary,
            dismissLabel = stringResource(R.string.reminders_notifications_dialog_not_now),
        )
    }
    if (showSettings) {
        NomadDialog(
            title = stringResource(R.string.reminders_notifications_settings_title),
            body = stringResource(R.string.reminders_notifications_settings_body),
            onDismissRequest = {
                showSettings = false
                pendingEnable = null
            },
            confirmLabel = stringResource(R.string.reminders_notifications_settings_open),
            onConfirm = {
                showSettings = false
                pendingEnable = null
                context.openAppSettings()
            },
            statusMark = NomadIcons.Bell,
            statusTint = MaterialTheme.colorScheme.tertiary,
            confirmStyle = NomadButtonStyle.Primary,
            dismissLabel = stringResource(R.string.reminders_notifications_dialog_not_now),
        )
    }

    editingKind?.let { kind ->
        NumericSelector(
            label = stringResource(kind.titleRes()),
            unit = stringResource(kind.unitRes()),
            min = kind.range.first.toDouble(),
            max = kind.range.last.toDouble(),
            step = kind.selectorStep(),
            value = ui.warningLeads.warningLead(kind).toDouble(),
            defaultValue = kind.defaultValue.toDouble(),
            onConfirm = { value ->
                editingKind = null
                actions.onWarningLeadChange(kind, value.roundToInt())
            },
            onCancel = { editingKind = null },
        )
    }
}

@Composable
private fun WarnMeSection(
    thresholds: StatusThresholds,
    onRowClick: (WarningLeadKind) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsGroup(title = stringResource(R.string.reminders_warn_section)) {
            WarningLeadKind.entries.forEachIndexed { index, kind ->
                if (index > 0) SettingsDivider()
                WarningLeadRow(
                    kind = kind,
                    value = thresholds.warningLead(kind),
                    onClick = { onRowClick(kind) },
                )
            }
        }
        SectionNote(stringResource(R.string.reminders_warn_note))
    }
}

@Composable
private fun WarningLeadRow(
    kind: WarningLeadKind,
    value: Int,
    onClick: () -> Unit,
) {
    val title = stringResource(kind.titleRes())
    val defaultSubtitle = stringResource(kind.subtitleRes(), kind.defaultValue)
    val subtitle = if (value != kind.defaultValue) {
        "$defaultSubtitle · ${stringResource(R.string.reminders_changed)}"
    } else {
        defaultSubtitle
    }
    val unit = stringResource(kind.unitRes())
    val description = stringResource(
        R.string.reminders_row_description,
        title,
        subtitle,
        "$value $unit",
    )
    IconLeadRow(
        icon = kind.icon(),
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = description
        },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = value.toString(),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Chevron()
            }
        },
    )
}

private fun remindersEnabled(ui: RemindersAndWarningsUi): Boolean =
    ui.documentRemindersEnabled || ui.visaRemindersEnabled ||
        ui.tripVisaRemindersEnabled || ui.limitRemindersEnabled

@Composable
private fun RemindMeSection(
    ui: RemindersAndWarningsUi,
    actions: RemindersAndWarningsActions,
    guardedToggle: (Boolean, (Boolean) -> Unit) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsGroup(title = stringResource(R.string.reminders_remind_section)) {
            ReminderSwitchRow(
                icon = NomadIcons.FileText,
                title = stringResource(R.string.reminders_documents_title),
                subtitle = stringResource(R.string.reminders_documents_steps),
                checked = ui.documentRemindersEnabled,
                onCheckedChange = { guardedToggle(it, actions.onDocumentRemindersChange) },
            )
            SettingsDivider()
            ReminderSwitchRow(
                icon = NomadIcons.IdCard,
                title = stringResource(R.string.reminders_visas_title),
                subtitle = stringResource(R.string.reminders_visas_steps),
                checked = ui.visaRemindersEnabled,
                onCheckedChange = { guardedToggle(it, actions.onVisaRemindersChange) },
            )
            SettingsDivider()
            ReminderSwitchRow(
                icon = NomadIcons.Timer,
                title = stringResource(R.string.reminders_limits_title),
                subtitle = stringResource(R.string.reminders_limits_steps),
                checked = ui.limitRemindersEnabled,
                onCheckedChange = { guardedToggle(it, actions.onLimitRemindersChange) },
            )
            SettingsDivider()
            ReminderSwitchRow(
                icon = NomadIcons.Luggage,
                title = stringResource(R.string.reminders_trips_title),
                subtitle = stringResource(R.string.reminders_trips_steps),
                checked = ui.tripVisaRemindersEnabled,
                onCheckedChange = { guardedToggle(it, actions.onTripVisaRemindersChange) },
            )
        }
        SectionNote(stringResource(R.string.reminders_remind_note))
    }
}

private fun android.content.Context.canAskForNotificationsAgain(): Boolean {
    val activity = findActivity() ?: return true
    return ActivityCompat.shouldShowRequestPermissionRationale(
        activity,
        Manifest.permission.POST_NOTIFICATIONS,
    )
}

@Composable
private fun ReminderSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    IconLeadRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.semantics { contentDescription = title },
            )
        },
    )
}

@Composable
private fun FixedRulesCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconTile(icon = NomadIcons.Lock)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.reminders_fixed_title),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.reminders_fixed_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SectionNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

private fun WarningLeadKind.titleRes(): Int = when (this) {
    WarningLeadKind.SCHENGEN -> R.string.reminders_schengen_title
    WarningLeadKind.TAX -> R.string.reminders_tax_title
    WarningLeadKind.STAY_PERMISSION -> R.string.reminders_stay_permission_title
    WarningLeadKind.PASSPORT -> R.string.reminders_passport_title
    WarningLeadKind.RESIDENCE_PERMIT -> R.string.reminders_residence_permit_title
    WarningLeadKind.OTHER_DOCUMENT -> R.string.reminders_other_document_title
}

private fun WarningLeadKind.subtitleRes(): Int = when (this) {
    WarningLeadKind.SCHENGEN, WarningLeadKind.TAX -> R.string.reminders_default_days_left
    WarningLeadKind.STAY_PERMISSION -> R.string.reminders_default_stay_share
    WarningLeadKind.PASSPORT,
    WarningLeadKind.RESIDENCE_PERMIT,
    WarningLeadKind.OTHER_DOCUMENT,
    -> R.string.reminders_default_days_before
}

private fun WarningLeadKind.unitRes(): Int = when (unit) {
    WarningLeadUnit.DAYS -> R.string.reminders_unit_days
    WarningLeadUnit.PERCENT -> R.string.reminders_unit_percent
}

private fun WarningLeadKind.icon(): ImageVector = when (this) {
    WarningLeadKind.SCHENGEN -> NomadIcons.Globe
    WarningLeadKind.TAX -> NomadIcons.CalendarDays
    WarningLeadKind.STAY_PERMISSION -> NomadIcons.Timer
    WarningLeadKind.PASSPORT -> NomadIcons.IdCard
    WarningLeadKind.RESIDENCE_PERMIT -> NomadIcons.ContactRound
    WarningLeadKind.OTHER_DOCUMENT -> NomadIcons.FileText
}

private fun WarningLeadKind.selectorStep(): Double = when (this) {
    WarningLeadKind.PASSPORT,
    WarningLeadKind.RESIDENCE_PERMIT,
    WarningLeadKind.OTHER_DOCUMENT,
    -> 5.0
    WarningLeadKind.SCHENGEN,
    WarningLeadKind.TAX,
    WarningLeadKind.STAY_PERMISSION,
    -> 1.0
}
