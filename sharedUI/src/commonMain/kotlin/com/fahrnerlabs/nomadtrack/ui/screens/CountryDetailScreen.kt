package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.pluralStringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.country_back
import com.fahrnerlabs.nomadtrack.ui.resources.country_rule183_title
import com.fahrnerlabs.nomadtrack.ui.resources.country_days_count
import com.fahrnerlabs.nomadtrack.ui.resources.country_schengen_title
import com.fahrnerlabs.nomadtrack.ui.resources.country_schengen_window
import com.fahrnerlabs.nomadtrack.ui.resources.country_schengen_next
import com.fahrnerlabs.nomadtrack.ui.resources.country_visas_section
import com.fahrnerlabs.nomadtrack.ui.resources.country_no_visa_on_file
import com.fahrnerlabs.nomadtrack.ui.resources.country_stays_section
import com.fahrnerlabs.nomadtrack.ui.resources.country_no_stays
import com.fahrnerlabs.nomadtrack.ui.resources.country_evidence_across_stays
import com.fahrnerlabs.nomadtrack.ui.resources.country_days_this_tax_year
import com.fahrnerlabs.nomadtrack.ui.resources.country_days_this_year
import com.fahrnerlabs.nomadtrack.ui.resources.country_days_lifetime
import com.fahrnerlabs.nomadtrack.ui.resources.country_visa_days_left
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import com.fahrnerlabs.nomadtrack.ui.components.HeroStat
import com.fahrnerlabs.nomadtrack.ui.components.HeroCard
import com.fahrnerlabs.nomadtrack.ui.components.NoVisaCard
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.ui.util.noVisaNeededLabel
import com.fahrnerlabs.nomadtrack.ui.util.visaTitleLabel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import com.fahrnerlabs.nomadtrack.ui.components.SharedCountryFlag
import com.fahrnerlabs.nomadtrack.ui.components.StayRow
import com.fahrnerlabs.nomadtrack.ui.model.CountryDetailUiState
import com.fahrnerlabs.nomadtrack.ui.model.CountryVisaSummaryUi
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth
import com.fahrnerlabs.nomadtrack.ui.util.periodLabel
import com.fahrnerlabs.nomadtrack.ui.util.projectionLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountryDetailScreen(
    state: CountryDetailUiState,
    onBack: () -> Unit,
    onStayClick: (Long) -> Unit,
    onVisaClick: (Long) -> Unit,
    onAddVisaClick: (countryCode: String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.padding(contentPadding).nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(state.countryName) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.country_back),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding,
        ) {
            item { CountryHero(state) }
            item {
                val projLabel = projectionLabel(state.projection, state.period)
                if (projLabel != null) {
                    Spacer(Modifier.height(8.dp))
                    val daysLabel = pluralStringResource(
                        Res.plurals.country_days_count,
                        state.daysThisPeriod,
                        state.daysThisPeriod,
                    )
                    val periodText = state.period?.let { periodLabel(it) }.orEmpty()
                    InfoCard(
                        leadIcon = Icons.Outlined.EventNote,
                        title = stringResource(Res.string.country_rule183_title, periodText),
                        body = "$daysLabel · $projLabel",
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            if (state.isSchengen) {
                item {
                    Spacer(Modifier.height(8.dp))
                    val windowLine = stringResource(
                        Res.string.country_schengen_window,
                        state.schengenDaysInWindow ?: 0,
                    )
                    val nextLine = state.schengenNextFullAllowanceEpochMs?.let { ms ->
                        stringResource(Res.string.country_schengen_next, formatDayMonth(ms))
                    }
                    val schengenBody = if (nextLine != null) "$windowLine\n$nextLine" else windowLine
                    InfoCard(
                        leadText = "🇪🇺", // EU flag — flags are data, not decoration
                        title = stringResource(Res.string.country_schengen_title),
                        body = schengenBody,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(Res.string.country_visas_section),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(8.dp))
            }
            val active = state.activeVisa
            if (active != null) {
                item {
                    VisaRow(visa = active, onClick = { onVisaClick(active.id) })
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
            items(state.pastVisas, key = { it.id }) { visa ->
                VisaRow(visa = visa, onClick = { onVisaClick(visa.id) })
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            }
            if (active == null && state.pastVisas.isEmpty()) {
                item {
                    val noVisaNeeded = noVisaNeededLabel(state.countryCode, state.citizenships)
                    if (noVisaNeeded != null) {
                        Text(
                            text = noVisaNeeded,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    } else {
                        NoVisaCard(
                            message = stringResource(Res.string.country_no_visa_on_file, state.countryName),
                            onAddVisa = { onAddVisaClick(state.countryCode) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
            item {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = stringResource(Res.string.country_stays_section, state.stays.size),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(8.dp))
            }
            if (state.stays.isEmpty()) {
                item {
                    Text(
                        text = stringResource(Res.string.country_no_stays),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            } else {
                items(state.stays, key = { it.id }) { stay ->
                    StayRow(
                        stay = stay,
                        modifier = Modifier
                            .clickable { onStayClick(stay.id) }
                            .padding(horizontal = 16.dp),
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = pluralStringResource(
                        Res.plurals.country_evidence_across_stays,
                        state.evidenceCount,
                        state.evidenceCount,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun CountryHero(state: CountryDetailUiState) {
    HeroCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        leading = {
            SharedCountryFlag(
                countryCode = state.countryCode,
                transitionKey = "country-flag-${state.countryCode}",
                style = MaterialTheme.typography.headlineLarge,
            )
        },
        center = {
            Text(
                text = state.countryName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            val periodText = state.period?.let { periodLabel(it) }.orEmpty()
            Text(
                text = "${state.countryCode} · $periodText",
                style = MaterialTheme.typography.bodySmall,
            )
        },
        trailing = {
            HeroStat(
                value = state.daysThisPeriod.toString(),
                label = when (state.period) {
                    is StatsPeriod.TaxYear ->
                        stringResource(Res.string.country_days_this_tax_year)
                    else -> stringResource(Res.string.country_days_this_year)
                },
            )
            if (state.daysLifetime != state.daysThisPeriod) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(Res.string.country_days_lifetime, state.daysLifetime),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        },
    )
}

@Composable
private fun InfoCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    leadIcon: ImageVector? = null,
    leadText: String? = null,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (leadIcon != null) {
                Icon(
                    imageVector = leadIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            } else {
                Text(text = leadText.orEmpty(), style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(text = body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun VisaRow(visa: CountryVisaSummaryUi, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val title = visaTitleLabel(visa.type.displayLabel(), visa.isSchengenScope)
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (visa.isActiveNow) FontWeight.SemiBold else FontWeight.Normal,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${formatDayMonth(visa.validFromEpochMs)} – ${formatDayMonth(visa.validUntilEpochMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (visa.isActiveNow) {
            Text(
                text = stringResource(Res.string.country_visa_days_left, visa.daysRemaining),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
