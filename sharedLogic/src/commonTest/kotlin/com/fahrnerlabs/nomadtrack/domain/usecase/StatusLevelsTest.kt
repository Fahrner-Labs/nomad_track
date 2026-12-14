package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StatusLevelsTest {

    @Test
    fun `default limit thresholds follow the fixed owner rule`() {
        data class Case(
            val kind: LimitKind,
            val limitDays: Int,
            val daysUsed: Int,
            val expected: StatusLevel,
        )

        val cases = listOf(
            // Schengen 90: warning from 72 used (18 left), danger from 86 (4 left).
            Case(LimitKind.SCHENGEN, 90, 71, StatusLevel.NORMAL),
            Case(LimitKind.SCHENGEN, 90, 72, StatusLevel.WARNING),
            Case(LimitKind.SCHENGEN, 90, 85, StatusLevel.WARNING),
            Case(LimitKind.SCHENGEN, 90, 86, StatusLevel.DANGER),
            Case(LimitKind.SCHENGEN, 90, 90, StatusLevel.DANGER),
            Case(LimitKind.SCHENGEN, 90, 91, StatusLevel.DANGER),
            // 30-day stay: warning from day 23 (7 left), danger from day 28 (2 left).
            Case(LimitKind.STAY_PERMISSION, 30, 22, StatusLevel.NORMAL),
            Case(LimitKind.STAY_PERMISSION, 30, 23, StatusLevel.WARNING),
            Case(LimitKind.STAY_PERMISSION, 30, 27, StatusLevel.WARNING),
            Case(LimitKind.STAY_PERMISSION, 30, 28, StatusLevel.DANGER),
            Case(LimitKind.STAY_PERMISSION, 30, 30, StatusLevel.DANGER),
            Case(LimitKind.STAY_PERMISSION, 30, 31, StatusLevel.DANGER),
            // 14-day stay: warning at 4 left (used 10), danger at 1 left (used 13).
            Case(LimitKind.STAY_PERMISSION, 14, 9, StatusLevel.NORMAL),
            Case(LimitKind.STAY_PERMISSION, 14, 10, StatusLevel.WARNING),
            Case(LimitKind.STAY_PERMISSION, 14, 12, StatusLevel.WARNING),
            Case(LimitKind.STAY_PERMISSION, 14, 13, StatusLevel.DANGER),
        )

        cases.forEach { case ->
            assertEquals(
                case.expected,
                statusLevel(
                    StatusCheck.Limit(case.kind, case.limitDays, case.daysUsed),
                ),
                "$case",
            )
        }
    }

    @Test
    fun `tax-type limits are capped at Warning and warn from 146 used`() {
        data class Case(val daysUsed: Int, val expected: StatusLevel)
        val cases = listOf(
            Case(145, StatusLevel.NORMAL),
            Case(146, StatusLevel.WARNING),
            Case(182, StatusLevel.WARNING),
            Case(183, StatusLevel.WARNING),
            Case(200, StatusLevel.WARNING),
        )

        cases.forEach { case ->
            assertEquals(
                case.expected,
                taxLimitStatusLevel(daysUsed = case.daysUsed, thresholdDays = 183),
                "daysUsed=${case.daysUsed}",
            )
        }
    }

    @Test
    fun `document expiry thresholds follow the type`() {
        data class Case(
            val kind: DocumentKind,
            val daysLeft: Int,
            val expected: StatusLevel,
        )

        val cases = listOf(
            // Passport: warning at 180 or less, danger at 90 or less or expired.
            Case(DocumentKind.PASSPORT, 181, StatusLevel.NORMAL),
            Case(DocumentKind.PASSPORT, 180, StatusLevel.WARNING),
            Case(DocumentKind.PASSPORT, 91, StatusLevel.WARNING),
            Case(DocumentKind.PASSPORT, 90, StatusLevel.DANGER),
            Case(DocumentKind.PASSPORT, 0, StatusLevel.DANGER),
            Case(DocumentKind.PASSPORT, -1, StatusLevel.DANGER),
            // Residence permit / long-term visa: warning 90, danger 45.
            Case(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, 91, StatusLevel.NORMAL),
            Case(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, 90, StatusLevel.WARNING),
            Case(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, 46, StatusLevel.WARNING),
            Case(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, 45, StatusLevel.DANGER),
            Case(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, -1, StatusLevel.DANGER),
            // Stay permission expiry line uses the permit rule 90 / 45.
            Case(DocumentKind.STAY_PERMISSION, 90, StatusLevel.WARNING),
            Case(DocumentKind.STAY_PERMISSION, 45, StatusLevel.DANGER),
            // Other document: warning 90, danger 30.
            Case(DocumentKind.OTHER_DOCUMENT, 91, StatusLevel.NORMAL),
            Case(DocumentKind.OTHER_DOCUMENT, 90, StatusLevel.WARNING),
            Case(DocumentKind.OTHER_DOCUMENT, 31, StatusLevel.WARNING),
            Case(DocumentKind.OTHER_DOCUMENT, 30, StatusLevel.DANGER),
            Case(DocumentKind.OTHER_DOCUMENT, -1, StatusLevel.DANGER),
        )

        cases.forEach { case ->
            assertEquals(
                case.expected,
                statusLevel(StatusCheck.Expiry(case.kind, case.daysLeft)),
                "$case",
            )
        }
    }

    @Test
    fun `custom warning leads move the warning point and never move danger`() {
        data class Case(
            val check: StatusCheck,
            val thresholds: StatusThresholds,
            val expected: StatusLevel,
        )

        val cases = listOf(
            Case(
                StatusCheck.Limit(LimitKind.SCHENGEN, 90, 60),
                StatusThresholds(schengenWarningDays = 30),
                StatusLevel.WARNING,
            ),
            Case(
                StatusCheck.Limit(LimitKind.SCHENGEN, 90, 59),
                StatusThresholds(schengenWarningDays = 30),
                StatusLevel.NORMAL,
            ),
            Case(
                StatusCheck.Limit(LimitKind.SCHENGEN, 90, 86),
                StatusThresholds(schengenWarningDays = 30),
                StatusLevel.DANGER,
            ),
            Case(
                taxCheck(daysUsed = 162),
                StatusThresholds(taxWarningDays = 20),
                StatusLevel.WARNING,
            ),
            Case(
                taxCheck(daysUsed = 161),
                StatusThresholds(taxWarningDays = 20),
                StatusLevel.NORMAL,
            ),
            Case(
                StatusCheck.Limit(LimitKind.STAY_PERMISSION, 30, 18),
                StatusThresholds(stayPermissionWarningPercent = 40),
                StatusLevel.WARNING,
            ),
            Case(
                StatusCheck.Limit(LimitKind.STAY_PERMISSION, 30, 17),
                StatusThresholds(stayPermissionWarningPercent = 40),
                StatusLevel.NORMAL,
            ),
            Case(
                StatusCheck.Expiry(DocumentKind.PASSPORT, 365),
                StatusThresholds(passportWarningDays = 365),
                StatusLevel.WARNING,
            ),
            Case(
                StatusCheck.Expiry(DocumentKind.PASSPORT, 366),
                StatusThresholds(passportWarningDays = 365),
                StatusLevel.NORMAL,
            ),
            Case(
                StatusCheck.Expiry(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, 120),
                StatusThresholds(residencePermitWarningDays = 120),
                StatusLevel.WARNING,
            ),
            Case(
                StatusCheck.Expiry(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, 121),
                StatusThresholds(residencePermitWarningDays = 120),
                StatusLevel.NORMAL,
            ),
            Case(
                StatusCheck.Expiry(DocumentKind.OTHER_DOCUMENT, 60),
                StatusThresholds(otherDocumentWarningDays = 60),
                StatusLevel.WARNING,
            ),
            Case(
                StatusCheck.Expiry(DocumentKind.OTHER_DOCUMENT, 61),
                StatusThresholds(otherDocumentWarningDays = 60),
                StatusLevel.NORMAL,
            ),
        )

        cases.forEach { case ->
            assertEquals(case.expected, statusLevel(case.check, case.thresholds), "$case")
        }
    }

    @Test
    fun `out-of-range warning leads are bounded and cannot be later than danger`() {
        data class Case(
            val check: StatusCheck,
            val thresholds: StatusThresholds,
            val expected: StatusLevel,
        )

        val cases = listOf(
            // Schengen days clamp to 5..45.
            Case(
                StatusCheck.Limit(LimitKind.SCHENGEN, 90, 85),
                StatusThresholds(schengenWarningDays = 1),
                StatusLevel.WARNING,
            ),
            Case(
                StatusCheck.Limit(LimitKind.SCHENGEN, 90, 84),
                StatusThresholds(schengenWarningDays = 1),
                StatusLevel.NORMAL,
            ),
            Case(
                StatusCheck.Limit(LimitKind.SCHENGEN, 90, 45),
                StatusThresholds(schengenWarningDays = 999),
                StatusLevel.WARNING,
            ),
            Case(
                StatusCheck.Limit(LimitKind.SCHENGEN, 90, 44),
                StatusThresholds(schengenWarningDays = 999),
                StatusLevel.NORMAL,
            ),
            // Tax warning cannot be later than danger: for L=182 danger is 9 left.
            Case(
                taxCheck(daysUsed = 173),
                StatusThresholds(taxWarningDays = 1),
                StatusLevel.WARNING,
            ),
            Case(
                taxCheck(daysUsed = 172),
                StatusThresholds(taxWarningDays = 1),
                StatusLevel.NORMAL,
            ),
            // Stay permission share clamps to 10..50.
            Case(
                StatusCheck.Limit(LimitKind.STAY_PERMISSION, 90, 81),
                StatusThresholds(stayPermissionWarningPercent = 1),
                StatusLevel.WARNING,
            ),
            Case(
                StatusCheck.Limit(LimitKind.STAY_PERMISSION, 90, 80),
                StatusThresholds(stayPermissionWarningPercent = 1),
                StatusLevel.NORMAL,
            ),
            Case(
                StatusCheck.Limit(LimitKind.STAY_PERMISSION, 90, 45),
                StatusThresholds(stayPermissionWarningPercent = 100),
                StatusLevel.WARNING,
            ),
            Case(
                StatusCheck.Limit(LimitKind.STAY_PERMISSION, 90, 44),
                StatusThresholds(stayPermissionWarningPercent = 100),
                StatusLevel.NORMAL,
            ),
            // Document days clamp to 60..365, then at least the danger point.
            Case(
                StatusCheck.Expiry(DocumentKind.PASSPORT, 91),
                StatusThresholds(passportWarningDays = 1),
                StatusLevel.NORMAL,
            ),
            Case(
                StatusCheck.Expiry(DocumentKind.PASSPORT, 90),
                StatusThresholds(passportWarningDays = 1),
                StatusLevel.DANGER,
            ),
            Case(
                StatusCheck.Expiry(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, 60),
                StatusThresholds(residencePermitWarningDays = 1),
                StatusLevel.WARNING,
            ),
            Case(
                StatusCheck.Expiry(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, 61),
                StatusThresholds(residencePermitWarningDays = 1),
                StatusLevel.NORMAL,
            ),
            Case(
                StatusCheck.Expiry(DocumentKind.OTHER_DOCUMENT, 365),
                StatusThresholds(otherDocumentWarningDays = 999),
                StatusLevel.WARNING,
            ),
            Case(
                StatusCheck.Expiry(DocumentKind.OTHER_DOCUMENT, 366),
                StatusThresholds(otherDocumentWarningDays = 999),
                StatusLevel.NORMAL,
            ),
            // A warning is never later than danger even if the stored value says earlier.
            Case(
                StatusCheck.Expiry(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, 46),
                StatusThresholds(residencePermitWarningDays = 60),
                StatusLevel.WARNING,
            ),
            Case(
                StatusCheck.Expiry(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, 45),
                StatusThresholds(residencePermitWarningDays = 60),
                StatusLevel.DANGER,
            ),
        )

        cases.forEach { case ->
            assertEquals(case.expected, statusLevel(case.check, case.thresholds), "$case")
        }
    }

    @Test
    fun `missing stored values fall back to the defaults`() {
        val missing = StatusThresholds(
            schengenWarningDays = null,
            taxWarningDays = null,
            stayPermissionWarningPercent = null,
            passportWarningDays = null,
            residencePermitWarningDays = null,
            otherDocumentWarningDays = null,
        )
        val checks = listOf(
            StatusCheck.Limit(LimitKind.SCHENGEN, 90, 72) to StatusLevel.WARNING,
            StatusCheck.Limit(LimitKind.SCHENGEN, 90, 86) to StatusLevel.DANGER,
            taxCheck(daysUsed = 146) to StatusLevel.WARNING,
            StatusCheck.Limit(LimitKind.STAY_PERMISSION, 30, 23) to StatusLevel.WARNING,
            StatusCheck.Limit(LimitKind.STAY_PERMISSION, 30, 28) to StatusLevel.DANGER,
            StatusCheck.Expiry(DocumentKind.PASSPORT, 180) to StatusLevel.WARNING,
            StatusCheck.Expiry(DocumentKind.PASSPORT, 90) to StatusLevel.DANGER,
            StatusCheck.Expiry(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, 90) to StatusLevel.WARNING,
            StatusCheck.Expiry(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, 45) to StatusLevel.DANGER,
            StatusCheck.Expiry(DocumentKind.OTHER_DOCUMENT, 90) to StatusLevel.WARNING,
            StatusCheck.Expiry(DocumentKind.OTHER_DOCUMENT, 30) to StatusLevel.DANGER,
        )

        checks.forEach { (check, expected) ->
            assertEquals(expected, statusLevel(check, missing), "$check")
            assertEquals(expected, statusLevel(check, StatusThresholds.Default), "$check default")
        }
    }

    @Test
    fun `document type derivation uses existing fields only`() {
        data class DocCase(val type: PersonalDocumentType, val expected: DocumentKind)
        listOf(
            DocCase(PersonalDocumentType.PASSPORT, DocumentKind.PASSPORT),
            DocCase(PersonalDocumentType.RESIDENCE_PERMIT, DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA),
            DocCase(PersonalDocumentType.ID_CARD, DocumentKind.OTHER_DOCUMENT),
            DocCase(PersonalDocumentType.DRIVERS_LICENSE, DocumentKind.OTHER_DOCUMENT),
            DocCase(PersonalDocumentType.OTHER, DocumentKind.OTHER_DOCUMENT),
        ).forEach { case ->
            assertEquals(case.expected, case.type.documentKind(), "${case.type}")
        }

        data class VisaCase(
            val type: VisaType,
            val maxStayDays: Int?,
            val expected: DocumentKind,
        )
        val visaCases = listOf(
            VisaCase(VisaType.RESIDENCE, null, DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA),
            VisaCase(VisaType.RESIDENCE, 365, DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA),
            VisaCase(VisaType.WORK, null, DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA),
            VisaCase(VisaType.STUDENT, 90, DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA),
            VisaCase(VisaType.TOURIST, 30, DocumentKind.STAY_PERMISSION),
            VisaCase(VisaType.BUSINESS, 90, DocumentKind.STAY_PERMISSION),
            VisaCase(VisaType.TRANSIT, 5, DocumentKind.STAY_PERMISSION),
            VisaCase(VisaType.NO_VISA_REQUIRED, 30, DocumentKind.STAY_PERMISSION),
            VisaCase(VisaType.OTHER, 14, DocumentKind.STAY_PERMISSION),
            VisaCase(VisaType.TOURIST, null, DocumentKind.OTHER_DOCUMENT),
            VisaCase(VisaType.BUSINESS, null, DocumentKind.OTHER_DOCUMENT),
            VisaCase(VisaType.TRANSIT, null, DocumentKind.OTHER_DOCUMENT),
            VisaCase(VisaType.NO_VISA_REQUIRED, null, DocumentKind.OTHER_DOCUMENT),
            VisaCase(VisaType.OTHER, null, DocumentKind.OTHER_DOCUMENT),
        )
        visaCases.forEach { case ->
            assertEquals(
                case.expected,
                case.type.documentKind(case.maxStayDays),
                "${case.type}, maxStayDays=${case.maxStayDays}",
            )
        }
    }

    @Test
    fun `stay permission status takes the worse of the stay countdown and expiry`() {
        // 30-day stay on day 23 is Warning; expiry is far away -> Warning.
        assertEquals(
            StatusLevel.WARNING,
            visaStatusLevel(
                type = VisaType.TOURIST,
                maxStayDays = 30,
                daysUntilExpiry = 200,
                daysUsedInCountry = 23,
            ),
        )
        // Expiry is Danger (<=45) while the stay is warning -> Danger wins.
        assertEquals(
            StatusLevel.DANGER,
            visaStatusLevel(
                type = VisaType.TOURIST,
                maxStayDays = 30,
                daysUntilExpiry = 45,
                daysUsedInCountry = 23,
            ),
        )
        // Overstay on a stay permission is Danger even if expiry is far away.
        assertEquals(
            StatusLevel.DANGER,
            visaStatusLevel(
                type = VisaType.TOURIST,
                maxStayDays = 30,
                daysUntilExpiry = 200,
                daysUsedInCountry = 31,
            ),
        )
        // Without stay count data the expiry line still uses the permit rule.
        assertEquals(
            StatusLevel.WARNING,
            visaStatusLevel(
                type = VisaType.TOURIST,
                maxStayDays = 30,
                daysUntilExpiry = 90,
            ),
        )
        // A long-term visa uses 90 / 45.
        assertEquals(
            StatusLevel.WARNING,
            visaStatusLevel(
                type = VisaType.WORK,
                maxStayDays = 365,
                daysUntilExpiry = 90,
                daysUsedInCountry = 0,
            ),
        )
    }

    @Test
    fun `personal document status handles null expiry and type-specific rules`() {
        assertEquals(
            StatusLevel.NORMAL,
            personalDocumentStatusLevel(PersonalDocumentType.PASSPORT, daysRemaining = null),
        )
        assertEquals(
            StatusLevel.WARNING,
            personalDocumentStatusLevel(PersonalDocumentType.PASSPORT, daysRemaining = 180),
        )
        assertEquals(
            StatusLevel.DANGER,
            personalDocumentStatusLevel(PersonalDocumentType.PASSPORT, daysRemaining = 90),
        )
        assertEquals(
            StatusLevel.WARNING,
            personalDocumentStatusLevel(PersonalDocumentType.RESIDENCE_PERMIT, daysRemaining = 90),
        )
        assertEquals(
            StatusLevel.DANGER,
            personalDocumentStatusLevel(PersonalDocumentType.RESIDENCE_PERMIT, daysRemaining = 45),
        )
        assertEquals(
            StatusLevel.DANGER,
            personalDocumentStatusLevel(PersonalDocumentType.DRIVERS_LICENSE, daysRemaining = 30),
        )
        // Thresholds flow through the same function.
        assertEquals(
            StatusLevel.WARNING,
            personalDocumentStatusLevel(
                PersonalDocumentType.PASSPORT,
                daysRemaining = 300,
                thresholds = StatusThresholds(passportWarningDays = 300),
            ),
        )
    }

    @Test
    fun `loud element selection orders danger before warning then earliest consequence`() {
        data class Item(val name: String)
        val limit = Item("limit")
        val document = Item("document")

        fun candidate(
            item: Item,
            level: StatusLevel,
            kind: StatusItemKind,
            date: LocalDate,
        ) = StatusCandidate(item, level, kind, date)

        val day1 = LocalDate(2026, 12, 20)
        val day2 = LocalDate(2026, 12, 21)
        val day3 = LocalDate(2026, 12, 22)

        // Danger beats a warning with an earlier consequence.
        assertEquals(
            document,
            selectLoudElement(
                listOf(
                    candidate(limit, StatusLevel.WARNING, StatusItemKind.LIMIT, day1),
                    candidate(document, StatusLevel.DANGER, StatusItemKind.DOCUMENT, day3),
                ),
            )?.item,
        )
        // Same level: earliest consequence wins.
        assertEquals(
            document,
            selectLoudElement(
                listOf(
                    candidate(document, StatusLevel.WARNING, StatusItemKind.DOCUMENT, day1),
                    candidate(limit, StatusLevel.WARNING, StatusItemKind.LIMIT, day2),
                ),
            )?.item,
        )
        // Same level and date: a limit beats a document.
        assertEquals(
            limit,
            selectLoudElement(
                listOf(
                    candidate(document, StatusLevel.WARNING, StatusItemKind.DOCUMENT, day1),
                    candidate(limit, StatusLevel.WARNING, StatusItemKind.LIMIT, day1),
                ),
            )?.item,
        )
        // Calm items still select the nearest one, limit before document on a tie.
        assertEquals(
            document,
            selectLoudElement(
                listOf(
                    candidate(limit, StatusLevel.NORMAL, StatusItemKind.LIMIT, day2),
                    candidate(document, StatusLevel.NORMAL, StatusItemKind.DOCUMENT, day1),
                ),
            )?.item,
        )
        assertEquals(
            limit,
            selectLoudElement(
                listOf(
                    candidate(document, StatusLevel.NORMAL, StatusItemKind.DOCUMENT, day1),
                    candidate(limit, StatusLevel.NORMAL, StatusItemKind.LIMIT, day1),
                ),
            )?.item,
        )
        assertNull(selectLoudElement(emptyList<StatusCandidate<Item>>()))
    }

    @Test
    fun `only warning and danger are loud`() {
        assertEquals(listOf(false, false, true, true), StatusLevel.entries.map { it.isLoud })
    }

    private fun taxCheck(daysUsed: Int) =
        StatusCheck.Limit(LimitKind.TAX, limitDays = 182, daysUsed = daysUsed)
}
