package com.fahrnerlabs.nomadtrack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadge
import com.fahrnerlabs.nomadtrack.ui.components.CountryBadgeDefaults
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheet
import com.fahrnerlabs.nomadtrack.ui.components.IconTile
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.NomadSwitchRow
import com.fahrnerlabs.nomadtrack.ui.components.OptionsBottomSheet
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenScaffold

data class RulesUi(
    val homeCountryCode: String?,
    val taxYearStartMonth: Int,
    val show183DayOnToday: Boolean,
    val showSchengenOnToday: Boolean,
    val useSimplifiedProjection: Boolean,
)

data class RulesActions(
    val onHomeCountryChange: (String?) -> Unit,
    val onTaxYearStartMonthChange: (Int) -> Unit,
    val onShow183DayOnTodayChange: (Boolean) -> Unit,
    val onShowSchengenOnTodayChange: (Boolean) -> Unit,
    val onUseSimplifiedProjectionChange: (Boolean) -> Unit,
    val onLimitWarningsClick: () -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun RulesScreen(
    ui: RulesUi,
    actions: RulesActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var showHomeCountryPicker by remember { mutableStateOf(false) }
    var showTaxYearPicker by remember { mutableStateOf(false) }
    var showCountingPicker by remember { mutableStateOf(false) }
    val monthNames = settingsMonthNames()
    ScreenScaffold(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ScreenHeader.Pushed(
                title = stringResource(R.string.rules_title),
                onNavigationClick = actions.onBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCardGroup(title = stringResource(R.string.rules_home_tax_section)) {
                val countryName = ui.homeCountryCode?.let { CountryCatalog.nameFor(it) }
                SettingsRow(
                    title = stringResource(R.string.rules_home_country_title),
                    leading = {
                        if (ui.homeCountryCode != null) {
                            CountryBadge(
                                countryCode = ui.homeCountryCode,
                                size = CountryBadgeDefaults.rowSize,
                            )
                        } else {
                            IconTile(icon = NomadIcons.Flag)
                        }
                    },
                    value = countryName ?: stringResource(R.string.rules_home_country_not_set),
                    onClick = { showHomeCountryPicker = true },
                    testTag = "rules_home_country",
                )
                SettingsRowDivider()
                SettingsRow(
                    title = stringResource(R.string.rules_tax_year_start_title),
                    value = stringResource(
                        R.string.settings_rules_tax_year_value,
                        1,
                        settingsMonthName(monthNames, ui.taxYearStartMonth),
                    ),
                    onClick = { showTaxYearPicker = true },
                    testTag = "rules_tax_year",
                )
            }
            SettingsNote(text = stringResource(R.string.rules_home_tax_note))

            SettingsCardGroup(title = stringResource(R.string.rules_183_section)) {
                NomadSwitchRow(
                    title = stringResource(R.string.rules_show_on_today),
                    subtitle = stringResource(R.string.rules_show_183_subtitle),
                    checked = ui.show183DayOnToday,
                    onCheckedChange = actions.onShow183DayOnTodayChange,
                    switchContentDescription = stringResource(R.string.rules_show_183_switch),
                    testTag = "rules_show_183",
                )
                SettingsRowDivider()
                SettingsRow(
                    title = stringResource(R.string.rules_counting_title),
                    value = rulesCountingSummary(ui.taxYearStartMonth, ui.useSimplifiedProjection),
                    onClick = { showCountingPicker = true },
                    testTag = "rules_counting",
                )
            }

            SettingsCardGroup(title = stringResource(R.string.rules_schengen_section)) {
                NomadSwitchRow(
                    title = stringResource(R.string.rules_show_on_today),
                    subtitle = stringResource(R.string.rules_show_schengen_subtitle),
                    checked = ui.showSchengenOnToday,
                    onCheckedChange = actions.onShowSchengenOnTodayChange,
                    switchContentDescription = stringResource(R.string.rules_show_schengen_switch),
                    testTag = "rules_show_schengen",
                )
            }
            SettingsInfoNotice(
                title = stringResource(R.string.rules_limits_fixed_title),
                body = stringResource(R.string.rules_limits_fixed_body),
            )
            KitCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                SettingsRow(
                    title = stringResource(R.string.rules_limit_warnings_title),
                    subtitle = stringResource(R.string.rules_limit_warnings_subtitle),
                    onClick = actions.onLimitWarningsClick,
                    testTag = "rules_limit_warnings",
                )
            }
        }
    }

    if (showHomeCountryPicker) {
        CountrySearchSheet(
            currentSelection = ui.homeCountryCode,
            title = stringResource(R.string.rules_home_country_title),
            onDismiss = { showHomeCountryPicker = false },
            onSelect = actions.onHomeCountryChange,
            allowNone = true,
            noneLabel = stringResource(R.string.profile_home_country_none),
            noneDescription = stringResource(R.string.profile_home_country_none_description),
        )
    }

    if (showTaxYearPicker) {
        OptionsBottomSheet(
            title = stringResource(R.string.profile_tax_year_starts_in),
            options = (1..12).toList(),
            selected = ui.taxYearStartMonth,
            labelOf = { settingsMonthName(monthNames, it) },
            onDismiss = { showTaxYearPicker = false },
            onSelect = actions.onTaxYearStartMonthChange,
        )
    }

    if (showCountingPicker) {
        OptionsBottomSheet(
            title = stringResource(R.string.rules_counting_picker_title),
            options = listOf(true, false),
            selected = ui.useSimplifiedProjection,
            labelOf = {
                if (it) {
                    stringResource(R.string.rules_counting_simplified_option)
                } else {
                    stringResource(R.string.rules_counting_cadence_option)
                }
            },
            onDismiss = { showCountingPicker = false },
            onSelect = actions.onUseSimplifiedProjectionChange,
        )
    }
}

@Composable
private fun rulesCountingSummary(taxYearStartMonth: Int, simplified: Boolean): String {
    val period = if (taxYearStartMonth == 1) {
        stringResource(R.string.settings_period_calendar_year)
    } else {
        stringResource(
            R.string.settings_period_tax_year_from,
            settingsMonthName(settingsMonthNames(), taxYearStartMonth),
        )
    }
    val counting = if (simplified) {
        stringResource(R.string.settings_counting_simplified)
    } else {
        stringResource(R.string.settings_counting_cadence)
    }
    return stringResource(R.string.settings_183_summary, period, counting)
}
