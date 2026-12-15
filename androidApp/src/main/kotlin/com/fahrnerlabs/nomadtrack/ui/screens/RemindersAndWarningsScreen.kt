package com.fahrnerlabs.nomadtrack.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ContactPage
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonSize
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.NumericSelector
import com.fahrnerlabs.nomadtrack.ui.components.SettingsDivider
import com.fahrnerlabs.nomadtrack.ui.components.SettingsGroup
import kotlin.math.roundToInt

data class RemindersAndWarningsUi(
    val warningLeads: StatusThresholds,
    val documentRemindersEnabled: Boolean,
    val visaRemindersEnabled: Boolean,
    val tripVisaRemindersEnabled: Boolean,
    val limitRemindersEnabled: Boolean,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersAndWarningsScreen(
    ui: RemindersAndWarningsUi,
    actions: RemindersAndWarningsActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var editingKind by remember { mutableStateOf<WarningLeadKind?>(null) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.reminders_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.reminders_back),
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                scrollBehavior = scrollBehavior,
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
            WarnMeSection(
                thresholds = ui.warningLeads,
                onRowClick = { kind -> editingKind = kind },
            )
            RemindMeSection(ui = ui, actions = actions)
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

@Composable
private fun RemindMeSection(
    ui: RemindersAndWarningsUi,
    actions: RemindersAndWarningsActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsGroup(title = stringResource(R.string.reminders_remind_section)) {
            ReminderSwitchRow(
                icon = Icons.Outlined.Description,
                title = stringResource(R.string.reminders_documents_title),
                subtitle = stringResource(R.string.reminders_documents_steps),
                checked = ui.documentRemindersEnabled,
                onCheckedChange = actions.onDocumentRemindersChange,
            )
            SettingsDivider()
            ReminderSwitchRow(
                icon = Icons.Outlined.Badge,
                title = stringResource(R.string.reminders_visas_title),
                subtitle = stringResource(R.string.reminders_visas_steps),
                checked = ui.visaRemindersEnabled,
                onCheckedChange = actions.onVisaRemindersChange,
            )
            SettingsDivider()
            ReminderSwitchRow(
                icon = Icons.Outlined.Timer,
                title = stringResource(R.string.reminders_limits_title),
                subtitle = stringResource(R.string.reminders_limits_steps),
                checked = ui.limitRemindersEnabled,
                onCheckedChange = actions.onLimitRemindersChange,
            )
            SettingsDivider()
            ReminderSwitchRow(
                icon = Icons.Outlined.Luggage,
                title = stringResource(R.string.reminders_trips_title),
                subtitle = stringResource(R.string.reminders_trips_steps),
                checked = ui.tripVisaRemindersEnabled,
                onCheckedChange = actions.onTripVisaRemindersChange,
            )
        }
        SectionNote(stringResource(R.string.reminders_remind_note))
    }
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
            Surface(
                modifier = Modifier.size(36.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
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
    WarningLeadKind.SCHENGEN -> Icons.Outlined.Public
    WarningLeadKind.TAX -> Icons.Outlined.CalendarMonth
    WarningLeadKind.STAY_PERMISSION -> Icons.Outlined.Timer
    WarningLeadKind.PASSPORT -> Icons.Outlined.Badge
    WarningLeadKind.RESIDENCE_PERMIT -> Icons.Outlined.ContactPage
    WarningLeadKind.OTHER_DOCUMENT -> Icons.Outlined.Description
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
