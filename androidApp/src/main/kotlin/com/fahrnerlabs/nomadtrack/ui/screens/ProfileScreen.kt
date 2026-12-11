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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.profile_title
import com.fahrnerlabs.nomadtrack.ui.resources.profile_back
import com.fahrnerlabs.nomadtrack.ui.resources.profile_stats_section
import com.fahrnerlabs.nomadtrack.ui.resources.stats_tracked_days_label
import com.fahrnerlabs.nomadtrack.ui.resources.stats_countries_label
import com.fahrnerlabs.nomadtrack.ui.resources.profile_on_file
import com.fahrnerlabs.nomadtrack.ui.resources.profile_add_document
import com.fahrnerlabs.nomadtrack.ui.resources.profile_home_country_section
import com.fahrnerlabs.nomadtrack.ui.resources.profile_home_country_title
import com.fahrnerlabs.nomadtrack.ui.resources.profile_home_country_not_set
import com.fahrnerlabs.nomadtrack.ui.resources.profile_tax_year_start_title
import com.fahrnerlabs.nomadtrack.ui.resources.profile_calendar_year
import com.fahrnerlabs.nomadtrack.ui.resources.profile_cross_year
import com.fahrnerlabs.nomadtrack.ui.resources.profile_id_documents_section
import com.fahrnerlabs.nomadtrack.ui.resources.profile_no_documents_title
import com.fahrnerlabs.nomadtrack.ui.resources.profile_no_documents_caption
import com.fahrnerlabs.nomadtrack.ui.resources.profile_expired_section
import com.fahrnerlabs.nomadtrack.ui.resources.profile_home_country_none
import com.fahrnerlabs.nomadtrack.ui.resources.profile_home_country_none_description
import com.fahrnerlabs.nomadtrack.ui.resources.profile_tax_year_starts_in
import com.fahrnerlabs.nomadtrack.ui.resources.profile_doc_expires
import com.fahrnerlabs.nomadtrack.ui.resources.profile_no_expiry
import com.fahrnerlabs.nomadtrack.ui.resources.profile_expired_pill
import com.fahrnerlabs.nomadtrack.ui.resources.profile_days_left
import com.fahrnerlabs.nomadtrack.ui.resources.profile_citizenships_title
import com.fahrnerlabs.nomadtrack.ui.resources.profile_citizenships_caption
import com.fahrnerlabs.nomadtrack.ui.resources.profile_schengen_exempt
import com.fahrnerlabs.nomadtrack.ui.resources.month_january
import com.fahrnerlabs.nomadtrack.ui.resources.month_february
import com.fahrnerlabs.nomadtrack.ui.resources.month_march
import com.fahrnerlabs.nomadtrack.ui.resources.month_april
import com.fahrnerlabs.nomadtrack.ui.resources.month_may
import com.fahrnerlabs.nomadtrack.ui.resources.month_june
import com.fahrnerlabs.nomadtrack.ui.resources.month_july
import com.fahrnerlabs.nomadtrack.ui.resources.month_august
import com.fahrnerlabs.nomadtrack.ui.resources.month_september
import com.fahrnerlabs.nomadtrack.ui.resources.month_october
import com.fahrnerlabs.nomadtrack.ui.resources.month_november
import com.fahrnerlabs.nomadtrack.ui.resources.month_december
import com.fahrnerlabs.nomadtrack.ui.components.OptionsBottomSheet
import com.fahrnerlabs.nomadtrack.ui.components.IconLeadRow
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet
import com.fahrnerlabs.nomadtrack.ui.components.Chevron
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.periodLabel
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.domain.model.isSchengenExempt
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import com.fahrnerlabs.nomadtrack.ui.util.plusBottom
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ContactPage
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.components.EmptyState
import com.fahrnerlabs.nomadtrack.ui.components.SkeletonRows
import com.fahrnerlabs.nomadtrack.ui.components.rememberSkeletonGraceExpired
import com.fahrnerlabs.nomadtrack.ui.components.SectionLabel
import com.fahrnerlabs.nomadtrack.ui.components.SharedCountryFlag
import com.fahrnerlabs.nomadtrack.ui.model.PersonalDocumentUi
import com.fahrnerlabs.nomadtrack.ui.model.ProfileUiState
import com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongParameterList")
// TODO(FAH-613): remove this suppression
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    homeCountryCode: String?,
    taxYearStartMonth: Int,
    onHomeCountryChange: (String?) -> Unit,
    onTaxYearStartMonthChange: (Int) -> Unit,
    onDocumentClick: (Long) -> Unit,
    onAddDocumentClick: () -> Unit,
    onStatsClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var showHomeCountryPicker by remember { mutableStateOf(false) }
    var showTaxYearStartPicker by remember { mutableStateOf(false) }
    // Resolved once at composition: the month picker's labelOf lambda is not
    // composable, so it indexes into this list instead of calling stringResource.
    val monthNames = monthNames()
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
                        Text(stringResource(Res.string.profile_title))
                        if (state.documents.isNotEmpty()) {
                            Text(
                                text = stringResource(Res.string.profile_on_file, state.documents.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.profile_back),
                        )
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
                text = { Text(stringResource(Res.string.profile_add_document)) },
                icon = { Text("＋") },
            )
            }
        },
    ) { innerPadding ->
        val (active, expired) = state.documents.partition { !it.isExpired }
        val graceExpired = rememberSkeletonGraceExpired()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding.plusBottom(contentPadding.calculateBottomPadding() + 88.dp),
        ) {
            // Travel stats teaser leads the "you" hub and is the front door to
            // the full Stats screen (otherwise only reachable from Today's cards).
            item {
                TravelStatsCard(
                    totalDays = state.totalDaysTracked,
                    countriesVisited = state.countriesVisited,
                    period = state.statsPeriod,
                    onClick = onStatsClick,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            if (state.citizenships.isNotEmpty()) {
                item {
                    CitizenshipCard(
                        codes = state.citizenships,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }
            // Declared facts, next to the derived ones: home country anchors
            // the 183-day card; the tax-year start qualifies it.
            item {
                SectionLabel(
                    text = stringResource(Res.string.profile_home_country_section),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            item {
                IconLeadRow(
                    icon = Icons.Outlined.Home,
                    title = stringResource(Res.string.profile_home_country_title),
                    subtitle = homeCountryCode
                        ?.let { "$it · ${CountryCatalog.nameFor(it)}" }
                        ?: stringResource(Res.string.profile_home_country_not_set),
                    onClick = { showHomeCountryPicker = true },
                    trailing = { Chevron() },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            }
            item {
                IconLeadRow(
                    icon = Icons.Outlined.CalendarMonth,
                    title = stringResource(Res.string.profile_tax_year_start_title),
                    subtitle = "${monthLabel(monthNames, taxYearStartMonth)} · " +
                        if (taxYearStartMonth == 1) {
                            stringResource(Res.string.profile_calendar_year)
                        } else {
                            stringResource(Res.string.profile_cross_year)
                        },
                    onClick = { showTaxYearStartPicker = true },
                    trailing = { Chevron() },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            // Own section header even for a single document — without it the
            // first document row visually joins the Home country group.
            item {
                SectionLabel(
                    text = stringResource(Res.string.profile_id_documents_section),
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = 4.dp,
                    ),
                )
            }
            if (state.documents.isEmpty()) {
                item {
                    if (!graceExpired) {
                        SkeletonRows(count = 3, modifier = Modifier.padding(vertical = 8.dp))
                    } else {
                        EmptyState(
                            icon = Icons.Outlined.ContactPage,
                            title = stringResource(Res.string.profile_no_documents_title),
                            caption = stringResource(Res.string.profile_no_documents_caption),
                            actionLabel = stringResource(Res.string.profile_add_document),
                            onAction = onAddDocumentClick,
                        )
                    }
                }
            }
            if (active.isNotEmpty()) {
                items(active, key = { it.id }) { doc ->
                    Column(Modifier.animateItem()) {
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
            if (expired.isNotEmpty()) {
                item {
                    SectionLabel(
                        text = stringResource(Res.string.profile_expired_section),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                items(expired, key = { it.id }) { doc ->
                    Column(Modifier.animateItem()) {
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

    if (showHomeCountryPicker) {
        CountrySearchSheet(
            currentSelection = homeCountryCode,
            title = stringResource(Res.string.profile_home_country_title),
            onDismiss = { showHomeCountryPicker = false },
            onSelect = onHomeCountryChange,
            allowNone = true,
            noneLabel = stringResource(Res.string.profile_home_country_none),
            noneDescription = stringResource(Res.string.profile_home_country_none_description),
        )
    }

    if (showTaxYearStartPicker) {
        OptionsBottomSheet(
            title = stringResource(Res.string.profile_tax_year_starts_in),
            options = (1..12).toList(),
            selected = taxYearStartMonth,
            labelOf = { monthLabel(monthNames, it) },
            onDismiss = { showTaxYearStartPicker = false },
            onSelect = onTaxYearStartMonthChange,
        )
    }
}

/**
 * Tappable travel-stats teaser. Mirrors the Stats screen's summary numbers
 * (days tracked, countries) for the current period and opens the full Stats
 * screen on tap — giving that screen the first-class entry point it otherwise
 * lacks.
 */
@Composable
private fun TravelStatsCard(
    totalDays: Int,
    countriesVisited: Int,
    period: StatsPeriod?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.profile_stats_section),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                TravelStatBlock(
                    value = totalDays.toString(),
                    label = stringResource(Res.string.stats_tracked_days_label),
                )
                TravelStatBlock(
                    value = countriesVisited.toString(),
                    label = stringResource(Res.string.stats_countries_label),
                )
            }
            period?.let {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = periodLabel(it),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                )
            }
        }
    }
}

@Composable
private fun TravelStatBlock(value: String, label: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
        )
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
                text = "${doc.type.displayLabel()} · ${doc.countryName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            val subtitle = buildString {
                doc.documentNumber?.let { append(it) }
                if (doc.documentNumber != null && doc.validUntilEpochMs != null) append(" · ")
                doc.validUntilEpochMs?.let {
                    append(stringResource(Res.string.profile_doc_expires, formatDayMonth(it)))
                }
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
            stringResource(Res.string.profile_no_expiry),
        )
        doc.isExpired -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            stringResource(Res.string.profile_expired_pill),
        )
        days <= URGENT_THRESHOLD -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            stringResource(Res.string.profile_days_left, days),
        )
        else -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            stringResource(Res.string.profile_days_left, days),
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
                text = stringResource(Res.string.profile_citizenships_title),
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
                text = stringResource(Res.string.profile_citizenships_caption),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isSchengenExempt(codes.toSet())) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(Res.string.profile_schengen_exempt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun monthNames(): List<String> = listOf(
    stringResource(Res.string.month_january),
    stringResource(Res.string.month_february),
    stringResource(Res.string.month_march),
    stringResource(Res.string.month_april),
    stringResource(Res.string.month_may),
    stringResource(Res.string.month_june),
    stringResource(Res.string.month_july),
    stringResource(Res.string.month_august),
    stringResource(Res.string.month_september),
    stringResource(Res.string.month_october),
    stringResource(Res.string.month_november),
    stringResource(Res.string.month_december),
)

private fun monthLabel(monthNames: List<String>, month: Int): String =
    monthNames.getOrNull(month - 1) ?: month.toString()
