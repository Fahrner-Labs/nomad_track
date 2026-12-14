package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import kotlin.test.Test
import kotlin.test.assertEquals

class ReminderStepsTest {

    @Test
    fun `visa reminder steps follow the status-level warning danger seven and day points`() {
        data class Case(
            val type: VisaType,
            val maxStayDays: Int?,
            val thresholds: StatusThresholds,
            val expected: List<Int>,
        )

        val cases = listOf(
            // Residence permit / long-term visa: warning 90, danger 45.
            Case(VisaType.RESIDENCE, null, StatusThresholds.Default, listOf(0, 7, 45, 90)),
            Case(VisaType.WORK, null, StatusThresholds.Default, listOf(0, 7, 45, 90)),
            Case(VisaType.STUDENT, null, StatusThresholds.Default, listOf(0, 7, 45, 90)),
            // Stay permission expiry line uses the permit rule 90 / 45.
            Case(VisaType.TOURIST, 30, StatusThresholds.Default, listOf(0, 7, 45, 90)),
            Case(VisaType.NO_VISA_REQUIRED, 90, StatusThresholds.Default, listOf(0, 7, 45, 90)),
            // Other visa types without a maximum stay: warning 90, danger 30.
            Case(VisaType.TOURIST, null, StatusThresholds.Default, listOf(0, 7, 30, 90)),
            Case(VisaType.BUSINESS, null, StatusThresholds.Default, listOf(0, 7, 30, 90)),
            Case(VisaType.TRANSIT, null, StatusThresholds.Default, listOf(0, 7, 30, 90)),
            Case(VisaType.OTHER, null, StatusThresholds.Default, listOf(0, 7, 30, 90)),
            // A custom warning lead replaces the warning point; danger stays fixed.
            Case(
                VisaType.RESIDENCE,
                null,
                StatusThresholds(residencePermitWarningDays = 120),
                listOf(0, 7, 45, 120),
            ),
            Case(
                VisaType.TOURIST,
                null,
                StatusThresholds(otherDocumentWarningDays = 60),
                listOf(0, 7, 30, 60),
            ),
            // Out-of-range leads clamp and never sit later than danger.
            Case(
                VisaType.RESIDENCE,
                null,
                StatusThresholds(residencePermitWarningDays = 1),
                listOf(0, 7, 45, 60),
            ),
            Case(
                VisaType.TOURIST,
                null,
                StatusThresholds(otherDocumentWarningDays = 999),
                listOf(0, 7, 30, 365),
            ),
        )

        cases.forEach { case ->
            assertEquals(
                case.expected,
                visaReminderSteps(case.type, case.maxStayDays, case.thresholds),
                "$case",
            )
        }
    }

    @Test
    fun `reminder steps land on the status-level warning and danger points`() {
        val thresholds = StatusThresholds(
            residencePermitWarningDays = 120,
            otherDocumentWarningDays = 75,
        )
        data class Case(
            val type: VisaType,
            val maxStayDays: Int?,
            val warning: Int,
            val danger: Int,
        )

        val cases = listOf(
            Case(VisaType.RESIDENCE, null, warning = 120, danger = 45),
            Case(VisaType.TOURIST, 30, warning = 120, danger = 45),
            Case(VisaType.TOURIST, null, warning = 75, danger = 30),
        )

        cases.forEach { case ->
            val kind = case.type.documentKind(case.maxStayDays)
            val steps = visaReminderSteps(case.type, case.maxStayDays, thresholds)
            assertEquals(case.warning, steps.max(), "$case")
            assertEquals(case.danger, steps[2], "$case")
            assertEquals(
                StatusLevel.WARNING,
                statusLevel(StatusCheck.Expiry(kind, case.warning), thresholds),
                "$case",
            )
            assertEquals(
                StatusLevel.NORMAL,
                statusLevel(StatusCheck.Expiry(kind, case.warning + 1), thresholds),
                "$case",
            )
            assertEquals(
                StatusLevel.DANGER,
                statusLevel(StatusCheck.Expiry(kind, case.danger), thresholds),
                "$case",
            )
        }
    }
}
