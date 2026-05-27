package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog

@Composable
fun HomeCountryPickerDialog(
    currentSelection: String?,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Home country") },
        text = {
            Column {
                Text(
                    text = "Used for the 183-day card on Overview.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.size(12.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    item {
                        PickerRow(
                            label = "None — use current country",
                            selected = currentSelection == null,
                            onClick = {
                                onSelect(null)
                                onDismiss()
                            },
                        )
                        HorizontalDivider()
                    }
                    items(CountryCatalog.all, key = { it.first }) { (code, name) ->
                        PickerRow(
                            label = "$code · $name",
                            selected = currentSelection == code,
                            onClick = {
                                onSelect(code)
                                onDismiss()
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun PickerRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.size(8.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
