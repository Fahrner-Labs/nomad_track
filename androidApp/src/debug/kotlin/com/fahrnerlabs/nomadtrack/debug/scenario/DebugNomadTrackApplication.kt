package com.fahrnerlabs.nomadtrack.debug.scenario

import com.fahrnerlabs.nomadtrack.NomadTrackApplication
import org.koin.core.module.Module

class DebugNomadTrackApplication : NomadTrackApplication() {
    override fun extraModules(): List<Module> = listOf(debugScenarioModule)
}
