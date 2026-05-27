package com.fahrnerlabs.nomadtrack.domain.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class VisaCoverageTest {

    @Test
    fun singleScopeCoversOnlyIssuingCountry() {
        val visa = visa(countryCode = "VN", scope = VisaScope.SINGLE)
        assertTrue(visa.covers("VN"))
        assertFalse(visa.covers("TH"))
        assertFalse(visa.covers("FR"))
    }

    @Test
    fun schengenScopeCoversAnySchengenMember() {
        val visa = visa(countryCode = "FR", scope = VisaScope.SCHENGEN)
        assertTrue(visa.covers("FR"))
        assertTrue(visa.covers("IT"))
        assertTrue(visa.covers("DE"))
        assertTrue(visa.covers("BG"))
    }

    @Test
    fun schengenScopeDoesNotCoverNonMembers() {
        val visa = visa(countryCode = "FR", scope = VisaScope.SCHENGEN)
        assertFalse(visa.covers("GB"))
        assertFalse(visa.covers("IE"))
        assertFalse(visa.covers("US"))
        assertFalse(visa.covers("AD")) // Andorra deliberately excluded from SCHENGEN_COUNTRIES
    }

    private fun visa(countryCode: String, scope: VisaScope): Visa {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
        return Visa(
            id = 1,
            countryCode = countryCode,
            type = VisaType.TOURIST,
            scope = scope,
            documentNumber = null,
            issuedAt = null,
            validFrom = now - 30.days,
            validUntil = now + 30.days,
            maxStayDays = null,
            multiEntry = true,
            notes = null,
            createdAt = now - 30.days,
        )
    }
}
