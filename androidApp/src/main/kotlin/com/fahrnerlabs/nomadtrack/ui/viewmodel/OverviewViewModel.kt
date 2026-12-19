package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.data.seed.SampleDataSeeder
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.model.isActiveFor
import com.fahrnerlabs.nomadtrack.domain.model.isExpired
import com.fahrnerlabs.nomadtrack.domain.model.isSchengenExempt
import com.fahrnerlabs.nomadtrack.domain.model.visaRequiredFor
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.AddManualStayUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.ExpiredDocumentRef
import com.fahrnerlabs.nomadtrack.domain.usecase.RESIDENCY_THRESHOLD_DAYS
import com.fahrnerlabs.nomadtrack.domain.usecase.VisasDocumentSource
import com.fahrnerlabs.nomadtrack.domain.usecase.expiredDocumentStates
import com.fahrnerlabs.nomadtrack.domain.usecase.SchengenForecast
import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_FORECAST_HORIZON_DAYS
import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_FORECAST_MIN_RECORDED_DAYS
import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_THRESHOLD_DAYS
import com.fahrnerlabs.nomadtrack.domain.usecase.StayDetectionConfig
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayCandidate
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayDocumentKind
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayLimitInputs
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayLimitKind
import com.fahrnerlabs.nomadtrack.domain.usecase.buildTodayCandidates
import com.fahrnerlabs.nomadtrack.domain.usecase.computePendingStay
import com.fahrnerlabs.nomadtrack.domain.usecase.computePeriodStats
import com.fahrnerlabs.nomadtrack.domain.usecase.countRecordedDays
import com.fahrnerlabs.nomadtrack.domain.usecase.countryCumulativeHistory
import com.fahrnerlabs.nomadtrack.domain.usecase.forecastSchengenLimit
import com.fahrnerlabs.nomadtrack.domain.usecase.detectGaps
import com.fahrnerlabs.nomadtrack.domain.usecase.findWeakDays
import com.fahrnerlabs.nomadtrack.domain.usecase.inclusiveStayDays
import com.fahrnerlabs.nomadtrack.domain.usecase.schengenDailyHistory
import com.fahrnerlabs.nomadtrack.domain.usecase.selectTodayHero
import com.fahrnerlabs.nomadtrack.domain.usecase.withCalculatedConfidence
import com.fahrnerlabs.nomadtrack.tracking.TrackingPreferences
import com.fahrnerlabs.nomadtrack.ui.model.BackupSeverity
import com.fahrnerlabs.nomadtrack.ui.model.BackupStatusUi
import com.fahrnerlabs.nomadtrack.ui.model.CountryDaysUi
import com.fahrnerlabs.nomadtrack.ui.model.CurrentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.DocumentCardUi
import com.fahrnerlabs.nomadtrack.ui.model.GapUi
import com.fahrnerlabs.nomadtrack.ui.model.OverviewUiState
import com.fahrnerlabs.nomadtrack.ui.model.PendingStayUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayChartPointUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayChartUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayForecastUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayItemUi
import com.fahrnerlabs.nomadtrack.ui.model.TodayLimitsUi
import com.fahrnerlabs.nomadtrack.ui.model.VisaPromptUi
import com.fahrnerlabs.nomadtrack.ui.model.toRecentStayUi
import com.fahrnerlabs.nomadtrack.ui.util.toPickerUtcMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val RECENT_STAYS_LIMIT = 5

private const val GAPS_LIMIT = 3
private const val GAPS_LOOKBACK_DAYS = 30
private const val RECENT_PING_WINDOW_DAYS = 90

/** The repositories that feed the overview's combined state flow. */
data class OverviewSources(
    val stays: CountryStayRepository,
    val pings: LocationPingRepository,
    val evidence: EvidenceRepository,
    val visas: VisaRepository,
    val documents: PersonalDocumentRepository,
    val trips: PlannedTripRepository,
)

class OverviewViewModel(
    private val sources: OverviewSources,
    private val addManualStayUseCase: AddManualStayUseCase,
    private val sampleDataSeeder: SampleDataSeeder,
    private val userPreferences: UserPreferences,
    private val observeCitizenships: ObserveCitizenships,
    private val trackingPreferences: TrackingPreferences,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    init {
        viewModelScope.launch { sampleDataSeeder.seedIfEmpty() }
    }

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun addManualStay(
        countryCode: String,
        entryAt: kotlin.time.Instant,
        exitAt: kotlin.time.Instant?,
        notes: String?,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = addManualStayUseCase(countryCode, entryAt, exitAt, notes)
            _busy.value = false
            onResult(result)
        }
    }

    private val recentPingsWindowStart: kotlin.time.Instant
        get() {
            val today = clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            val days = maxOf(GAPS_LOOKBACK_DAYS, RECENT_PING_WINDOW_DAYS)
            return today
                .minus(days, DateTimeUnit.DAY)
                .atStartOfDayIn(TimeZone.currentSystemDefault())
        }

    private val prefsBaseFlow = combine(
        userPreferences.homeCountryCode,
        userPreferences.taxYearStartMonth,
        userPreferences.useSimplifiedProjection,
        userPreferences.lastBackupAt,
        observeCitizenships(),
    ) { home, month, simplified, lastBackup, citizenships ->
        PrefsSnapshot(
            home,
            month,
            simplified,
            lastBackup,
            citizenships,
            warningThresholds = StatusThresholds.Default,
            isTrackingEnabled = false,
        )
    }.combine(userPreferences.warningLeads) { snapshot, thresholds ->
        snapshot.copy(warningThresholds = thresholds)
    }.combine(userPreferences.show183DayOnToday) { snapshot, show183Day ->
        snapshot.copy(show183DayOnToday = show183Day)
    }.combine(userPreferences.showSchengenOnToday) { snapshot, showSchengen ->
        snapshot.copy(showSchengenOnToday = showSchengen)
    }

    private val prefsFlow = combine(
        prefsBaseFlow,
        trackingPreferences.isEnabled,
    ) { prefs, trackingEnabled ->
        prefs.copy(isTrackingEnabled = trackingEnabled)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<OverviewUiState> = sources.stays.observeAll()
        .flatMapLatest { all ->
            val recentStays = all
                .filter { it.exitAt != null }
                .sortedByDescending { it.entryAt }
                .take(RECENT_STAYS_LIMIT)
            val pingsStart = recentStays.minOfOrNull { it.entryAt }
                ?.let { minOf(it, recentPingsWindowStart) }
                ?: recentPingsWindowStart
            val documentsAndTrips = combine(
                sources.documents.observeAll(),
                sources.trips.observeAll(),
            ) { documents, trips -> documents to trips }
            combine(
                sources.pings.observeSince(pingsStart),
                prefsFlow,
                sources.visas.observeAll(),
                sources.evidence.observeAll(),
                documentsAndTrips,
            ) { recentPings, prefs, visas, evidence, documentsAndTrips ->
                val (documents, plannedTrips) = documentsAndTrips
                buildUiState(all, recentPings, prefs, visas, evidence, documents, plannedTrips)
            }
        }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = emptyState(),
    )

    private fun buildUiState(
        all: List<CountryStay>,
        recentPings: List<LocationPing>,
        prefs: PrefsSnapshot,
        visas: List<Visa>,
        evidence: List<Evidence>,
        documents: List<PersonalDocument>,
        plannedTrips: List<PlannedTrip>,
    ): OverviewUiState {
        val homeCountryCode = prefs.homeCountryCode
        val taxYearStartMonth = prefs.taxYearStartMonth
        val lastBackupAt = prefs.lastBackupAt
        val lastPing = recentPings.maxByOrNull { it.timestamp }
        val current = all.firstOrNull { it.exitAt == null }
        val nowInstant = clock.now()
        val timeZone = TimeZone.currentSystemDefault()
        val today = nowInstant.toLocalDateTime(timeZone).date
        val gapRangeStart = today.minus(GAPS_LOOKBACK_DAYS, DateTimeUnit.DAY)
        val gaps = detectGaps(
            stays = all,
            pings = recentPings,
            range = gapRangeStart..today,
            timeZone = timeZone,
            now = nowInstant,
        )
        val weakWindowStart = today.minus(RECENT_PING_WINDOW_DAYS, DateTimeUnit.DAY)
        val weakDays = findWeakDays(
            stays = all,
            pings = recentPings,
            evidence = evidence,
            windowStart = weakWindowStart,
            windowEnd = today,
            now = nowInstant,
        )
        val coveredDays = computeCoveredDays(all, timeZone, nowInstant)
        val periodStats = computePeriodStats(
            stays = all,
            taxYearStartMonth = taxYearStartMonth,
            now = nowInstant,
            todayZone = timeZone,
        )
        val taxWindow = periodStats.window
        val daysByCountry = periodStats.daysByCountry
        val schengenApplies = !isSchengenExempt(prefs.citizenships)
        val currentCode = current?.countryCode
        val visaPrompt = currentCode?.takeIf { code ->
            code != homeCountryCode &&
                visaRequiredFor(code, prefs.citizenships) &&
                visas.none { it.isActiveFor(code, nowInstant) }
        }?.let { code ->
            VisaPromptUi(
                countryCode = code,
                countryName = CountryCatalog.nameFor(code),
            )
        }
        val pendingStay = computePendingStay(recentPings, current)?.let { pending ->
            PendingStayUi(
                countryCode = pending.countryCode,
                countryName = CountryCatalog.nameFor(pending.countryCode),
                pingCount = pending.pingCount,
                minPings = StayDetectionConfig.DEFAULT_MIN_PINGS,
                elapsedMs = (pending.lastPingAt - pending.firstPingAt).inWholeMilliseconds,
                minDurationMs = StayDetectionConfig.DEFAULT_MIN_DURATION.inWholeMilliseconds,
            )
        }
        val recordedDays = countRecordedDays(all, today, nowInstant)
        val todayLimits = buildTodayLimitsUi(
            TodayLimitsUiInputs(
                all = all,
                today = today,
                now = nowInstant,
                taxWindow = taxWindow,
                recordedDays = recordedDays,
                daysByCountry = daysByCountry,
                schengenDays = periodStats.schengenDays,
                schengenApplies = schengenApplies,
                visas = visas,
                documents = documents,
                plannedTrips = plannedTrips,
                thresholds = prefs.warningThresholds,
                tz = timeZone,
                show183DayOnToday = prefs.show183DayOnToday,
                showSchengenOnToday = prefs.showSchengenOnToday,
            ),
        )
        return OverviewUiState(
            currentStay = current?.toCurrentUi(nowInstant, lastPing),
            recentStays = all
                .filter { it.exitAt != null }
                .sortedByDescending { it.entryAt }
                .take(RECENT_STAYS_LIMIT)
                .withCalculatedConfidence(recentPings, evidence, nowInstant)
                .map { it.toRecentStayUi(nowInstant) },
            visaPrompt = visaPrompt,
            pendingStay = pendingStay,
            backupStatus = backupStatus(lastBackupAt, nowInstant),
            coveredDayMillisUtc = coveredDays,
            weakDaysCount = weakDays.size,
            weakDaysLookbackDays = RECENT_PING_WINDOW_DAYS,
            gaps = gaps
                .sortedByDescending { it.endDate }
                .take(GAPS_LIMIT)
                .map { gap ->
                    GapUi(
                        startEpochMs = gap.startDate.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                        endEpochMs = gap.endDate.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                        dayCount = gap.dayCount,
                    )
                },
            isTrackingEnabled = prefs.isTrackingEnabled,
            recordedDays = recordedDays,
            todayLimits = todayLimits,
            daysByCountry = daysByCountry.entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .take(4)
                .map { (code, days) -> CountryDaysUi(code, CountryCatalog.nameFor(code), days) },
            period = periodStats.period,
            documents = buildTodayDocumentCards(
                documents = documents,
                visas = visas,
                currentStay = current,
                plannedTrips = plannedTrips,
                today = today,
                now = nowInstant,
                tz = timeZone,
            ),
        )
    }

    private fun CountryStay.toCurrentUi(now: kotlin.time.Instant, lastPing: LocationPing?): CurrentStayUi {
        return CurrentStayUi(
            countryCode = countryCode,
            countryName = CountryCatalog.nameFor(countryCode),
            cityLabel = null,
            sinceEpochMs = entryAt.toEpochMilliseconds(),
            daysInCountry = inclusiveStayDays(this, now),
            lastPingEpochMs = lastPing?.timestamp?.toEpochMilliseconds(),
        )
    }

    private fun emptyState(): OverviewUiState = OverviewUiState(
        currentStay = null,
        isLoading = true,
    )

    private data class PrefsSnapshot(
        val homeCountryCode: String?,
        val taxYearStartMonth: Int,
        val useSimplifiedProjection: Boolean,
        val lastBackupAt: kotlin.time.Instant?,
        val citizenships: Set<String>,
        val warningThresholds: StatusThresholds,
        val isTrackingEnabled: Boolean,
        val show183DayOnToday: Boolean = true,
        val showSchengenOnToday: Boolean = true,
    )
}

internal fun buildTodayDocumentCards(
    documents: List<PersonalDocument>,
    visas: List<Visa>,
    currentStay: CountryStay?,
    plannedTrips: List<PlannedTrip>,
    today: LocalDate,
    now: kotlin.time.Instant,
    tz: TimeZone,
): List<DocumentCardUi> {
    val expiredStates = expiredDocumentStates(
        today = today,
        now = now,
        currentStayCountryCode = currentStay?.countryCode,
        plannedTrips = plannedTrips,
        visas = visas,
        personalDocuments = documents,
        tz = tz,
    )
    return documents
        .filter { document ->
            val ref = ExpiredDocumentRef(VisasDocumentSource.PERSONAL_DOCUMENT, document.id)
            expiredStates[ref]?.isQuiet != true
        }
        .map { document ->
            DocumentCardUi(
                id = document.id,
                type = document.type,
                countryCode = document.countryCode,
                countryName = CountryCatalog.nameFor(document.countryCode),
                validUntilEpochMs = document.validUntil?.toEpochMilliseconds(),
                daysRemaining = document.daysRemaining(now, tz),
                isExpired = document.isExpired(now, tz),
            )
        }
}

internal data class TodayLimitsUiInputs(
    val all: List<CountryStay>,
    val today: LocalDate,
    val now: kotlin.time.Instant,
    val taxWindow: ClosedRange<LocalDate>,
    val recordedDays: Int,
    val daysByCountry: Map<String, Int>,
    val schengenDays: Int,
    val schengenApplies: Boolean,
    val visas: List<Visa>,
    val documents: List<PersonalDocument>,
    val plannedTrips: List<PlannedTrip> = emptyList(),
    val thresholds: StatusThresholds,
    val tz: TimeZone = TimeZone.currentSystemDefault(),
    val show183DayOnToday: Boolean = true,
    val showSchengenOnToday: Boolean = true,
)

internal fun buildTodayLimitsUi(inputs: TodayLimitsUiInputs): TodayLimitsUi? {
    val current = inputs.all.firstOrNull { it.exitAt == null }
    val candidates = buildTodayCandidates(
        TodayLimitInputs(
            today = inputs.today,
            now = inputs.now,
            currentStay = current,
            daysInCurrentCountry = current?.countryCode?.let { inputs.daysByCountry[it] } ?: 0,
            schengenDays = inputs.schengenDays,
            recordedDays = inputs.recordedDays,
            schengenApplies = inputs.schengenApplies,
            visas = inputs.visas,
            personalDocuments = inputs.documents,
            plannedTrips = inputs.plannedTrips,
            thresholds = inputs.thresholds,
            tz = inputs.tz,
            show183DayOnToday = inputs.show183DayOnToday,
            showSchengenOnToday = inputs.showSchengenOnToday,
        ),
    )
    val selection = selectTodayHero(candidates) ?: return null
    val mapContext = TodayUiMapContext(
        all = inputs.all,
        today = inputs.today,
        now = inputs.now,
        taxWindow = inputs.taxWindow,
        recordedDays = inputs.recordedDays,
        current = current,
        schengenApplies = inputs.schengenApplies,
        visas = inputs.visas,
        documents = inputs.documents,
    )
    return TodayLimitsUi(
        hero = selection.hero.toUiItem(mapContext),
        others = selection.others.map { candidate -> candidate.toUiItem(mapContext) },
        allClear = selection.allClear,
    )
}

private fun TodayCandidate.toUiItem(context: TodayUiMapContext): TodayItemUi = when (this) {
    is TodayCandidate.Limit -> {
        val historyReady = context.recordedDays >= SCHENGEN_FORECAST_MIN_RECORDED_DAYS
        val limitCountry = countryCode
        val forecast = if (limitKind == TodayLimitKind.SCHENGEN) {
            forecastSchengenLimit(
                stays = context.all,
                today = context.today,
                schengenApplies = context.schengenApplies,
                now = context.now,
            )
        } else {
            null
        }
        val forecastUi = forecast?.let { result ->
            when (result) {
                is SchengenForecast.Estimate -> TodayForecastUi.Estimate(
                    limitDate = result.limitDate,
                    straightLineDate = result.straightLineDate,
                    today = context.today,
                )
                is SchengenForecast.Unavailable -> TodayForecastUi.Unavailable(
                    reason = result.reason,
                    recordedDays = result.recordedDays,
                )
            }
        }
        val chart = when {
            !historyReady -> null
            limitKind == TodayLimitKind.SCHENGEN -> TodayChartUi(
                points = schengenDailyHistory(context.all, context.today, context.now)
                    .map { (date, count) -> TodayChartPointUi(date, count) },
                limit = SCHENGEN_THRESHOLD_DAYS,
                windowStart = context.today.minus(89, DateTimeUnit.DAY),
                windowEnd = context.today.plus(SCHENGEN_FORECAST_HORIZON_DAYS, DateTimeUnit.DAY),
                today = context.today,
                forecastPoints = (forecast as? SchengenForecast.Estimate)
                    ?.projection
                    ?.map { point -> TodayChartPointUi(point.date, point.count) }
                    .orEmpty(),
            )
            limitKind == TodayLimitKind.RULE_183 && limitCountry != null -> TodayChartUi(
                points = countryCumulativeHistory(
                    context.all,
                    limitCountry,
                    context.taxWindow,
                    context.today,
                    context.now,
                ).map { (date, count) -> TodayChartPointUi(date, count) },
                limit = RESIDENCY_THRESHOLD_DAYS,
                windowStart = context.taxWindow.start,
                windowEnd = context.taxWindow.endInclusive,
                today = context.today,
            )
            else -> null
        }
        TodayItemUi.Limit(
            kind = limitKind,
            level = level,
            limitDays = limitDays,
            daysUsed = daysUsed,
            daysLeft = daysLeft,
            countryCode = countryCode,
            countryName = countryCode?.let { CountryCatalog.nameFor(it) },
            visaId = visaId,
            entryEpochMs = if (limitKind == TodayLimitKind.STAY_PERMISSION) {
                context.current?.entryAt?.toEpochMilliseconds()
            } else {
                null
            },
            chart = chart,
            forecast = forecastUi,
        )
    }

    is TodayCandidate.Document -> {
        val documentCountry = countryCode
        TodayItemUi.Document(
            kind = documentKind,
            id = id,
            level = level,
            daysLeft = daysLeft,
            countryCode = documentCountry,
            countryName = CountryCatalog.nameFor(documentCountry),
            documentType = if (documentKind == TodayDocumentKind.PERSONAL_DOCUMENT) {
                documentType ?: context.documents.firstOrNull { it.id == id }?.type
            } else {
                null
            },
            validUntilEpochMs = when (documentKind) {
                TodayDocumentKind.VISA ->
                    context.visas.firstOrNull { it.id == id }?.validUntil?.toEpochMilliseconds()
                TodayDocumentKind.PERSONAL_DOCUMENT ->
                    context.documents.firstOrNull { it.id == id }?.validUntil?.toEpochMilliseconds()
            },
        )
    }
}

private data class TodayUiMapContext(
    val all: List<CountryStay>,
    val today: LocalDate,
    val now: kotlin.time.Instant,
    val taxWindow: ClosedRange<LocalDate>,
    val recordedDays: Int,
    val current: CountryStay?,
    val schengenApplies: Boolean,
    val visas: List<Visa>,
    val documents: List<PersonalDocument>,
)

internal fun backupStatus(
    lastBackupAt: kotlin.time.Instant?,
    now: kotlin.time.Instant,
): BackupStatusUi {
    if (lastBackupAt == null) {
        return BackupStatusUi(ageDays = null, severity = BackupSeverity.NEVER)
    }
    val ageDays = ((now - lastBackupAt).inWholeDays).toInt().coerceAtLeast(0)
    val severity = when {
        ageDays >= 30 -> BackupSeverity.STALE
        ageDays >= 7 -> BackupSeverity.AGING
        else -> BackupSeverity.FRESH
    }
    return BackupStatusUi(ageDays = ageDays, severity = severity)
}

internal fun computeCoveredDays(
    stays: List<CountryStay>,
    timeZone: TimeZone,
    now: kotlin.time.Instant,
): Set<Long> {
    if (stays.isEmpty()) return emptySet()
    val days = HashSet<Long>()
    for (stay in stays) {
        val entry = stay.entryAt.toLocalDateTime(timeZone).date
        val exit = (stay.exitAt ?: now).toLocalDateTime(timeZone).date
        var day = entry
        while (day <= exit) {
            days += day.toPickerUtcMillis()
            day = day.plus(1, DateTimeUnit.DAY)
        }
    }
    return days
}
