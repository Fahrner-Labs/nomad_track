package com.fahrnerlabs.nomadtrack.screenshot

import com.fahrnerlabs.nomadtrack.domain.applock.AppLockTimeout
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.usecase.DocumentKind
import com.fahrnerlabs.nomadtrack.domain.usecase.ExpiredDocumentState
import com.fahrnerlabs.nomadtrack.domain.usecase.RESIDENCY_THRESHOLD_DAYS
import com.fahrnerlabs.nomadtrack.domain.usecase.computePeriodStats
import com.fahrnerlabs.nomadtrack.domain.usecase.countRecordedDays
import com.fahrnerlabs.nomadtrack.domain.usecase.countryCumulativeHistory
import com.fahrnerlabs.nomadtrack.domain.usecase.countryDetailChartsAvailable
import com.fahrnerlabs.nomadtrack.domain.usecase.countryDetailLimitStatus
import com.fahrnerlabs.nomadtrack.domain.usecase.inclusiveStayDays
import com.fahrnerlabs.nomadtrack.domain.usecase.projectResidencyThreshold
import com.fahrnerlabs.nomadtrack.domain.usecase.stayDateChanges
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.VisasDocumentSource
import com.fahrnerlabs.nomadtrack.ui.screens.RemindersAndWarningsUi
import com.fahrnerlabs.nomadtrack.ui.model.BackupSeverity
import com.fahrnerlabs.nomadtrack.ui.model.BackupStatusUi
import com.fahrnerlabs.nomadtrack.ui.model.CountryDetailStayUi
import com.fahrnerlabs.nomadtrack.ui.model.CountryDetailUiState
import com.fahrnerlabs.nomadtrack.ui.model.CountryStatUi
import com.fahrnerlabs.nomadtrack.ui.model.CountryVisaSummaryUi
import com.fahrnerlabs.nomadtrack.ui.model.GapUi
import com.fahrnerlabs.nomadtrack.ui.model.MonthStatUi
import com.fahrnerlabs.nomadtrack.ui.model.OverviewSampleData
import com.fahrnerlabs.nomadtrack.ui.model.PendingStayUi
import com.fahrnerlabs.nomadtrack.ui.model.PersonalDocumentUi
import com.fahrnerlabs.nomadtrack.ui.model.ProfileUiState
import com.fahrnerlabs.nomadtrack.ui.model.RecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.StatsUiState
import com.fahrnerlabs.nomadtrack.ui.model.StaysUiState
import com.fahrnerlabs.nomadtrack.ui.model.TodayChartPointUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayChartUi
import com.fahrnerlabs.nomadtrack.ui.model.VisaPromptUi
import com.fahrnerlabs.nomadtrack.ui.model.VisasDocumentUi
import com.fahrnerlabs.nomadtrack.ui.model.VisasSchengenUi
import com.fahrnerlabs.nomadtrack.ui.model.VisasSectionUi
import com.fahrnerlabs.nomadtrack.ui.model.VisasUiState
import com.fahrnerlabs.nomadtrack.ui.util.MS_PER_DAY
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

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

    val overviewRowsState = OverviewSampleData.insideState.copy(
        gaps = listOf(GapUi(now - 3 * MS_PER_DAY, now - 2 * MS_PER_DAY, 2)),
        visaPrompt = VisaPromptUi("JP", "Japan"),
        pendingStay = PendingStayUi("TH", "Thailand", 2, 3, 45 * 60_000L, 60 * 60_000L),
        backupStatus = BackupStatusUi(ageDays = 12, severity = BackupSeverity.STALE),
        weakDaysCount = 3,
    )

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

    private val vietnamPastStay = VisasDocumentUi(
        source = VisasDocumentSource.VISA,
        id = 5,
        countryCode = "VN",
        countryName = "Vietnam",
        kind = DocumentKind.STAY_PERMISSION,
        level = StatusLevel.NORMAL,
        expiryLevel = StatusLevel.DANGER,
        daysLeft = -30,
        validUntilEpochMs = now - 30 * MS_PER_DAY,
        visaType = VisaType.TOURIST,
        expiredState = ExpiredDocumentState.QUIET_SUPERSEDED,
    )

    private val thailandPastStay = VisasDocumentUi(
        source = VisasDocumentSource.VISA,
        id = 6,
        countryCode = "TH",
        countryName = "Thailand",
        kind = DocumentKind.STAY_PERMISSION,
        level = StatusLevel.NORMAL,
        expiryLevel = StatusLevel.DANGER,
        daysLeft = -60,
        validUntilEpochMs = now - 60 * MS_PER_DAY,
        visaType = VisaType.TOURIST,
        expiredState = ExpiredDocumentState.QUIET_NOT_RELEVANT,
    )

    private val indonesiaPastStay = VisasDocumentUi(
        source = VisasDocumentSource.VISA,
        id = 8,
        countryCode = "ID",
        countryName = "Indonesia",
        kind = DocumentKind.STAY_PERMISSION,
        level = StatusLevel.NORMAL,
        expiryLevel = StatusLevel.DANGER,
        daysLeft = -90,
        validUntilEpochMs = now - 90 * MS_PER_DAY,
        visaType = VisaType.TOURIST,
        expiredState = ExpiredDocumentState.QUIET_NOT_RELEVANT,
    )

    private val schengenRow = VisasSchengenUi(
        daysUsed = 41,
        daysLeft = 49,
        level = StatusLevel.NORMAL,
        citizenshipUnknown = false,
    )

    val visasState = VisasUiState(
        loud = thailandStayPermission,
        schengen = schengenRow,
        sections = listOf(
            VisasSectionUi(DocumentKind.STAY_PERMISSION, listOf(japanStayPermission)),
            VisasSectionUi(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, listOf(portugalResidencePermit)),
            VisasSectionUi(DocumentKind.PASSPORT, listOf(germanyPassport)),
        ),
        past = listOf(vietnamPastStay, thailandPastStay, indonesiaPastStay),
    )

    val visasSchengenCitizenState = visasState.copy(schengen = null)

    val visasSchengenUnknownState = visasState.copy(
        schengen = schengenRow.copy(citizenshipUnknown = true),
    )

    val visasLongState = visasState.copy(
        sections = listOf(
            VisasSectionUi(
                DocumentKind.STAY_PERMISSION,
                listOf(
                    japanStayPermission,
                    thailandStayPermission.copy(
                        source = VisasDocumentSource.VISA,
                        id = 20,
                        countryCode = "AE",
                        countryName = "United Arab Emirates",
                        level = StatusLevel.GOOD,
                        expiryLevel = StatusLevel.GOOD,
                        stayLevel = StatusLevel.GOOD,
                        daysLeft = 300,
                        maxStayDays = 30,
                        daysUsedOnStay = 12,
                        visaType = VisaType.TOURIST,
                    ),
                ),
            ),
            VisasSectionUi(
                DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA,
                listOf(
                    portugalResidencePermit.copy(
                        id = 21,
                        countryCode = "BA",
                        countryName = "Bosnia and Herzegovina",
                    ),
                ),
            ),
            VisasSectionUi(DocumentKind.PASSPORT, listOf(germanyPassport)),
        ),
    )

    val visasManyState = visasState.copy(
        sections = listOf(
            VisasSectionUi(
                DocumentKind.STAY_PERMISSION,
                listOf(
                    japanStayPermission,
                    japanStayPermission.copy(id = 10, countryCode = "TH", countryName = "Thailand"),
                    japanStayPermission.copy(id = 11, countryCode = "VN", countryName = "Vietnam"),
                    japanStayPermission.copy(id = 12, countryCode = "TR", countryName = "Türkiye"),
                    japanStayPermission.copy(id = 13, countryCode = "MX", countryName = "Mexico"),
                ),
            ),
            VisasSectionUi(
                DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA,
                listOf(
                    portugalResidencePermit,
                    portugalResidencePermit.copy(id = 14, countryCode = "ES", countryName = "Spain"),
                    portugalResidencePermit.copy(id = 15, countryCode = "TH", countryName = "Thailand"),
                    portugalResidencePermit.copy(id = 16, countryCode = "AE", countryName = "United Arab Emirates"),
                ),
            ),
            VisasSectionUi(
                DocumentKind.PASSPORT,
                listOf(
                    germanyPassport,
                    germanyPassport.copy(id = 17, source = VisasDocumentSource.VISA, visaType = VisaType.OTHER),
                ),
            ),
            VisasSectionUi(
                DocumentKind.OTHER_DOCUMENT,
                listOf(
                    germanyPassport.copy(
                        id = 18,
                        personalDocumentType = PersonalDocumentType.DRIVERS_LICENSE,
                    ),
                ),
            ),
        ),
    )

    val visasClearState = VisasUiState(
        schengen = schengenRow,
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

    private val expiredAttention = VisasDocumentUi(
        source = VisasDocumentSource.VISA,
        id = 7,
        countryCode = "TH",
        countryName = "Thailand",
        kind = DocumentKind.STAY_PERMISSION,
        level = StatusLevel.DANGER,
        expiryLevel = StatusLevel.DANGER,
        daysLeft = -5,
        validUntilEpochMs = now - 5 * MS_PER_DAY,
        maxStayDays = 30,
        visaType = VisaType.TOURIST,
        expiredState = ExpiredDocumentState.NEEDS_ATTENTION,
    )

    val visasPastState = VisasUiState(
        schengen = schengenRow,
        sections = visasClearState.sections,
        past = listOf(vietnamPastStay, thailandPastStay),
    )

    val visasOnlyPastState = VisasUiState(
        past = listOf(vietnamPastStay, thailandPastStay),
    )

    val visasExpiredAttentionState = VisasUiState(
        loud = expiredAttention,
        schengen = schengenRow,
        sections = listOf(
            VisasSectionUi(DocumentKind.PASSPORT, listOf(germanyPassport)),
        ),
        past = listOf(vietnamPastStay),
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
        limitRemindersEnabled = false,
    )

    private val countryNow = Instant.parse("2026-10-15T12:00:00Z")
    private val countryToday = LocalDate(2026, 10, 15)
    private val countryZone = TimeZone.UTC

    private fun countryStay(
        id: Long,
        entry: String,
        exit: String?,
        previousExit: String? = null,
        source: StaySource = StaySource.AUTO,
    ): CountryStay = CountryStay(
        id = id,
        countryCode = "DE",
        entryAt = Instant.parse("${entry}T12:00:00Z"),
        exitAt = exit?.let { Instant.parse("${it}T12:00:00Z") },
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.VERIFIED,
        notes = null,
        source = source,
        previousExitAt = previousExit?.let { Instant.parse("${it}T12:00:00Z") },
    )

    private val countryOpenStay = countryStay(4, "2026-10-01", null)
    private val countryEditedStay = countryStay(
        id = 3,
        entry = "2026-09-14",
        exit = "2026-09-28",
        previousExit = "2026-09-27",
        source = StaySource.EDITED,
    )
    private val countryClosedStay = countryStay(3, "2026-09-14", "2026-09-28")
    private val countrySummerStay = countryStay(2, "2026-02-22", "2026-06-13")
    private val countryWarningStay = countryStay(2, "2026-02-22", "2026-06-21")
    private val countryLimitReachedStay = countryStay(2, "2026-02-22", "2026-07-24")
    private val countryLittleStay = countryStay(1, "2026-10-07", null)

    private val countryVisa = CountryVisaSummaryUi(
        id = 1,
        type = VisaType.RESIDENCE,
        isSchengenScope = false,
        validFromEpochMs = Instant.parse("2026-01-01T00:00:00Z").toEpochMilliseconds(),
        validUntilEpochMs = Instant.parse("2028-09-01T12:00:00Z").toEpochMilliseconds(),
        isActiveNow = true,
        daysRemaining = 690,
    )

    private fun countryDetailState(
        stays: List<CountryStay>,
        withExtras: Boolean = true,
    ): CountryDetailUiState {
        val sorted = stays.sortedByDescending { it.entryAt }
        val stats = computePeriodStats(
            stays = sorted,
            taxYearStartMonth = 1,
            now = countryNow,
            todayZone = countryZone,
        )
        val days = stats.daysByCountry["DE"] ?: 0
        val recordedDays = countRecordedDays(sorted, countryToday, countryNow)
        val chartsAvailable = countryDetailChartsAvailable(recordedDays)
        val chart = if (chartsAvailable) {
            TodayChartUi(
                points = countryCumulativeHistory(
                    stays = sorted,
                    countryCode = "DE",
                    window = stats.window,
                    today = countryToday,
                    now = countryNow,
                ).map { (date, count) -> TodayChartPointUi(date, count) },
                limit = RESIDENCY_THRESHOLD_DAYS,
                windowStart = stats.window.start,
                windowEnd = stats.window.endInclusive,
                today = countryToday,
            )
        } else {
            null
        }
        val projection = if (chartsAvailable) {
            projectResidencyThreshold(
                stays = sorted,
                countryCode = "DE",
                today = countryToday,
                taxYearWindow = stats.window,
                now = countryNow,
                simplified = true,
            )
        } else {
            null
        }
        return CountryDetailUiState(
            citizenships = setOf("DE"),
            countryCode = "DE",
            countryName = "Germany",
            daysThisPeriod = days,
            daysLifetime = days,
            period = stats.period,
            projection = projection,
            limitStatus = countryDetailLimitStatus(days),
            chart = chart,
            recordedDays = recordedDays,
            isSchengen = true,
            schengenDaysInWindow = stats.schengenDays,
            schengenNextFullAllowanceEpochMs = null,
            activeVisa = if (withExtras) countryVisa else null,
            pastVisas = emptyList(),
            stays = sorted.map { stay ->
                CountryDetailStayUi(
                    id = stay.id,
                    entryEpochMs = stay.entryAt.toEpochMilliseconds(),
                    exitEpochMs = stay.exitAt?.toEpochMilliseconds(),
                    durationDays = inclusiveStayDays(stay, countryNow),
                    confidence = stay.confidence,
                    changes = stayDateChanges(stay),
                    isEdited = stay.source == StaySource.EDITED || stayDateChanges(stay).isNotEmpty(),
                )
            },
            evidenceCount = if (withExtras) 14 else 0,
            isLoading = false,
        )
    }

    val countryDetailState = countryDetailState(
        stays = listOf(countryOpenStay, countryClosedStay, countrySummerStay),
    )

    val countryDetailEditedState = countryDetailState(
        stays = listOf(countryOpenStay, countryEditedStay, countrySummerStay),
    )

    val countryDetailWarningState = countryDetailState(
        stays = listOf(countryOpenStay, countryClosedStay, countryWarningStay),
    )

    val countryDetailLimitReachedState = countryDetailState(
        stays = listOf(countryOpenStay, countryClosedStay, countryLimitReachedStay),
    )

    val countryDetailLittleDataState = countryDetailState(
        stays = listOf(countryLittleStay),
        withExtras = false,
    )

    val countryDetailEmptyState = CountryDetailUiState(
        countryCode = "DE",
        countryName = "Germany",
        period = StatsPeriod.CalendarYear(2026),
        isLoading = false,
    )

    val countryDetailLoadingState = CountryDetailUiState(
        countryCode = "DE",
        countryName = "Germany",
        isLoading = true,
    )
}
