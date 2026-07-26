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
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.pluralStringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.visas_title
import com.fahrnerlabs.nomadtrack.ui.resources.visas_on_file
import com.fahrnerlabs.nomadtrack.ui.resources.visas_add
import com.fahrnerlabs.nomadtrack.ui.resources.visas_empty_title
import com.fahrnerlabs.nomadtrack.ui.resources.visas_empty_caption
import com.fahrnerlabs.nomadtrack.ui.resources.visas_section_active
import com.fahrnerlabs.nomadtrack.ui.resources.visas_section_expired
import com.fahrnerlabs.nomadtrack.ui.resources.visas_expired_pill
import com.fahrnerlabs.nomadtrack.ui.resources.visas_days_left
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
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
import com.fahrnerlabs.nomadtrack.ui.components.AccountAvatarAction
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.components.SharedCountryFlag
import com.fahrnerlabs.nomadtrack.ui.components.SkeletonList
import com.fahrnerlabs.nomadtrack.ui.components.ListPhase
import com.fahrnerlabs.nomadtrack.ui.components.listPhase
import androidx.compose.animation.Crossfade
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
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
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
                        Text(stringResource(Res.string.visas_title))
                        if (state.visas.isNotEmpty()) {
                            Text(
                                text = pluralStringResource(Res.plurals.visas_on_file, state.visas.size, state.visas.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    AccountAvatarAction(
                        onProfileClick = onProfileClick,
                        onSettingsClick = onSettingsClick,
                    )
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            Box(modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding())) {
            ExtendedFloatingActionButton(
                onClick = onAddVisaClick,
                text = { Text(stringResource(Res.string.visas_add)) },
                icon = { Text("＋") },
            )
            }
        },
    ) { innerPadding ->
        val graceExpired = rememberSkeletonGraceExpired()
        Crossfade(
            targetState = listPhase(state.visas.isNotEmpty(), graceExpired),
            label = "visas-content",
        ) { phase ->
            when (phase) {
                ListPhase.LOADING -> SkeletonList(contentPadding = innerPadding)
                ListPhase.EMPTY -> EmptyState(
                    icon = Icons.Outlined.Badge,
                    title = stringResource(Res.string.visas_empty_title),
                    caption = stringResource(Res.string.visas_empty_caption),
                    contentPadding = innerPadding.plusBottom(contentPadding.calculateBottomPadding() + 88.dp),
                    actionLabel = stringResource(Res.string.visas_add),
                    onAction = onAddVisaClick,
                )
                ListPhase.CONTENT -> {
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
                                        text = stringResource(Res.string.visas_section_active),
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            items(active, key = { it.id }) { visa ->
                                Column(Modifier.animateItem()) {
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
                        if (expired.isNotEmpty()) {
                            item {
                                SectionLabel(
                                    text = stringResource(Res.string.visas_section_expired),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                )
                            }
                            items(expired, key = { it.id }) { visa ->
                                Column(Modifier.animateItem()) {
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
                "${visa.countryName} · ${visaTitleLabel(visa.type.displayLabel(), visa.isSchengenScope)}"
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
            text = if (visa.isExpired) {
                stringResource(Res.string.visas_expired_pill)
            } else {
                stringResource(Res.string.visas_days_left, visa.daysRemaining)
            },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

private const val URGENT_THRESHOLD = 14
