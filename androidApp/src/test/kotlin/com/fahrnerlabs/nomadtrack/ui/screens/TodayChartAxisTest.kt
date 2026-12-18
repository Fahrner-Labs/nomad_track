package com.fahrnerlabs.nomadtrack.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayChartAxisTest {

    private val left = 34f
    private val right = 337f
    private val gap = 4f
    private val todayWidth = 28f
    private val startWidth = 34f
    private val endWidth = 34f

    @Test
    fun `end date label is dropped when it would collide with Today at year end`() {
        val plan = planChartAxisLabels(
            left = left,
            right = right,
            todayX = 330f,
            todayWidth = todayWidth,
            startWidth = startWidth,
            endWidth = endWidth,
            gap = gap,
        )

        assertTrue(plan.showStart)
        assertFalse(plan.showEnd)
        assertEquals(right - todayWidth, plan.todayLeft, 0.01f)
    }

    @Test
    fun `start date label is dropped when it would collide with Today at year start`() {
        val plan = planChartAxisLabels(
            left = left,
            right = right,
            todayX = 36f,
            todayWidth = todayWidth,
            startWidth = startWidth,
            endWidth = endWidth,
            gap = gap,
        )

        assertFalse(plan.showStart)
        assertTrue(plan.showEnd)
        assertEquals(left, plan.todayLeft, 0.01f)
    }

    @Test
    fun `both date labels stay when they clear Today`() {
        val plan = planChartAxisLabels(
            left = left,
            right = right,
            todayX = 200f,
            todayWidth = todayWidth,
            startWidth = startWidth,
            endWidth = endWidth,
            gap = gap,
        )

        assertTrue(plan.showStart)
        assertTrue(plan.showEnd)
        assertEquals(186f, plan.todayLeft, 0.01f)
    }
}
