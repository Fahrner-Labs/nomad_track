package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

@Composable
internal fun EditorSaveBar(
    saving: Boolean,
    saveLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "editor_save_button",
) {
    val colors = MaterialTheme.nomadColors
    Surface(modifier = modifier, color = colors.page) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
        ) {
            NomadButton(
                text = if (saving) {
                    stringResource(R.string.comp_saving)
                } else {
                    saveLabel
                },
                onClick = onClick,
                enabled = !saving,
                loading = saving,
                block = true,
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}

@Composable
internal fun EditorErrorSummary(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    KitCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        container = colors.dangerCalmTint,
        borderColor = colors.danger,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NomadIcon(
                icon = NomadIcons.StatusDanger,
                contentDescription = null,
                tint = colors.danger,
                size = 22.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = KitTitleStyle,
                    color = colors.ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = body,
                    style = KitBodyStyle,
                    color = colors.ink,
                )
            }
        }
    }
}

@Composable
internal fun EditorErrorMessage(
    message: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    KitCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        container = colors.dangerCalmTint,
        borderColor = colors.danger,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NomadIcon(
                icon = NomadIcons.StatusDanger,
                contentDescription = null,
                tint = colors.danger,
                size = 22.dp,
            )
            Text(
                text = message,
                style = KitBodyStyle,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun FormSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        KitSectionLabel(text = title, modifier = Modifier.padding(horizontal = 4.dp))
        Spacer(Modifier.height(8.dp))
        content()
    }
}
