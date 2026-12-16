package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fahrnerlabs.nomadtrack.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** "No visa on file …" prompt card with an Add-visa action (review §4.7, was duplicated). */
@Composable
fun NoVisaCard(
    message: String,
    onAddVisa: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            NomadButton(
                text = stringResource(R.string.comp_add_visa),
                onClick = onAddVisa,
                style = NomadButtonStyle.Secondary,
            )
        }
    }
}
