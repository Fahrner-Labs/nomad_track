package com.fahrnerlabs.nomadtrack.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NumericSelectorModelTest {

    private val days = NumericSelectorSpec(
        label = "Warn me when this many days are left",
        unit = "days",
        min = 5.0,
        max = 45.0,
        step = 1.0,
        defaultValue = 18.0,
    )

    private val passport = NumericSelectorSpec(
        label = "Remind before a passport expires",
        unit = "days",
        min = 60.0,
        max = 365.0,
        step = 5.0,
        defaultValue = 180.0,
    )

    @Test
    fun `snap rounds to the nearest step and clamps to the range`() {
        assertEquals(5.0, days.snap(-10.0), 0.0)
        assertEquals(18.0, days.snap(17.6), 0.0)
        assertEquals(18.0, days.snap(18.4), 0.0)
        assertEquals(45.0, days.snap(100.0), 0.0)
        assertEquals(60.0, passport.snap(62.0), 0.0)
        assertEquals(65.0, passport.snap(63.0), 0.0)
        assertEquals(365.0, passport.snap(500.0), 0.0)
    }

    @Test
    fun `snap handles decimal steps without floating point drift`() {
        val ppO2 = NumericSelectorSpec(
            label = "ppO2",
            unit = "bar",
            min = 1.0,
            max = 1.6,
            step = 0.1,
            defaultValue = 1.4,
        )

        assertEquals(7, ppO2.valueCount)
        assertEquals(1.2, ppO2.snap(1.24), 0.0)
        assertEquals(1.3, ppO2.snap(1.27), 0.0)
        assertEquals("1.2", ppO2.formatNumber(ppO2.snap(1.24)))
        assertEquals("1.4 bar", ppO2.formatWithUnit(ppO2.snap(1.4)))
    }

    @Test
    fun `value count and last value follow the step grid without passing max`() {
        val unaligned = NumericSelectorSpec(
            label = "Unaligned",
            unit = "",
            min = 0.0,
            max = 10.0,
            step = 3.0,
            defaultValue = 9.0,
        )

        assertEquals(4, unaligned.valueCount)
        assertEquals(9.0, unaligned.lastValue, 0.0)
        assertEquals(9.0, unaligned.snap(10.0), 0.0)
        assertEquals(9.0, unaligned.snap(11.0), 0.0)
    }

    @Test
    fun `range rules reject a non-positive step and a reversed range`() {
        assertThrowsIllegalArgument { days.copy(step = 0.0) }
        assertThrowsIllegalArgument { days.copy(step = -1.0) }
        assertThrowsIllegalArgument { days.copy(min = 10.0, max = 5.0) }
        assertThrowsIllegalArgument { days.copy(defaultValue = Double.NaN) }
        assertThrowsIllegalArgument { days.copy(min = Double.POSITIVE_INFINITY) }
    }

    @Test
    fun `size rule picks plus minus quick picks and ruler at the thresholds`() {
        fun specWithCount(count: Int) = NumericSelectorSpec(
            label = "Test",
            unit = "",
            min = 1.0,
            max = count.toDouble(),
            step = 1.0,
            defaultValue = 1.0,
        )

        assertEquals(NumericSelectorMode.PlusMinus, specWithCount(10).mode())
        assertEquals(NumericSelectorMode.QuickPicks, specWithCount(11).mode())
        assertEquals(NumericSelectorMode.QuickPicks, specWithCount(30).mode())
        assertEquals(NumericSelectorMode.Ruler, specWithCount(31).mode())

        val tuned = NumericSelectorTuning(smallRangeMaxValues = 5, mediumRangeMaxValues = 20)
        assertEquals(NumericSelectorMode.PlusMinus, specWithCount(5).mode(tuned))
        assertEquals(NumericSelectorMode.QuickPicks, specWithCount(6).mode(tuned))
        assertEquals(NumericSelectorMode.Ruler, specWithCount(21).mode(tuned))
    }

    @Test
    fun `step moves by one or more steps and clamps at both ends`() {
        assertEquals(19.0, days.advance(18.0, direction = 1), 0.0)
        assertEquals(17.0, days.advance(18.0, direction = -1), 0.0)
        assertEquals(21.0, days.advance(18.0, direction = 1, multiplier = 3), 0.0)
        assertEquals(45.0, days.advance(44.0, direction = 1, multiplier = 3), 0.0)
        assertEquals(5.0, days.advance(6.0, direction = -1, multiplier = 10), 0.0)
    }

    @Test
    fun `draft reset restores the old value and default restores the default`() {
        val open = NumericSelectorDraft.open(days, initialValue = 12.0)
        assertEquals(12.0, open.originalValue, 0.0)
        assertEquals(12.0, open.value, 0.0)

        val stepped = open.adjust(1).adjust(1).adjust(1)
        assertEquals(15.0, stepped.value, 0.0)
        assertEquals(12.0, stepped.originalValue, 0.0)
        assertEquals(12.0, stepped.reset().value, 0.0)

        val defaulted = stepped.restoreDefault()
        assertEquals(18.0, defaulted.value, 0.0)
        assertEquals(12.0, defaulted.originalValue, 0.0)

        val outside = NumericSelectorDraft.open(days, initialValue = 100.0)
        assertEquals(45.0, outside.value, 0.0)
        assertEquals(45.0, outside.originalValue, 0.0)
    }

    @Test
    fun `typed values are parsed snapped clamped and invalid text keeps the value`() {
        val open = NumericSelectorDraft.open(passport, initialValue = 240.0)

        assertEquals(65.0, open.setFromText("63").value, 0.0)
        assertEquals(365.0, open.setFromText("500").value, 0.0)
        assertEquals(60.0, open.setFromText("1").value, 0.0)
        assertEquals(240.0, open.setFromText("not a number").value, 0.0)

        val decimal = NumericSelectorSpec("ppO2", "bar", 1.0, 1.6, 0.1, 1.4)
        val decimalDraft = NumericSelectorDraft.open(decimal, 1.4)
        assertEquals(1.3, decimalDraft.setFromText(" 1,27 ").value, 0.0)
        assertEquals(1.6, decimalDraft.setFromText("1.9").value, 0.0)
    }

    @Test
    fun `quick picks include min default old value quartiles and max deduplicated and sorted`() {
        val medium = NumericSelectorSpec(
            label = "Share",
            unit = "%",
            min = 10.0,
            max = 30.0,
            step = 1.0,
            defaultValue = 20.0,
        )

        assertEquals(
            listOf(10.0, 12.0, 15.0, 20.0, 25.0, 30.0),
            medium.quickPicks(oldValue = 12.0),
        )
        assertEquals(
            listOf(10.0, 15.0, 20.0, 25.0, 30.0),
            medium.quickPicks(oldValue = 20.0),
        )
        assertEquals(
            listOf(60.0, 135.0, 180.0, 215.0, 250.0, 290.0, 365.0),
            NumericSelectorSpec(
                label = "Passport",
                unit = "days",
                min = 60.0,
                max = 365.0,
                step = 5.0,
                defaultValue = 180.0,
            ).quickPicks(oldValue = 250.0),
        )
    }

    @Test
    fun `format prints whole numbers without a decimal suffix`() {
        assertEquals("18", days.formatNumber(18.0))
        assertEquals("18 days", days.formatWithUnit(18.0))
        assertEquals("18", NumericSelectorSpec("x", "", 1.0, 20.0, 1.0, 10.0).formatWithUnit(18.0))
    }

    @Test
    fun `haptic throttle gates ticks closer than the minimum gap`() {
        val throttle = HapticTickThrottle(minGapMs = 35)

        assertTrue(throttle.shouldTick(nowMs = 100))
        assertFalse(throttle.shouldTick(nowMs = 110))
        assertFalse(throttle.shouldTick(nowMs = 134))
        assertTrue(throttle.shouldTick(nowMs = 135))
        assertTrue(throttle.shouldTick(nowMs = 200))
    }

    private fun assertThrowsIllegalArgument(block: () -> Unit) {
        try {
            block()
        } catch (_: IllegalArgumentException) {
            return
        }
        throw AssertionError("Expected IllegalArgumentException")
    }
}
