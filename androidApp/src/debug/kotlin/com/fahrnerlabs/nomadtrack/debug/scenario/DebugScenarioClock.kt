package com.fahrnerlabs.nomadtrack.debug.scenario

import com.fahrnerlabs.nomadtrack.ui.model.OverviewSampleData
import kotlin.time.Clock
import kotlin.time.Instant

/** The fixed scenario "today" from the goldens while a scenario is active; real time otherwise. */
class DebugScenarioClock(private val state: DebugScenarioState) : Clock {
    override fun now(): Instant =
        if (state.active != null) OverviewSampleData.now else Clock.System.now()
}
