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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.components.IconTile
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

enum class PickerHandoffKind { CSV, PDF, ZIP }

data class SystemPickerHandoffUi(
    val kind: PickerHandoffKind,
    val fileName: String,
    val cancelled: Boolean = false,
)

@Composable
fun SystemPickerHandoffScreen(
    ui: SystemPickerHandoffUi,
    onChoose: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val colors = MaterialTheme.nomadColors
    val title = when (ui.kind) {
        PickerHandoffKind.CSV -> stringResource(R.string.settings_handoff_csv_title)
        PickerHandoffKind.PDF -> stringResource(R.string.settings_handoff_pdf_title)
        PickerHandoffKind.ZIP -> stringResource(R.string.settings_handoff_zip_title)
    }
    ScreenScaffold(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = title,
                onNavigationClick = onBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (ui.cancelled) {
                    SettingsInfoNotice(
                        title = stringResource(R.string.settings_handoff_cancelled_title),
                        body = stringResource(R.string.settings_handoff_cancelled_body),
                        modifier = Modifier.testTag("handoff_cancelled_notice"),
                    )
                }
                KitCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        IconTile(icon = NomadIcons.FolderOpen)
                        Text(
                            text = ui.fileName,
                            style = SettingsRowValueStyle,
                            color = colors.ink,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.settings_handoff_body),
                        style = KitBodyStyle,
                        color = colors.muted,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 20.dp),
            ) {
                NomadButton(
                    text = if (ui.cancelled) {
                        stringResource(R.string.settings_handoff_retry)
                    } else {
                        stringResource(R.string.settings_handoff_choose)
                    },
                    onClick = onChoose,
                    block = true,
                    leadingIcon = {
                        NomadIcon(
                            icon = NomadIcons.FolderOpen,
                            contentDescription = null,
                            size = 18.dp,
                        )
                    },
                    modifier = Modifier.testTag("handoff_choose"),
                )
            }
        }
    }
}
