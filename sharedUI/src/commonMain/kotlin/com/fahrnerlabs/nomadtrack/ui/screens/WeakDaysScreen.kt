package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.model.WeakDayUi
import com.fahrnerlabs.nomadtrack.ui.model.WeakDaysUiState
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeakDaysScreen(
    state: WeakDaysUiState,
    onBack: () -> Unit,
    onStayClick: (Long) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Weak days")
                        Text(
                            text = "${state.entries.size} in the last ${state.lookbackDays} days",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onBack) {
                        Text(text = "←", style = MaterialTheme.typography.titleLarge)
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
            )
        },
    ) { inner ->
        if (state.entries.isEmpty()) {
            EmptyWeakDays(modifier = Modifier.fillMaxSize().padding(inner))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = inner,
            ) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            text = "These days have thin direct evidence. Open the stay to " +
                                "attach a booking, receipt, or other document covering them.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(state.entries, key = { it.stayId.toString() + it.date }) { entry ->
                    WeakDayListRow(entry = entry, onClick = { onStayClick(entry.stayId) })
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

@Composable
private fun WeakDayListRow(entry: WeakDayUi, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(MaterialTheme.colorScheme.errorContainer),
        )
        Spacer(Modifier.size(14.dp))
        Text(
            text = countryCodeToFlag(entry.countryCode),
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.date,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitleFor(entry),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = entry.countryName,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun subtitleFor(entry: WeakDayUi): String {
    val parts = mutableListOf<String>()
    parts += if (entry.coverageBuckets == 0) {
        "no pings"
    } else {
        "${entry.coverageBuckets}/4 buckets"
    }
    parts += if (entry.docsCount == 0) {
        "no docs"
    } else {
        "${entry.docsCount} doc${if (entry.docsCount == 1) "" else "s"}"
    }
    return parts.joinToString(" · ")
}

@Composable
private fun EmptyWeakDays(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Card(
            modifier = Modifier.padding(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = "✓", style = MaterialTheme.typography.displayMedium)
                Text(
                    text = "No weak days",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Every day in your recent history is at least moderately evidenced.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
