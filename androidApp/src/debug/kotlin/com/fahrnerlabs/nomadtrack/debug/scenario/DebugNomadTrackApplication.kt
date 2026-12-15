package com.fahrnerlabs.nomadtrack.debug.scenario

import com.fahrnerlabs.nomadtrack.NomadTrackApplication
import org.koin.core.module.Module

class DebugNomadTrackApplication : NomadTrackApplication() {
    public override fun allowKoinOverrides(): Boolean = true

    override fun extraModules(): List<Module> = listOf(debugScenarioModule)
}
