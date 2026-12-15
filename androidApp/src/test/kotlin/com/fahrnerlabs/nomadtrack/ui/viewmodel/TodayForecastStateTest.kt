package com.fahrnerlabs.nomadtrack.ui.viewmodel

import com.fahrnerlabs.nomadtrack.debug.scenario.scenarioTodayLimits
import com.fahrnerlabs.nomadtrack.domain.usecase.NoSchengenForecastReason
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayLimitKind
import com.fahrnerlabs.nomadtrack.ui.model.DebugScenario
import com.fahrnerlabs.nomadtrack.ui.model.TodayForecastUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayItemUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayLimitsUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayForecastStateTest {

    @Test
    fun `every seeded no-forecast scenario carries its sentence reason on the Today Schengen card`() {
        val expected = mapOf(
            DebugScenario.LITTLE_DATA to NoSchengenForecastReason.TOO_FEW_RECORDED_DAYS,
            DebugScenario.FORECAST_TOO_FEW_RECORDED_DAYS to NoSchengenForecastReason.TOO_FEW_RECORDED_DAYS,
            DebugScenario.FORECAST_NO_CURRENT_STAY to NoSchengenForecastReason.NO_CURRENT_STAY,
            DebugScenario.FORECAST_OUTSIDE_AREA to NoSchengenForecastReason.OUTSIDE_AREA,
            DebugScenario.OUTSIDE_VISA_ON_ARRIVAL to NoSchengenForecastReason.OUTSIDE_AREA,
            DebugScenario.FORECAST_LIMIT_ALREADY_REACHED to NoSchengenForecastReason.LIMIT_ALREADY_REACHED,
            DebugScenario.FORECAST_NOT_WITHIN_HORIZON to NoSchengenForecastReason.NOT_WITHIN_HORIZON,
            DebugScenario.ALL_CLEAR to NoSchengenForecastReason.NOT_WITHIN_HORIZON,
        )

        expected.forEach { (scenario, reason) ->
            val schengen = schengenLimit(scenarioTodayLimits(scenario))
            assertNotNull("${scenario.key} must show a Schengen Today card", schengen)
            val forecast = schengen!!.forecast
            assertTrue(
                "${scenario.key} must show an unavailable forecast, was $forecast",
                forecast is TodayForecastUi.Unavailable,
            )
            assertEquals(
                "${scenario.key} forecast reason",
                reason,
                (forecast as TodayForecastUi.Unavailable).reason,
            )
        }
    }

    @Test
    fun `every seeded estimate scenario reaches an Estimate forecast on the Today Schengen card`() {
        val estimates = listOf(
            DebugScenario.INSIDE_SCHENGEN_WARNING,
            DebugScenario.INSIDE_SCHENGEN_DANGER,
            DebugScenario.FORECAST_SHOWN,
        )

        estimates.forEach { scenario ->
            val forecast = schengenLimit(scenarioTodayLimits(scenario))!!.forecast
            assertTrue("${scenario.key} forecast was $forecast", forecast is TodayForecastUi.Estimate)
        }
    }

    @Test
    fun `not applicable and empty scenarios show no Schengen Today card`() {
        assertNull(schengenLimit(scenarioTodayLimits(DebugScenario.FORECAST_NOT_APPLICABLE)))
        assertNull(schengenLimit(scenarioTodayLimits(DebugScenario.EMPTY)))
    }

    private fun schengenLimit(limits: TodayLimitsUi?): TodayItemUi.Limit? {
        if (limits == null) return null
        return (listOf(limits.hero) + limits.others)
            .filterIsInstance<TodayItemUi.Limit>()
            .firstOrNull { it.kind == TodayLimitKind.SCHENGEN }
    }
}
