package com.fahrnerlabs.nomadtrack.debug.scenario

import android.content.Context
import android.content.SharedPreferences
import com.fahrnerlabs.nomadtrack.ui.model.DebugScenario
import kotlinx.coroutines.flow.MutableStateFlow

/** Persists the active debug scenario; null means the normal sample data / system clock. */
class DebugScenarioState(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _active = MutableStateFlow(
        prefs.getString(KEY_ACTIVE, null)?.let(DebugScenario::fromKey),
    )
    val active: DebugScenario? get() = _active.value

    fun set(scenario: DebugScenario?) {
        prefs.edit().apply {
            if (scenario == null) remove(KEY_ACTIVE) else putString(KEY_ACTIVE, scenario.key)
        }.apply()
        _active.value = scenario
    }

    fun clear() = set(null)

    private companion object {
        const val PREFS_NAME = "nomadtrack_debug_scenarios"
        const val KEY_ACTIVE = "active_scenario"
    }
}
