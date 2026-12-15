package com.fahrnerlabs.nomadtrack.domain.usecase

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LimitReminderStepsTest {

    @Test
    fun `limit steps are the warning point danger point seven days and the day reached`() {
        data class Case(
            val check: StatusCheck.Limit,
            val thresholds: StatusThresholds,
            val expected: List<Pair<LimitReminderStepKind, Int>>,
        )

        val cases = listOf(
            // Schengen 90: warning at 72 used (18 left), 7 days at 83, danger at 86, reached at 90.
            Case(
                StatusCheck.Limit(LimitKind.SCHENGEN, 90, 0),
                StatusThresholds.Default,
                listOf(
                    LimitReminderStepKind.WARNING to 72,
                    LimitReminderStepKind.SEVEN_DAYS to 83,
                    LimitReminderStepKind.DANGER to 86,
                    LimitReminderStepKind.REACHED to 90,
                ),
            ),
            // 183-day rule (L = 182, reached at 183): warning at 146, 7 days at 175, reached at 183.
            // Tax-type limits have no danger step.
            Case(
                StatusCheck.Limit(LimitKind.TAX, RESIDENCY_THRESHOLD_DAYS - 1, 0),
                StatusThresholds.Default,
                listOf(
                    LimitReminderStepKind.WARNING to 146,
                    LimitReminderStepKind.SEVEN_DAYS to 175,
                    LimitReminderStepKind.REACHED to 183,
                ),
            ),
            // 30-day stay permission: warning point and 7 days coincide at 23 used; danger at 28.
            Case(
                StatusCheck.Limit(LimitKind.STAY_PERMISSION, 30, 0),
                StatusThresholds.Default,
                listOf(
                    LimitReminderStepKind.WARNING to 23,
                    LimitReminderStepKind.DANGER to 28,
                    LimitReminderStepKind.REACHED to 30,
                ),
            ),
            // 14-day stay permission: 7 days at 7, warning at 10, danger at 13, reached at 14.
            Case(
                StatusCheck.Limit(LimitKind.STAY_PERMISSION, 14, 0),
                StatusThresholds.Default,
                listOf(
                    LimitReminderStepKind.SEVEN_DAYS to 7,
                    LimitReminderStepKind.WARNING to 10,
                    LimitReminderStepKind.DANGER to 13,
                    LimitReminderStepKind.REACHED to 14,
                ),
            ),
            // Custom warning leads move the warning point only; danger stays fixed.
            Case(
                StatusCheck.Limit(LimitKind.SCHENGEN, 90, 0),
                StatusThresholds(schengenWarningDays = 30),
                listOf(
                    LimitReminderStepKind.WARNING to 60,
                    LimitReminderStepKind.SEVEN_DAYS to 83,
                    LimitReminderStepKind.DANGER to 86,
                    LimitReminderStepKind.REACHED to 90,
                ),
            ),
            Case(
                StatusCheck.Limit(LimitKind.TAX, RESIDENCY_THRESHOLD_DAYS - 1, 0),
                StatusThresholds(taxWarningDays = 20),
                listOf(
                    LimitReminderStepKind.WARNING to 162,
                    LimitReminderStepKind.SEVEN_DAYS to 175,
                    LimitReminderStepKind.REACHED to 183,
                ),
            ),
            Case(
                StatusCheck.Limit(LimitKind.STAY_PERMISSION, 30, 0),
                StatusThresholds(stayPermissionWarningPercent = 40),
                listOf(
                    LimitReminderStepKind.WARNING to 18,
                    LimitReminderStepKind.SEVEN_DAYS to 23,
                    LimitReminderStepKind.DANGER to 28,
                    LimitReminderStepKind.REACHED to 30,
                ),
            ),
        )

        cases.forEach { case ->
            assertEquals(
                case.expected.map { (kind, at) -> LimitReminderStep(kind, at) },
                limitReminderSteps(case.check, case.thresholds),
                "$case",
            )
        }
    }

    @Test
    fun `warning point lands where statusLevel turns warning`() {
        val thresholds = StatusThresholds(schengenWarningDays = 30, taxWarningDays = 20)
        val checks = listOf(
            StatusCheck.Limit(LimitKind.SCHENGEN, 90, 0),
            StatusCheck.Limit(LimitKind.TAX, RESIDENCY_THRESHOLD_DAYS - 1, 0),
            StatusCheck.Limit(LimitKind.STAY_PERMISSION, 30, 0),
        )
        checks.forEach { check ->
            val warningUsed = check.limitDays - limitReminderWarningLead(check, thresholds)
            val before = check.copy(daysUsed = warningUsed - 1)
            val at = check.copy(daysUsed = warningUsed)
            assertEquals(StatusLevel.NORMAL, statusLevel(before, thresholds), "$check before")
            assertEquals(StatusLevel.WARNING, statusLevel(at, thresholds), "$check at")
        }
    }

    @Test
    fun `limit danger step is absent for tax and present at the danger point elsewhere`() {
        val schengen = StatusCheck.Limit(LimitKind.SCHENGEN, 90, 0)
        assertTrue(limitReminderSteps(schengen).any { it.kind == LimitReminderStepKind.DANGER })
        val tax = StatusCheck.Limit(LimitKind.TAX, RESIDENCY_THRESHOLD_DAYS - 1, 0)
        assertTrue(limitReminderSteps(tax).none { it.kind == LimitReminderStepKind.DANGER })

        val danger = limitReminderSteps(schengen).first { it.kind == LimitReminderStepKind.DANGER }
        assertEquals(
            StatusLevel.WARNING,
            statusLevel(schengen.copy(daysUsed = danger.atDaysUsed - 1)),
        )
        assertEquals(
            StatusLevel.DANGER,
            statusLevel(schengen.copy(daysUsed = danger.atDaysUsed)),
        )
    }
}
