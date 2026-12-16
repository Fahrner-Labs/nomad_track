package com.fahrnerlabs.nomadtrack.debug.scenario

import com.fahrnerlabs.nomadtrack.domain.model.deriveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.isSchengenExempt
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.computePeriodStats
import com.fahrnerlabs.nomadtrack.domain.usecase.countRecordedDays
import com.fahrnerlabs.nomadtrack.ui.model.DebugScenario
import com.fahrnerlabs.nomadtrack.ui.model.OverviewUiState
import com.fahrnerlabs.nomadtrack.ui.model.ScenarioSampleData
import com.fahrnerlabs.nomadtrack.ui.model.TodayLimitsUi
import com.fahrnerlabs.nomadtrack.ui.viewmodel.TodayLimitsUiInputs
import com.fahrnerlabs.nomadtrack.ui.viewmodel.buildTodayLimitsUi
import kotlinx.datetime.TimeZone

internal fun scenarioTodayLimits(
    scenario: DebugScenario,
    timeZone: TimeZone = TimeZone.UTC,
): TodayLimitsUi? {
    val fixture = ScenarioSampleData.fixture(scenario)
    val now = ScenarioSampleData.now
    val today = ScenarioSampleData.today
    val periodStats = computePeriodStats(
        stays = fixture.stays,
        taxYearStartMonth = 1,
        now = now,
        todayZone = timeZone,
    )
    return buildTodayLimitsUi(
        TodayLimitsUiInputs(
            all = fixture.stays,
            today = today,
            now = now,
            taxWindow = periodStats.window,
            recordedDays = countRecordedDays(fixture.stays, today, now),
            daysByCountry = periodStats.daysByCountry,
            schengenDays = periodStats.schengenDays,
            schengenApplies = !isSchengenExempt(deriveCitizenships(fixture.documents, now)),
            visas = fixture.visas,
            documents = fixture.documents,
            plannedTrips = fixture.plannedTrips,
            thresholds = StatusThresholds.Default,
            tz = timeZone,
        ),
    )
}

internal fun scenarioOverviewState(scenario: DebugScenario): OverviewUiState {
    val fixture = ScenarioSampleData.fixture(scenario)
    return OverviewUiState(
        currentStay = null,
        recordedDays = countRecordedDays(fixture.stays, ScenarioSampleData.today, ScenarioSampleData.now),
        todayLimits = scenarioTodayLimits(scenario),
    )
}
