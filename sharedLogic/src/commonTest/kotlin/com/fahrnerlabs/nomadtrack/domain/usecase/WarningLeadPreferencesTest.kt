package com.fahrnerlabs.nomadtrack.domain.usecase

import kotlin.test.Test
import kotlin.test.assertEquals

class WarningLeadPreferencesTest {

    @Test
    fun `defaults come from the status-levels rules`() {
        val expected = mapOf(
            WarningLeadKind.SCHENGEN to 18,
            WarningLeadKind.TAX to 36,
            WarningLeadKind.STAY_PERMISSION to 20,
            WarningLeadKind.PASSPORT to 180,
            WarningLeadKind.RESIDENCE_PERMIT to 90,
            WarningLeadKind.OTHER_DOCUMENT to 90,
        )
        expected.forEach { (kind, value) ->
            assertEquals(value, kind.defaultValue, "$kind default")
            assertEquals(value, StatusThresholds.Default.warningLead(kind), "$kind resolved default")
        }
    }

    @Test
    fun `bounds clamp custom values and keep valid values`() {
        expectedBounds.forEach { (kind, bounds) ->
            val tooLow = StatusThresholds.Default.withWarningLead(kind, bounds.first - 100)
            val tooHigh = StatusThresholds.Default.withWarningLead(kind, bounds.last + 100)
            val valid = StatusThresholds.Default.withWarningLead(kind, bounds.first + 1)
            assertEquals(bounds, kind.range, "$kind range")
            assertEquals(bounds.first, tooLow.warningLead(kind), "$kind low clamp")
            assertEquals(bounds.last, tooHigh.warningLead(kind), "$kind high clamp")
            assertEquals(bounds.first + 1, valid.warningLead(kind), "$kind valid value")
        }
    }

    @Test
    fun `reset to defaults clears every custom lead`() {
        var custom = StatusThresholds.Default
        expectedBounds.keys.forEach { kind ->
            val nonDefault = (expectedBounds.getValue(kind).first + 1)
                .takeIf { it != kind.defaultValue }
                ?: (expectedBounds.getValue(kind).first + 2)
            custom = custom.withWarningLead(kind, nonDefault)
        }
        val reset = custom.resetWarningLeads()
        assertEquals(StatusThresholds.Default, reset)
        WarningLeadKind.entries.forEach { kind ->
            assertEquals(kind.defaultValue, reset.warningLead(kind), "$kind after reset")
        }
    }

    @Test
    fun `warning can never be later than danger and danger stays fixed`() {
        val schengen = StatusThresholds.Default.withWarningLead(WarningLeadKind.SCHENGEN, 1)
        assertEquals(
            StatusLevel.WARNING,
            statusLevel(StatusCheck.Limit(LimitKind.SCHENGEN, 90, 85), schengen),
        )
        assertEquals(
            StatusLevel.NORMAL,
            statusLevel(StatusCheck.Limit(LimitKind.SCHENGEN, 90, 84), schengen),
        )
        assertEquals(
            StatusLevel.DANGER,
            statusLevel(StatusCheck.Limit(LimitKind.SCHENGEN, 90, 86), schengen),
        )

        val tax = StatusThresholds.Default.withWarningLead(WarningLeadKind.TAX, 1)
        assertEquals(StatusLevel.WARNING, taxLimitStatusLevel(173, thresholds = tax))
        assertEquals(StatusLevel.NORMAL, taxLimitStatusLevel(172, thresholds = tax))

        val passport = StatusThresholds.Default.withWarningLead(WarningLeadKind.PASSPORT, 1)
        assertEquals(
            StatusLevel.NORMAL,
            statusLevel(StatusCheck.Expiry(DocumentKind.PASSPORT, 91), passport),
        )
        assertEquals(
            StatusLevel.DANGER,
            statusLevel(StatusCheck.Expiry(DocumentKind.PASSPORT, 90), passport),
        )
    }

    @Test
    fun `a larger warning lead moves the warning point before danger`() {
        val thresholds = StatusThresholds.Default.withWarningLead(WarningLeadKind.SCHENGEN, 30)
        assertEquals(
            StatusLevel.WARNING,
            statusLevel(StatusCheck.Limit(LimitKind.SCHENGEN, 90, 60), thresholds),
        )
        assertEquals(
            StatusLevel.NORMAL,
            statusLevel(StatusCheck.Limit(LimitKind.SCHENGEN, 90, 59), thresholds),
        )
        assertEquals(
            StatusLevel.DANGER,
            statusLevel(StatusCheck.Limit(LimitKind.SCHENGEN, 90, 86), thresholds),
        )
    }

    private val expectedBounds = mapOf(
        WarningLeadKind.SCHENGEN to 5..45,
        WarningLeadKind.TAX to 5..45,
        WarningLeadKind.STAY_PERMISSION to 10..50,
        WarningLeadKind.PASSPORT to 60..365,
        WarningLeadKind.RESIDENCE_PERMIT to 60..365,
        WarningLeadKind.OTHER_DOCUMENT to 60..365,
    )
}
