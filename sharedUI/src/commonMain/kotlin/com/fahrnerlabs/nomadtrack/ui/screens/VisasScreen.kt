package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import com.fahrnerlabs.nomadtrack.ui.util.visaTitleLabel
import com.fahrnerlabs.nomadtrack.ui.components.rememberSkeletonGraceExpired
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.components.EmptyState
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.components.SharedCountryFlag
import com.fahrnerlabs.nomadtrack.ui.components.SkeletonList
import kotlinx.coroutines.delay
import com.fahrnerlabs.nomadtrack.ui.model.VisaUi
import com.fahrnerlabs.nomadtrack.ui.model.VisasUiState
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
        // Frost underlap (brief batch 7): pad only the top; the list draws
    // beneath the translucent nav bar and pads its own bottom instead.
        modifier = modifier
            .padding(top = contentPadding.calculateTopPadding())
            .nestedScroll(scrollBehavior.nestedScrollConnection),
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
            Box(modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding())) {
            ExtendedFloatingActionButton(
                onClick = onAddVisaClick,
                text = { Text("Add visa") },
                icon = { Text("＋") },
            )
            }
        },
    ) { innerPadding ->
        val skeletonGracePeriod = !rememberSkeletonGraceExpired()
        if (state.visas.isEmpty()) {
            if (skeletonGracePeriod) {
                SkeletonList(contentPadding = innerPadding)
            } else {
                EmptyState(
                    icon = Icons.Outlined.Badge,
                    title = "No visas yet",
                    caption = "Log a visa you've been issued or applied for. We'll warn you when one's about to expire.",
                    contentPadding = innerPadding.plusBottom(contentPadding.calculateBottomPadding() + 88.dp),
                    actionLabel = "Add visa",
                    onAction = onAddVisaClick,
                )
            }
            return@Scaffold
        }
        val (active, expired) = state.visas.partition { !it.isExpired }
        val hasBothSections = active.isNotEmpty() && expired.isNotEmpty()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding.plusBottom(contentPadding.calculateBottomPadding() + 88.dp),
        ) {
            if (active.isNotEmpty()) {
                if (hasBothSections) {
                    item {
                        SectionLabel(
                            text = "Active",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                }
                items(active, key = { it.id }) { visa ->
                    VisaRow(
                        visa = visa,
                        modifier = Modifier
                            .clickable { onVisaClick(visa.id) }
                            .padding(horizontal = 16.dp),
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
            if (expired.isNotEmpty()) {
                item {
                    SectionLabel(
                        text = "Expired",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                items(expired, key = { it.id }) { visa ->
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
}


@Composable
private fun VisaRow(visa: VisaUi, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SharedCountryFlag(
            countryCode = visa.countryCode,
            transitionKey = "visa-flag-${visa.id}",
            style = MaterialTheme.typography.headlineSmall,
        )
        Column(modifier = Modifier.weight(1f)) {
            val titleLabel =
                "${visa.countryName} · ${visaTitleLabel(visa.typeLabel, visa.isSchengenScope)}"
            Text(
                text = titleLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            val rangeLabel = "${formatDayMonth(visa.validFromEpochMs)} – " +
                formatDayMonth(visa.validUntilEpochMs)
            Text(
                text = rangeLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DaysRemainingPill(visa)
    }
}

@Composable
private fun DaysRemainingPill(visa: VisaUi) {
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
        shape = RoundedCornerShape(20.dp),
        color = container,
        contentColor = onContainer,
    ) {
        Text(
            text = if (visa.isExpired) "Expired" else "${visa.daysRemaining}d left",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

private const val URGENT_THRESHOLD = 14
