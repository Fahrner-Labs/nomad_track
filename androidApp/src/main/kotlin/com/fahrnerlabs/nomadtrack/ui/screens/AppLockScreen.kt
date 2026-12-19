package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.applock.AppLockTimeout
import com.fahrnerlabs.nomadtrack.ui.components.NomadSwitchRow
import com.fahrnerlabs.nomadtrack.ui.components.OptionsBottomSheet
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold

data class AppLockUi(
    val available: Boolean,
    val enabled: Boolean,
    val timeout: AppLockTimeout,
)

data class AppLockActions(
    val onEnabledChange: (Boolean) -> Unit,
    val onTimeoutChange: (AppLockTimeout) -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun AppLockScreen(
    ui: AppLockUi,
    actions: AppLockActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var showTimeoutPicker by remember { mutableStateOf(false) }
    ScreenScaffold(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = stringResource(R.string.settings_app_lock_title),
                onNavigationClick = actions.onBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 20.dp),
        ) {
            KitCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                NomadSwitchRow(
                    title = stringResource(R.string.applock_lock_title),
                    subtitle = if (ui.available) {
                        stringResource(R.string.applock_lock_subtitle)
                    } else {
                        stringResource(R.string.settings_app_lock_unavailable)
                    },
                    checked = ui.enabled,
                    onCheckedChange = actions.onEnabledChange,
                    enabled = ui.available,
                    switchContentDescription = stringResource(R.string.applock_lock_title),
                    testTag = "applock_enabled",
                )
                if (ui.enabled && ui.available) {
                    SettingsRowDivider()
                    SettingsRow(
                        title = stringResource(R.string.applock_lock_after_title),
                        value = appLockTimeoutLabel(ui.timeout),
                        onClick = { showTimeoutPicker = true },
                        testTag = "applock_lock_after",
                    )
                }
            }
        }
    }

    if (showTimeoutPicker) {
        OptionsBottomSheet(
            title = stringResource(R.string.settings_app_lock_relock_picker_title),
            options = AppLockTimeout.entries.toList(),
            selected = ui.timeout,
            labelOf = { appLockTimeoutLabel(it) },
            onDismiss = { showTimeoutPicker = false },
            onSelect = actions.onTimeoutChange,
        )
    }
}

@Composable
internal fun appLockTimeoutLabel(timeout: AppLockTimeout): String = when (timeout) {
    AppLockTimeout.IMMEDIATE -> stringResource(R.string.applock_timeout_immediate)
    AppLockTimeout.AFTER_30_SECONDS -> stringResource(R.string.applock_timeout_30s)
    AppLockTimeout.AFTER_5_MINUTES -> stringResource(R.string.applock_timeout_5min)
    AppLockTimeout.COLD_START_ONLY -> stringResource(R.string.applock_timeout_cold_start)
}
