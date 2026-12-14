package com.fahrnerlabs.nomadtrack.screenshot

import com.fahrnerlabs.nomadtrack.domain.applock.AppLockTimeout
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.ui.screens.RemindersAndWarningsUi
import com.fahrnerlabs.nomadtrack.ui.model.CountryStatUi
import com.fahrnerlabs.nomadtrack.ui.model.OverviewSampleData
import com.fahrnerlabs.nomadtrack.ui.model.PersonalDocumentUi
import com.fahrnerlabs.nomadtrack.ui.model.ProfileUiState
import com.fahrnerlabs.nomadtrack.ui.model.RecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.SchengenUi
import com.fahrnerlabs.nomadtrack.ui.model.StatsUiState
import com.fahrnerlabs.nomadtrack.ui.model.StaysUiState
import com.fahrnerlabs.nomadtrack.ui.model.VisaUi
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

    val visasState = VisasUiState(
        visas = listOf(
            VisaUi(
                id = 1,
                countryCode = "FR",
                countryName = "France",
                type = VisaType.TOURIST,
                isSchengenScope = true,
                validFromEpochMs = now - 40 * MS_PER_DAY,
                validUntilEpochMs = now + 50 * MS_PER_DAY,
                daysRemaining = 50,
                isExpired = false,
                multiEntry = true,
                maxStayDays = 90,
            ),
            VisaUi(
                id = 2,
                countryCode = "JP",
                countryName = "Japan",
                type = VisaType.TOURIST,
                isSchengenScope = false,
                validFromEpochMs = now - 30 * MS_PER_DAY,
                validUntilEpochMs = now + 60 * MS_PER_DAY,
                daysRemaining = 60,
                isExpired = false,
                multiEntry = true,
                maxStayDays = 90,
            ),
            VisaUi(
                id = 3,
                countryCode = "US",
                countryName = "United States",
                type = VisaType.BUSINESS,
                isSchengenScope = false,
                validFromEpochMs = now - 90 * MS_PER_DAY,
                validUntilEpochMs = now - 20 * MS_PER_DAY,
                daysRemaining = 0,
                isExpired = true,
                multiEntry = false,
                maxStayDays = 180,
            ),
        ),
    )

    val statsState = StatsUiState(
        period = StatsPeriod.CalendarYear(2024),
        totalDaysTracked = 106,
        countriesVisited = 5,
        schengen = SchengenUi(daysInWindow = 28),
        countries = listOf(
            CountryStatUi("DE", "Germany", days = 42),
            CountryStatUi("PT", "Portugal", days = 22),
            CountryStatUi("ES", "Spain", days = 16),
            CountryStatUi("IT", "Italy", days = 13),
            CountryStatUi("FR", "France", days = 13),
        ),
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
        totalDaysTracked = 106,
        countriesVisited = 5,
        statsPeriod = StatsPeriod.CalendarYear(2024),
    )

    val appLockTimeout = AppLockTimeout.AFTER_5_MINUTES

    val remindersUi = RemindersAndWarningsUi(
        warningLeads = StatusThresholds.Default,
        documentRemindersEnabled = true,
        visaRemindersEnabled = true,
        tripVisaRemindersEnabled = true,
    )
}
