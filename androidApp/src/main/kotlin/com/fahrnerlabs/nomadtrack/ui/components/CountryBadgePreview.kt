package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme

@Composable
internal fun CountryBadgePreviewContent() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            BadgePreviewRow(
                title = "Country header · 56 dp",
                code = "DE",
                name = "Germany",
                size = CountryBadgeDefaults.countryHeaderSize,
            )
            BadgePreviewRow(
                title = "Current stay · 44 dp",
                code = "FR",
                name = "France",
                size = CountryBadgeDefaults.currentStaySize,
            )
            BadgePreviewRow(
                title = "Rows and summary · 40 dp",
                code = "JP",
                name = "Japan",
                size = CountryBadgeDefaults.rowSize,
            )
            BadgePreviewRow(
                title = "Below minimum · 24 dp → neutral code badge",
                code = "DE",
                name = "Germany",
                size = 24.dp,
            )
            BadgePreviewRow(
                title = "Unknown country code · neutral code badge",
                code = "ZZ",
                name = "ZZ",
                size = CountryBadgeDefaults.rowSize,
            )
        }
    }
}

@Composable
private fun BadgePreviewRow(
    title: String,
    code: String,
    name: String,
    size: Dp,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CountryBadge(countryCode = code, size = size)
            Text(text = name, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Preview(name = "Country badge · light", showBackground = true)
@Composable
internal fun CountryBadgeLightPreview() {
    NomadTrackTheme(darkTheme = false) {
        CountryBadgePreviewContent()
    }
}

@Preview(name = "Country badge · dark", showBackground = true)
@Composable
internal fun CountryBadgeDarkPreview() {
    NomadTrackTheme(darkTheme = true) {
        CountryBadgePreviewContent()
    }
}
