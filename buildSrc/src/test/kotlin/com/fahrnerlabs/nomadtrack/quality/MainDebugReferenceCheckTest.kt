package com.fahrnerlabs.nomadtrack.quality

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MainDebugReferenceCheckTest {

    private val debugSources = listOf(
        SourceFile(
            "androidApp/src/debug/kotlin/com/fahrnerlabs/nomadtrack/debug/scenario/DebugScenarioReceiver.kt",
            "package com.fahrnerlabs.nomadtrack.debug.scenario\nclass DebugScenarioReceiver\n",
        ),
        SourceFile(
            "androidApp/src/debug/kotlin/com/fahrnerlabs/nomadtrack/ui/model/ScenarioSampleData.kt",
            "package com.fahrnerlabs.nomadtrack.ui.model\nobject ScenarioSampleData\nval debugScenarioModule = Unit\n",
        ),
    )

    @Test
    fun `clean main source has no violations`() {
        val main = listOf(SourceFile("Main.kt", "package com.fahrnerlabs.nomadtrack\nclass MainActivity\n"))
        assertTrue(MainDebugReferenceCheck.findViolations(main, debugSources).isEmpty())
    }

    @Test
    fun `a debug class referenced from main is a violation`() {
        val main = listOf(SourceFile("Main.kt", "val receiver = DebugScenarioReceiver()\n"))
        assertEquals(
            listOf(DebugReferenceViolation("Main.kt", "DebugScenarioReceiver")),
            MainDebugReferenceCheck.findViolations(main, debugSources),
        )
    }

    @Test
    fun `a debug only package referenced from main is a violation`() {
        val main = listOf(
            SourceFile(
                "Main.kt",
                "package com.fahrnerlabs.nomadtrack\nimport com.fahrnerlabs.nomadtrack.debug.scenario.*\n",
            ),
        )
        assertEquals(
            listOf(DebugReferenceViolation("Main.kt", "com.fahrnerlabs.nomadtrack.debug.scenario")),
            MainDebugReferenceCheck.findViolations(main, debugSources),
        )
    }

    @Test
    fun `a debug class referenced from the main manifest is a violation`() {
        val main = listOf(
            SourceFile(
                "AndroidManifest.xml",
                """<application android:name=".debug.scenario.DebugScenarioReceiver" />""",
            ),
        )
        assertEquals(
            listOf(DebugReferenceViolation("AndroidManifest.xml", "DebugScenarioReceiver")),
            MainDebugReferenceCheck.findViolations(main, debugSources),
        )
    }

    @Test
    fun `comments mentioning debug classes do not count`() {
        val main = listOf(
            SourceFile(
                "Main.kt",
                "// DebugScenarioReceiver lives only in debug\n/* ScenarioSampleData */\nclass MainActivity\n",
            ),
        )
        assertTrue(MainDebugReferenceCheck.findViolations(main, debugSources).isEmpty())
    }
}
