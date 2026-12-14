package com.fahrnerlabs.nomadtrack.legal

import org.junit.Assert.assertTrue
import org.junit.Test

class LegalLinksTest {

    @Test
    fun `the licences list attributes circle-flags with its MIT notice`() {
        val component = OPEN_SOURCE_COMPONENTS.single { it.name.contains("circle-flags", ignoreCase = true) }
        assertTrue(component.license.contains("MIT"))
        assertTrue(component.license.contains("Copyright (c) 2026 HatScripts"))
        assertTrue(component.url == "https://github.com/HatScripts/circle-flags")
    }
}
