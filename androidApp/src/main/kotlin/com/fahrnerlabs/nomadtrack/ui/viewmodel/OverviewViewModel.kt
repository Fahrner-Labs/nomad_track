package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.data.seed.SampleDataSeeder
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.isActiveFor
import com.fahrnerlabs.nomadtrack.domain.model.visaRequiredFor
import com.fahrnerlabs.nomadtrack.domain.model.isSchengenExempt
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.AddManualStayUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.StayDetectionConfig
import com.fahrnerlabs.nomadtrack.domain.usecase.computePendingStay
import com.fahrnerlabs.nomadtrack.domain.usecase.computePeriodStats
import com.fahrnerlabs.nomadtrack.domain.usecase.detectGaps
import com.fahrnerlabs.nomadtrack.domain.usecase.findWeakDays
import com.fahrnerlabs.nomadtrack.domain.usecase.inclusiveStayDays
import com.fahrnerlabs.nomadtrack.domain.usecase.projectResidencyThreshold
import com.fahrnerlabs.nomadtrack.domain.usecase.withCalculatedConfidence
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.isLoud
import com.fahrnerlabs.nomadtrack.domain.usecase.visaStatusLevel
import com.fahrnerlabs.nomadtrack.ui.model.BackupSeverity
import com.fahrnerlabs.nomadtrack.ui.model.BackupStatusUi
import com.fahrnerlabs.nomadtrack.ui.model.CurrentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.GapUi
import com.fahrnerlabs.nomadtrack.ui.model.OverviewUiState
import com.fahrnerlabs.nomadtrack.ui.model.PendingStayUi
import com.fahrnerlabs.nomadtrack.ui.model.Rule183Ui
import com.fahrnerlabs.nomadtrack.ui.model.Rule183WindowUi
import com.fahrnerlabs.nomadtrack.ui.model.SchengenUi
import com.fahrnerlabs.nomadtrack.ui.model.toRecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.VisaPromptUi
import com.fahrnerlabs.nomadtrack.ui.model.ExpiringVisaUi
import com.fahrnerlabs.nomadtrack.ui.util.toPickerUtcMillis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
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

/** The four repositories that feed the overview's combined state flow. */
data class OverviewSources(
    val stays: CountryStayRepository,
    val pings: LocationPingRepository,
    val evidence: EvidenceRepository,
    val visas: VisaRepository,
)

class OverviewViewModel(
    private val sources: OverviewSources,
    private val addManualStayUseCase: AddManualStayUseCase,
    private val sampleDataSeeder: SampleDataSeeder,
    private val userPreferences: UserPreferences,
    private val observeCitizenships: ObserveCitizenships,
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

    /**
     * Broader of [GAPS_LOOKBACK_DAYS] and [RECENT_PING_WINDOW_DAYS] — both
     * gap detection and weak-day scanning subscribe to the same upstream
     * ping flow, so we open the window wide enough to cover the longest
     * downstream consumer. Gap detection still applies its own narrower
     * range filter inside the use case.
     */
    private val recentPingsWindowStart: kotlin.time.Instant
        get() {
            val today = clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            val days = maxOf(GAPS_LOOKBACK_DAYS, RECENT_PING_WINDOW_DAYS)
            return today
                .minus(days, DateTimeUnit.DAY)
                .atStartOfDayIn(TimeZone.currentSystemDefault())
        }

    private val prefsFlow = combine(
        userPreferences.homeCountryCode,
        userPreferences.taxYearStartMonth,
        userPreferences.useSimplifiedProjection,
        userPreferences.lastBackupAt,
        observeCitizenships(),
    ) { home, month, simplified, lastBackup, citizenships ->
        PrefsSnapshot(home, month, simplified, lastBackup, citizenships, StatusThresholds.Default)
    }.combine(userPreferences.warningLeads) { snapshot, thresholds ->
        snapshot.copy(warningThresholds = thresholds)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<OverviewUiState> = sources.stays.observeAll()
        .flatMapLatest { all ->
            // Recent-stay confidence needs the pings in each shown stay's window,
            // which can predate the gaps/weak-day lookback. Bound the subscription
            // at the earlier of the two rather than pulling all history; old pings
            // are thinned, keeping it bounded.
            val recentStays = all
                .filter { it.exitAt != null }
                .sortedByDescending { it.entryAt }
                .take(RECENT_STAYS_LIMIT)
            val pingsStart = recentStays.minOfOrNull { it.entryAt }
                ?.let { minOf(it, recentPingsWindowStart) }
                ?: recentPingsWindowStart
            combine(
                sources.pings.observeSince(pingsStart),
                prefsFlow,
                sources.visas.observeAll(),
                sources.evidence.observeAll(),
            ) { recentPings, prefs, visas, evidence ->
                buildUiState(all, recentPings, prefs, visas, evidence)
            }
        }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        // WhileSubscribed, not Lazily: this VM lives as long as the bottom-nav
        // session, so Lazily kept the whole pipeline hot forever — every ping
        // insert re-ran buildUiState even while the app was backgrounded. The
        // no-stale-flash property Lazily bought is preserved anyway: the cached
        // StateFlow value renders instantly while a fresh emission computes.
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = emptyState(),
    )

    private fun buildUiState(
        all: List<CountryStay>,
        recentPings: List<LocationPing>,
        prefs: PrefsSnapshot,
        visas: List<Visa>,
        evidence: List<Evidence>,
    ): OverviewUiState {
        val homeCountryCode = prefs.homeCountryCode
        val taxYearStartMonth = prefs.taxYearStartMonth
        val simplifiedProjection = prefs.useSimplifiedProjection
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
            // Gap prompts are a "fill this in now" UI, not evidence math — the
            // device's current zone is deliberately the right calendar here.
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
        val schengenDays = periodStats.schengenDays
        val schengenReentry = periodStats.schengenReentry
        val schengenNextFullEpochMs = schengenReentry.fullAllowance
            .takeIf { it > today }
            ?.atStartOfDayIn(timeZone)
            ?.toEpochMilliseconds()
        val currentCode = current?.countryCode
        // A visa prompt only makes sense where a visa is a relevant concept:
        // never for a citizenship country, never inside Schengen for someone
        // with freedom of movement.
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
        // Today's card focuses on the country the user is in right now (the
        // residency risk they're actively accruing). Falls back to the home
        // country when between stays so the card isn't blank.
        val rule183Country = currentCode ?: homeCountryCode
        val rule183Window = if (rule183Country != null) {
            Rule183WindowUi.Country(
                countryCode = rule183Country,
                isHome = rule183Country == homeCountryCode,
                period = periodStats.period,
            )
        } else {
            Rule183WindowUi.NoHomeCountry
        }
        val rule183Projection = rule183Country?.let { code ->
            projectResidencyThreshold(
                stays = all,
                countryCode = code,
                today = today,
                taxYearWindow = taxWindow,
                now = nowInstant,
                simplified = simplifiedProjection,
            )
        }
        return OverviewUiState(
            currentStay = current?.toCurrentUi(nowInstant, lastPing),
            rule183 = Rule183Ui(
                countryCode = rule183Country ?: EMPTY_COUNTRY_CODE,
                daysInWindow = rule183Country?.let { daysByCountry[it] } ?: 0,
                window = rule183Window,
                projection = rule183Projection,
            ),
            schengen = SchengenUi(
                daysInWindow = schengenDays,
                nextFullAllowanceEpochMs = schengenNextFullEpochMs,
            ),
            recentStays = all
                .filter { it.exitAt != null }
                .sortedByDescending { it.entryAt }
                .take(RECENT_STAYS_LIMIT)
                // Derivation writes a LOW placeholder; recompute the band from
                // the same day scores the Stays list and exports use.
                .withCalculatedConfidence(recentPings, evidence, nowInstant)
                .map { it.toRecentStayUi(nowInstant) },
            visaPrompt = visaPrompt,
            schengenApplies = !isSchengenExempt(prefs.citizenships),
            expiringVisa = run {
                val expiring = visas
                    .map { visa ->
                        val days = visa.daysRemaining(nowInstant)
                        Triple(
                            visa,
                            days,
                            visaStatusLevel(
                                type = visa.type,
                                maxStayDays = visa.maxStayDays,
                                daysUntilExpiry = days,
                                thresholds = prefs.warningThresholds,
                            ),
                        )
                    }
                    .filter { (_, days, level) -> days >= 0 && level.isLoud }
                    .sortedWith(
                        compareBy<Triple<Visa, Int, StatusLevel>>(
                            { -it.third.ordinal },
                            { it.second },
                        ),
                    )
                expiring.firstOrNull()?.let { (visa, days, level) ->
                    ExpiringVisaUi(
                        visaId = visa.id,
                        countryName = CountryCatalog.nameFor(visa.countryCode),
                        daysRemaining = days,
                        moreCount = expiring.size - 1,
                        level = level,
                    )
                }
            },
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
        rule183 = Rule183Ui(countryCode = "", daysInWindow = 0, window = Rule183WindowUi.Empty),
        schengen = SchengenUi(daysInWindow = 0),
        recentStays = emptyList(),
        isLoading = true,
    )

    private data class PrefsSnapshot(
        val homeCountryCode: String?,
        val taxYearStartMonth: Int,
        val useSimplifiedProjection: Boolean,
        val lastBackupAt: kotlin.time.Instant?,
        val citizenships: Set<String>,
        val warningThresholds: StatusThresholds,
    )

    private companion object {
        const val EMPTY_COUNTRY_CODE = "—"
    }
}


/**
 * Backup-status row data keyed by staleness. [BackupStatusUi.ageDays] is null
 * when the user has never backed up; the screen localises the row label.
 */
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

/**
 * Set of UTC day-start millis (Material 3 DatePicker's coordinate system) for
 * every calendar day in [timeZone] that any stay covers. Open stays cover
 * through [now]. Used by AddStaySheet to disable picking dates that would
 * overlap an existing stay.
 */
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
