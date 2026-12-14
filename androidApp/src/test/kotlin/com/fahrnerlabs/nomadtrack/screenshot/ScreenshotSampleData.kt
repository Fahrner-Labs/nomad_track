package com.fahrnerlabs.nomadtrack.screenshot

import com.fahrnerlabs.nomadtrack.domain.applock.AppLockTimeout
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.usecase.DocumentKind
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.VisasDocumentSource
import com.fahrnerlabs.nomadtrack.ui.screens.RemindersAndWarningsUi
import com.fahrnerlabs.nomadtrack.ui.model.CountryStatUi
import com.fahrnerlabs.nomadtrack.ui.model.MonthStatUi
import com.fahrnerlabs.nomadtrack.ui.model.OverviewSampleData
import com.fahrnerlabs.nomadtrack.ui.model.PersonalDocumentUi
import com.fahrnerlabs.nomadtrack.ui.model.ProfileUiState
import com.fahrnerlabs.nomadtrack.ui.model.RecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.StatsUiState
import com.fahrnerlabs.nomadtrack.ui.model.StaysUiState
import com.fahrnerlabs.nomadtrack.ui.model.VisasDocumentUi
import com.fahrnerlabs.nomadtrack.ui.model.VisasSectionUi
import com.fahrnerlabs.nomadtrack.ui.model.VisasUiState
import com.fahrnerlabs.nomadtrack.ui.util.MS_PER_DAY

/**
 * UI states for the screenshot goldens. The stays mirror [OverviewSampleData]
 * (and therefore [com.fahrnerlabs.nomadtrack.data.seed.SampleDataSeeder]) so the
 * images match what the debug build shows; visas, stats and documents are the
 * same people, dates and countries extended to the screens the seeder does not fill.
 */
object ScreenshotSampleData {

    private val now = OverviewSampleData.now.toEpochMilliseconds()

    private val stays = listOf(
        RecentStayUi(6, "DE", "Germany", now - 12 * MS_PER_DAY, null, 13, StayConfidence.HIGH),
        RecentStayUi(5, "FR", "France", now - 24 * MS_PER_DAY, now - 12 * MS_PER_DAY, 13, StayConfidence.HIGH),
        RecentStayUi(4, "IT", "Italy", now - 36 * MS_PER_DAY, now - 24 * MS_PER_DAY, 13, StayConfidence.HIGH),
        RecentStayUi(3, "ES", "Spain", now - 51 * MS_PER_DAY, now - 36 * MS_PER_DAY, 16, StayConfidence.HIGH),
        RecentStayUi(2, "PT", "Portugal", now - 72 * MS_PER_DAY, now - 51 * MS_PER_DAY, 22, StayConfidence.HIGH),
        RecentStayUi(1, "MA", "Morocco", now - 87 * MS_PER_DAY, now - 72 * MS_PER_DAY, 16, StayConfidence.MEDIUM),
    )

    val staysState = StaysUiState(stays = stays)

    private val thailandStayPermission = VisasDocumentUi(
        source = VisasDocumentSource.VISA,
        id = 1,
        countryCode = "TH",
        countryName = "Thailand",
        kind = DocumentKind.STAY_PERMISSION,
        level = StatusLevel.DANGER,
        expiryLevel = StatusLevel.GOOD,
        stayLevel = StatusLevel.DANGER,
        daysLeft = 300,
        validUntilEpochMs = now + 300 * MS_PER_DAY,
        maxStayDays = 30,
        daysUsedOnStay = 29,
        entryEpochMs = now - 28 * MS_PER_DAY,
        visaType = VisaType.NO_VISA_REQUIRED,
    )

    private val japanStayPermission = VisasDocumentUi(
        source = VisasDocumentSource.VISA,
        id = 2,
        countryCode = "JP",
        countryName = "Japan",
        kind = DocumentKind.STAY_PERMISSION,
        level = StatusLevel.GOOD,
        expiryLevel = StatusLevel.GOOD,
        stayLevel = StatusLevel.GOOD,
        daysLeft = 202,
        validUntilEpochMs = now + 202 * MS_PER_DAY,
        maxStayDays = 90,
        daysUsedOnStay = 14,
        entryEpochMs = now - 13 * MS_PER_DAY,
        visaType = VisaType.TOURIST,
    )

    private val portugalResidencePermit = VisasDocumentUi(
        source = VisasDocumentSource.PERSONAL_DOCUMENT,
        id = 3,
        countryCode = "PT",
        countryName = "Portugal",
        kind = DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA,
        level = StatusLevel.WARNING,
        expiryLevel = StatusLevel.WARNING,
        daysLeft = 70,
        validUntilEpochMs = now + 70 * MS_PER_DAY,
        personalDocumentType = PersonalDocumentType.RESIDENCE_PERMIT,
    )

    private val germanyPassport = VisasDocumentUi(
        source = VisasDocumentSource.PERSONAL_DOCUMENT,
        id = 4,
        countryCode = "DE",
        countryName = "Germany",
        kind = DocumentKind.PASSPORT,
        level = StatusLevel.GOOD,
        expiryLevel = StatusLevel.GOOD,
        daysLeft = 900,
        validUntilEpochMs = now + 900 * MS_PER_DAY,
        personalDocumentType = PersonalDocumentType.PASSPORT,
    )

    val visasState = VisasUiState(
        loud = thailandStayPermission,
        sections = listOf(
            VisasSectionUi(DocumentKind.STAY_PERMISSION, listOf(japanStayPermission)),
            VisasSectionUi(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, listOf(portugalResidencePermit)),
            VisasSectionUi(DocumentKind.PASSPORT, listOf(germanyPassport)),
        ),
    )

    val visasClearState = VisasUiState(
        sections = listOf(
            VisasSectionUi(DocumentKind.STAY_PERMISSION, listOf(japanStayPermission)),
            VisasSectionUi(
                DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA,
                listOf(
                    portugalResidencePermit.copy(
                        level = StatusLevel.GOOD,
                        expiryLevel = StatusLevel.GOOD,
                        daysLeft = 700,
                        validUntilEpochMs = now + 700 * MS_PER_DAY,
                    ),
                ),
            ),
            VisasSectionUi(DocumentKind.PASSPORT, listOf(germanyPassport)),
        ),
    )

    val visasEmptyState = VisasUiState()

    val visasLoadingState = VisasUiState(isLoading = true)

    private val statsCountries = listOf(
        CountryStatUi("DE", "Germany", days = 142),
        CountryStatUi("PT", "Portugal", days = 58),
        CountryStatUi("ES", "Spain", days = 41),
        CountryStatUi("IT", "Italy", days = 33),
        CountryStatUi("FR", "France", days = 12),
    )

    private fun statsMonths(days: List<Int>): List<MonthStatUi> =
        days.mapIndexed { index, value -> MonthStatUi(month = index + 1, days = value) }

    val statsState = StatsUiState(
        period = StatsPeriod.CalendarYear(2024),
        recordedDays = 286,
        totalDaysTracked = 286,
        countriesVisited = 5,
        borderCrossings = 11,
        longestStayDays = 61,
        countries = statsCountries,
        daysByMonth = statsMonths(listOf(18, 20, 16, 22, 26, 24, 22, 28, 24, 30, 28, 28)),
        averageDaysByMonth = 24,
    )

    val statsWarningState = StatsUiState(
        period = StatsPeriod.CalendarYear(2024),
        recordedDays = 286,
        totalDaysTracked = 286,
        countriesVisited = 5,
        borderCrossings = 11,
        longestStayDays = 150,
        countries = listOf(
            CountryStatUi(
                "DE",
                "Germany",
                days = 150,
                level = StatusLevel.WARNING,
                isLoud = true,
            ),
            CountryStatUi("PT", "Portugal", days = 58),
            CountryStatUi("ES", "Spain", days = 41),
            CountryStatUi("IT", "Italy", days = 33),
            CountryStatUi("FR", "France", days = 4),
        ),
        daysByMonth = statsMonths(listOf(24, 26, 22, 28, 30, 25, 27, 24, 22, 20, 18, 20)),
        averageDaysByMonth = 24,
    )

    val statsLittleDataState = StatsUiState(
        period = StatsPeriod.CalendarYear(2024),
        recordedDays = 9,
        totalDaysTracked = 9,
        countriesVisited = 1,
        borderCrossings = 1,
        longestStayDays = 9,
        countries = listOf(CountryStatUi("DE", "Germany", days = 9)),
    )

    val statsEmptyState = StatsUiState(
        period = StatsPeriod.CalendarYear(2024),
    )

    val statsLoadingState = StatsUiState(
        isLoading = true,
    )

    val documents = listOf(
        PersonalDocumentUi(
            id = 1,
            type = PersonalDocumentType.PASSPORT,
            countryCode = "DE",
            countryName = "Germany",
            documentNumber = "C01X00T47",
            fullName = "Anna Fahrner",
            validUntilEpochMs = now + 900 * MS_PER_DAY,
            daysRemaining = 900,
            isExpired = false,
        ),
        PersonalDocumentUi(
            id = 2,
            type = PersonalDocumentType.RESIDENCE_PERMIT,
            countryCode = "JP",
            countryName = "Japan",
            documentNumber = "AB1234567",
            fullName = "Anna Fahrner",
            validUntilEpochMs = now + 45 * MS_PER_DAY,
            daysRemaining = 45,
            isExpired = false,
        ),
        PersonalDocumentUi(
            id = 3,
            type = PersonalDocumentType.DRIVERS_LICENSE,
            countryCode = "DE",
            countryName = "Germany",
            documentNumber = null,
            fullName = "Anna Fahrner",
            validUntilEpochMs = now - 30 * MS_PER_DAY,
            daysRemaining = 0,
            isExpired = true,
        ),
    )

    val profileState = ProfileUiState(
        documents = documents,
        citizenships = listOf("DE"),
        borderCrossingsThisYear = 11,
    )

    val profileEmptyState = ProfileUiState(
        documents = emptyList(),
        citizenships = emptyList(),
        borderCrossingsThisYear = 0,
    )

    val profileLoadingState = ProfileUiState(
        documents = emptyList(),
        isLoading = true,
    )

    val appLockTimeout = AppLockTimeout.AFTER_5_MINUTES

    val remindersUi = RemindersAndWarningsUi(
        warningLeads = StatusThresholds.Default,
        documentRemindersEnabled = true,
        visaRemindersEnabled = true,
        tripVisaRemindersEnabled = true,
    )
}
