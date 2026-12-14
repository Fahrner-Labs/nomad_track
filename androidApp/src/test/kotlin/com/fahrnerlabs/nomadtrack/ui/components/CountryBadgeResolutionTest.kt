package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CountryBadgeResolutionTest {

    @Test
    fun `the three contract sizes resolve to flags`() {
        assertEquals(
            CountryBadgeVisual.Flag(R.drawable.flag_de),
            resolveCountryBadgeVisual("DE", CountryBadgeDefaults.countryHeaderSize),
        )
        assertEquals(
            CountryBadgeVisual.Flag(R.drawable.flag_fr),
            resolveCountryBadgeVisual("FR", CountryBadgeDefaults.currentStaySize),
        )
        assertEquals(
            CountryBadgeVisual.Flag(R.drawable.flag_jp),
            resolveCountryBadgeVisual("JP", CountryBadgeDefaults.rowSize),
        )
    }

    @Test
    fun `the minimum flag size is 40 dp`() {
        assertEquals(40.dp, CountryBadgeDefaults.minimumFlagSize)
        assertEquals(56.dp, CountryBadgeDefaults.countryHeaderSize)
        assertEquals(44.dp, CountryBadgeDefaults.currentStaySize)
        assertEquals(40.dp, CountryBadgeDefaults.rowSize)
    }

    @Test
    fun `below the minimum size a known code becomes a neutral code badge`() {
        assertEquals(
            CountryBadgeVisual.Neutral("DE"),
            resolveCountryBadgeVisual("DE", 39.dp),
        )
        assertEquals(
            CountryBadgeVisual.Neutral("DE"),
            resolveCountryBadgeVisual("DE", 24.dp),
        )
    }

    @Test
    fun `an unknown country code becomes a neutral code badge at every size`() {
        assertEquals(
            CountryBadgeVisual.Neutral("ZZ"),
            resolveCountryBadgeVisual("ZZ", CountryBadgeDefaults.countryHeaderSize),
        )
        assertEquals(
            CountryBadgeVisual.Neutral("ZZ"),
            resolveCountryBadgeVisual("ZZ", CountryBadgeDefaults.rowSize),
        )
        assertEquals(
            CountryBadgeVisual.Neutral("ZZ"),
            resolveCountryBadgeVisual("ZZ", 24.dp),
        )
    }

    @Test
    fun `country codes are trimmed and upper-cased`() {
        assertEquals(
            CountryBadgeVisual.Flag(R.drawable.flag_de),
            resolveCountryBadgeVisual(" de ", CountryBadgeDefaults.rowSize),
        )
        assertEquals(
            CountryBadgeVisual.Neutral("ZZ"),
            resolveCountryBadgeVisual("zz", CountryBadgeDefaults.rowSize),
        )
    }

    @Test
    fun `a blank country code shows a question mark in the neutral badge`() {
        assertEquals(
            CountryBadgeVisual.Neutral("?"),
            resolveCountryBadgeVisual("  ", CountryBadgeDefaults.rowSize),
        )
    }

    @Test
    fun `every country in the catalogue has a bundled flag`() {
        val missing = CountryCatalog.all
            .map { it.first }
            .filterNot { resolveCountryBadgeVisual(it, CountryBadgeDefaults.rowSize) is CountryBadgeVisual.Flag }
        assertTrue("missing flags: $missing", missing.isEmpty())
    }

    @Test
    fun `the European Union flag is bundled for the Schengen card`() {
        assertEquals(
            CountryBadgeVisual.Flag(R.drawable.flag_eu),
            resolveCountryBadgeVisual("EU", CountryBadgeDefaults.rowSize),
        )
    }

    @Test
    fun `muting levels are the design contract fallbacks and never change the badge kind`() {
        assertEquals(1f, FlagMuting.None.saturation)
        assertEquals(1f, FlagMuting.None.brightness)
        assertEquals(0.75f, FlagMuting.Level1.saturation)
        assertEquals(0.92f, FlagMuting.Level1.brightness)
        assertEquals(0.5f, FlagMuting.Level2.saturation)
        assertEquals(0.85f, FlagMuting.Level2.brightness)
        FlagMuting.entries.forEach { muting ->
            assertEquals(
                CountryBadgeVisual.Flag(R.drawable.flag_de),
                resolveCountryBadgeVisual("DE", CountryBadgeDefaults.rowSize),
            )
        }
    }
}
