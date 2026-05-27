package com.fahrnerlabs.nomadtrack.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.components.EmptyState
import com.fahrnerlabs.nomadtrack.ui.model.VisaUi
import com.fahrnerlabs.nomadtrack.ui.model.VisasUiState
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisasScreen(
    state: VisasUiState,
    onVisaClick: (Long) -> Unit,
    onAddVisaClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.padding(contentPadding).nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text("Visas")
                        if (state.visas.isNotEmpty()) {
                            Text(
                                text = "${state.visas.size} on file",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddVisaClick,
                text = { Text("Add visa") },
                icon = { Text("＋") },
            )
        },
    ) { innerPadding ->
        if (state.visas.isEmpty()) {
            EmptyState(
                emoji = "🛂",
                title = "No visas yet",
                caption = "Log a visa you've been issued or applied for. We'll warn you when one's about to expire.",
                contentPadding = innerPadding,
                actionLabel = "Add visa",
                onAction = onAddVisaClick,
            )
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding,
        ) {
            items(state.visas, key = { it.id }) { visa ->
                VisaRow(
                    visa = visa,
                    modifier = Modifier
                        .clickable { onVisaClick(visa.id) }
                        .padding(horizontal = 16.dp),
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}


@Composable
private fun VisaRow(visa: VisaUi, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = countryCodeToFlag(visa.countryCode),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            val titleLabel = buildString {
                append(visa.countryName)
                append(" · ")
                append(visa.typeLabel)
                if (visa.isSchengenScope) append(" · Schengen")
            }
            Text(
                text = titleLabel,
                style = MaterialTheme.typography.titleMedium,
            )
            val rangeLabel = "${formatDayMonth(visa.validFromEpochMs)} – " +
                formatDayMonth(visa.validUntilEpochMs)
            Text(
                text = rangeLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DaysRemainingChip(visa)
    }
}

@Composable
private fun DaysRemainingChip(visa: VisaUi) {
    val container = when {
        visa.isExpired -> MaterialTheme.colorScheme.surfaceVariant
        visa.daysRemaining <= URGENT_THRESHOLD -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val onContainer = when {
        visa.isExpired -> MaterialTheme.colorScheme.onSurfaceVariant
        visa.daysRemaining <= URGENT_THRESHOLD -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = container,
        contentColor = onContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (visa.isExpired) "Expired" else visa.daysRemaining.toString(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            if (!visa.isExpired) {
                Text(
                    text = "days left",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

private const val URGENT_THRESHOLD = 14
