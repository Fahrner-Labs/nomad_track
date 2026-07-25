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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.domain.model.isSchengenExempt
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContactPage
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.components.EmptyState
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.components.SharedCountryFlag
import com.fahrnerlabs.nomadtrack.ui.model.PersonalDocumentUi
import com.fahrnerlabs.nomadtrack.ui.model.ProfileUiState
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onDocumentClick: (Long) -> Unit,
    onAddDocumentClick: () -> Unit,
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
                        Text("Profile")
                        if (state.documents.isNotEmpty()) {
                            Text(
                                text = "${state.documents.size} on file",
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
                onClick = onAddDocumentClick,
                text = { Text("Add document") },
                icon = { Text("＋") },
            )
            }
        },
    ) { innerPadding ->
        if (state.documents.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.ContactPage,
                title = "No documents yet",
                caption = "Store your passport, ID, or driver's licence — number, expiry, and a scan, " +
                    "so it's always one tap away.",
                contentPadding = innerPadding.plusBottom(contentPadding.calculateBottomPadding() + 88.dp),
                actionLabel = "Add document",
                onAction = onAddDocumentClick,
            )
            return@Scaffold
        }
        val (active, expired) = state.documents.partition { !it.isExpired }
        val hasBothSections = active.isNotEmpty() && expired.isNotEmpty()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding.plusBottom(contentPadding.calculateBottomPadding() + 88.dp),
        ) {
            if (state.citizenships.isNotEmpty()) {
                item {
                    CitizenshipCard(
                        codes = state.citizenships,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }
            if (active.isNotEmpty()) {
                if (hasBothSections) {
                    item {
                        SectionLabel(
                            text = "Active",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                }
                items(active, key = { it.id }) { doc ->
                    DocumentRow(
                        doc = doc,
                        modifier = Modifier
                            .clickable { onDocumentClick(doc.id) }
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
                items(expired, key = { it.id }) { doc ->
                    DocumentRow(
                        doc = doc,
                        modifier = Modifier
                            .clickable { onDocumentClick(doc.id) }
                            .padding(horizontal = 16.dp),
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

@Composable
private fun DocumentRow(doc: PersonalDocumentUi, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SharedCountryFlag(
            countryCode = doc.countryCode,
            transitionKey = "personal-doc-flag-${doc.id}",
            style = MaterialTheme.typography.headlineSmall,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${doc.typeLabel} · ${doc.countryName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            val subtitle = buildString {
                doc.documentNumber?.let { append(it) }
                if (doc.documentNumber != null && doc.validUntilEpochMs != null) append(" · ")
                doc.validUntilEpochMs?.let { append("exp ").append(formatDayMonth(it)) }
            }
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        ExpiryPill(doc)
    }
}

@Composable
private fun ExpiryPill(doc: PersonalDocumentUi) {
    val days = doc.daysRemaining
    val (container, onContainer, label) = when {
        days == null -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "No expiry",
        )
        doc.isExpired -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Expired",
        )
        days <= URGENT_THRESHOLD -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "${days}d left",
        )
        else -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            "${days}d left",
        )
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = container,
        contentColor = onContainer,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

private const val URGENT_THRESHOLD = 90

/**
 * Transparency card, not a setting: citizenship derives from the valid
 * passports/ID cards below it, and this is where the user discovers why the
 * Schengen counter does (or doesn't) apply to them.
 */
@Composable
private fun CitizenshipCard(codes: List<String>, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Citizenships",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = codes.joinToString("   ") { code ->
                    "${countryCodeToFlag(code)} ${CountryCatalog.nameFor(code)}"
                },
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Derived from your valid passports and ID cards below.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isSchengenExempt(codes.toSet())) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Schengen 90/180 does not apply — EU/EEA/CH freedom of movement.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}
