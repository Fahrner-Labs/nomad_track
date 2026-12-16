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

    @Test
    fun `the licences list attributes Lucide with the ISC and Feather MIT notices`() {
        val component = OPEN_SOURCE_COMPONENTS.single { it.name.contains("Lucide", ignoreCase = true) }
        assertTrue(component.license.contains("ISC"))
        assertTrue(component.license.contains("Copyright (c) 2026 Lucide Icons and Contributors"))
        assertTrue(component.license.contains("MIT"))
        assertTrue(component.license.contains("Copyright (c) 2013-present Cole Bemis"))
        assertTrue(component.url == "https://lucide.dev")
    }
}
