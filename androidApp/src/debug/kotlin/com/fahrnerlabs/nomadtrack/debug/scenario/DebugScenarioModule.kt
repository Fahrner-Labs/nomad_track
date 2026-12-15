package com.fahrnerlabs.nomadtrack.debug.scenario

import com.fahrnerlabs.nomadtrack.data.seed.SampleDataSeeder
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import kotlin.time.Clock

val debugScenarioModule = module {
    single { DebugScenarioState(androidContext()) }
    single<Clock> { DebugScenarioClock(get()) }
    single {
        val scenarioState = get<DebugScenarioState>()
        SampleDataSeeder(
            stayRepository = get(),
            enabled = true,
            clock = get(),
            seedGate = { scenarioState.active == null },
        )
    }
    single { DebugScenarioSeeder(get(), ScenarioStores(get(), get(), get(), get()), get(), get()) }
}
