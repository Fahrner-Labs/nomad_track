package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.data.seed.SampleDataSeeder
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.covers
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.StayDetectionConfig
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateDaysInCountries
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateSchengenDays
import com.fahrnerlabs.nomadtrack.domain.usecase.computePendingStay
import com.fahrnerlabs.nomadtrack.domain.usecase.detectGaps
import com.fahrnerlabs.nomadtrack.domain.usecase.findWeakDays
import com.fahrnerlabs.nomadtrack.domain.usecase.inclusiveStayDays
import com.fahrnerlabs.nomadtrack.domain.usecase.ResidencyProjection
import com.fahrnerlabs.nomadtrack.domain.usecase.nextSafeSchengenEntry
import com.fahrnerlabs.nomadtrack.domain.usecase.projectResidencyThreshold
import com.fahrnerlabs.nomadtrack.domain.usecase.taxYearLabel
import com.fahrnerlabs.nomadtrack.domain.usecase.taxYearWindow
import com.fahrnerlabs.nomadtrack.ui.model.CurrentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.GapUi
import com.fahrnerlabs.nomadtrack.ui.model.OverviewUiState
import com.fahrnerlabs.nomadtrack.ui.model.PendingStayUi
import com.fahrnerlabs.nomadtrack.ui.model.RecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.Rule183Ui
import com.fahrnerlabs.nomadtrack.ui.model.SchengenUi
import com.fahrnerlabs.nomadtrack.ui.model.VisaPromptUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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

private const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
private const val RECENT_STAYS_LIMIT = 5
private const val GAPS_LIMIT = 3
private const val GAPS_LOOKBACK_DAYS = 30
private const val RECENT_PING_WINDOW_DAYS = 90

class OverviewViewModel(
    private val stayRepository: CountryStayRepository,
    private val sampleDataSeeder: SampleDataSeeder,
    private val pingRepository: LocationPingRepository,
    private val evidenceRepository: EvidenceRepository,
    private val userPreferences: UserPreferences,
    private val visaRepository: VisaRepository,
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
        if (exitAt != null && exitAt < entryAt) {
            onResult(Result.failure(IllegalArgumentException("Exit must be on or after entry")))
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val result = runCatching {
                val newId = if (exitAt == null) {
                    stayRepository.insertOpenStay(
                        countryCode = countryCode,
                        entryAt = entryAt,
                        entryLat = null,
                        entryLng = null,
                        confidence = StayConfidence.LOW,
                        source = StaySource.MANUAL,
                    )
                } else {
                    stayRepository.insertClosedStay(
                        countryCode = countryCode,
                        entryAt = entryAt,
                        exitAt = exitAt,
                        entryLat = null,
                        entryLng = null,
                        exitLat = null,
                        exitLng = null,
                        confidence = StayConfidence.LOW,
                        source = StaySource.MANUAL,
                    )
                }
                if (notes != null) {
                    stayRepository.updateStay(
                        id = newId,
                        countryCode = countryCode,
                        entryAt = entryAt,
                        exitAt = exitAt,
                        confidence = StayConfidence.LOW,
                        notes = notes,
                    )
                }
            }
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
    ) { home, month, simplified, lastBackup ->
        PrefsSnapshot(home, month, simplified, lastBackup)
    }

    val state: StateFlow<OverviewUiState> = combine(
        stayRepository.observeAll(),
        pingRepository.observeSince(recentPingsWindowStart),
        prefsFlow,
        visaRepository.observeAll(),
        evidenceRepository.observeAll(),
    ) { all, recentPings, prefs, visas, evidence ->
        buildUiState(all, recentPings, prefs, visas, evidence)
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
            tz = timeZone,
            now = nowInstant,
        )
        val coveredDays = computeCoveredDays(all, timeZone, nowInstant)
        val taxWindow = taxYearWindow(today, taxYearStartMonth)
        val taxYearLabel = taxYearLabel(taxWindow, taxYearStartMonth)
        val daysByCountry = calculateDaysInCountries(
            stays = all,
            window = taxWindow,
            timeZone = timeZone,
            now = nowInstant,
        )
        val schengenDays = calculateSchengenDays(
            stays = all,
            referenceDate = today,
            timeZone = timeZone,
            now = nowInstant,
        )
        val schengenReentry = nextSafeSchengenEntry(
            stays = all,
            referenceDate = today,
            timeZone = timeZone,
            now = nowInstant,
        )
        val schengenNextFullEpochMs = schengenReentry.fullAllowance
            .takeIf { it > today }
            ?.atStartOfDayIn(timeZone)
            ?.toEpochMilliseconds()
        val currentCode = current?.countryCode
        val visaPrompt = if (currentCode != null && currentCode != homeCountryCode &&
            visas.none { it.matchesActiveFor(currentCode, nowInstant) }
        ) {
            VisaPromptUi(
                countryCode = currentCode,
                countryName = CountryCatalog.nameFor(currentCode),
            )
        } else {
            null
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
        val rule183Label = when {
            currentCode != null && rule183Country == homeCountryCode ->
                "$homeCountryCode · home · $taxYearLabel"
            currentCode != null -> "$currentCode · $taxYearLabel"
            homeCountryCode != null -> "$homeCountryCode · home · $taxYearLabel"
            else -> "Set a home country in Settings"
        }
        val rule183ProjectionLabel = rule183Country?.let { code ->
            val projection = projectResidencyThreshold(
                stays = all,
                countryCode = code,
                today = today,
                taxYearWindow = taxWindow,
                timeZone = timeZone,
                now = nowInstant,
                simplified = simplifiedProjection,
            )
            formatProjectionLabel(projection, taxYearLabel, timeZone)
        }
        return OverviewUiState(
            currentStay = current?.toCurrentUi(nowInstant, lastPing),
            rule183 = Rule183Ui(
                countryCode = rule183Country ?: EMPTY_COUNTRY_CODE,
                daysInWindow = rule183Country?.let { daysByCountry[it] } ?: 0,
                windowLabel = rule183Label,
                projectionLabel = rule183ProjectionLabel,
            ),
            schengen = SchengenUi(
                daysInWindow = schengenDays,
                nextFullAllowanceEpochMs = schengenNextFullEpochMs,
            ),
            recentStays = all
                .filter { it.exitAt != null }
                .sortedByDescending { it.entryAt }
                .take(RECENT_STAYS_LIMIT)
                .map { toRecentUi(it, nowInstant) },
            visaPrompt = visaPrompt,
            pendingStay = pendingStay,
            backupStatus = backupStatusLabel(lastBackupAt, nowInstant),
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

    private fun Visa.matchesActiveFor(countryCode: String, now: kotlin.time.Instant): Boolean =
        covers(countryCode) && validFrom <= now && validUntil >= now

    private fun CountryStay.toCurrentUi(now: kotlin.time.Instant, lastPing: LocationPing?): CurrentStayUi {
        return CurrentStayUi(
            countryCode = countryCode,
            countryName = CountryCatalog.nameFor(countryCode),
            cityLabel = null,
            sinceEpochMs = entryAt.toEpochMilliseconds(),
            daysInCountry = inclusiveStayDays(entryAt, exitAt = null, now = now),
            lastPingEpochMs = lastPing?.timestamp?.toEpochMilliseconds(),
        )
    }

    private fun toRecentUi(stay: CountryStay, now: kotlin.time.Instant): RecentStayUi {
        return RecentStayUi(
            id = stay.id,
            countryCode = stay.countryCode,
            countryName = CountryCatalog.nameFor(stay.countryCode),
            entryEpochMs = stay.entryAt.toEpochMilliseconds(),
            exitEpochMs = stay.exitAt?.toEpochMilliseconds(),
            durationDays = inclusiveStayDays(stay.entryAt, stay.exitAt, now),
            confidence = stay.confidence,
        )
    }

    private fun emptyState(): OverviewUiState = OverviewUiState(
        currentStay = null,
        rule183 = Rule183Ui(countryCode = "", daysInWindow = 0, windowLabel = "—"),
        schengen = SchengenUi(daysInWindow = 0, windowLabel = "—"),
        recentStays = emptyList(),
    )

    private data class PrefsSnapshot(
        val homeCountryCode: String?,
        val taxYearStartMonth: Int,
        val useSimplifiedProjection: Boolean,
        val lastBackupAt: kotlin.time.Instant?,
    )

    private companion object {
        const val EMPTY_COUNTRY_CODE = "—"
    }
}

private const val MS_PER_DAY = 86_400_000L

/**
 * Set of UTC day-start millis (Material 3 DatePicker's coordinate system) for
 * every calendar day in [timeZone] that any stay covers. Open stays cover
 * through [now]. Used by AddStaySheet to disable picking dates that would
 * overlap an existing stay.
 */
/**
 * Renders a [ResidencyProjection] as the caption sublabel a card can append to its
 * existing window label. Hidden (null) for [ResidencyProjection.AlreadyOver] —
 * the progress bar exceeding the threshold already signals that — and for
 * [ResidencyProjection.NoData] where there's nothing useful to say.
 */
internal fun formatProjectionLabel(
    projection: ResidencyProjection,
    periodLabel: String,
    timeZone: TimeZone,
    threshold: Int = Rule183Ui.THRESHOLD_DAYS,
): String? = when (projection) {
    is ResidencyProjection.CrossesIn -> {
        val ms = projection.date.atStartOfDayIn(timeZone).toEpochMilliseconds()
        "Projected $threshold d: ${com.fahrnerlabs.nomadtrack.ui.util.formatDayMonth(ms)}"
    }
    ResidencyProjection.NeverThisYear -> "Won't reach $threshold d in $periodLabel"
    ResidencyProjection.AlreadyOver -> null
    ResidencyProjection.NoData -> null
}

/**
 * Renders a backup-status row label keyed by staleness. Returns null when
 * the user has never backed up — the caller may choose to show a stronger
 * "Back up your data" prompt instead, or hide the row entirely.
 */
internal fun backupStatusLabel(
    lastBackupAt: kotlin.time.Instant?,
    now: kotlin.time.Instant,
): com.fahrnerlabs.nomadtrack.ui.model.BackupStatusUi {
    if (lastBackupAt == null) {
        return com.fahrnerlabs.nomadtrack.ui.model.BackupStatusUi(
            label = "Never backed up · tap to back up now",
            severity = com.fahrnerlabs.nomadtrack.ui.model.BackupSeverity.NEVER,
        )
    }
    val ageDays = ((now - lastBackupAt).inWholeDays).toInt().coerceAtLeast(0)
    val severity = when {
        ageDays >= 30 -> com.fahrnerlabs.nomadtrack.ui.model.BackupSeverity.STALE
        ageDays >= 7 -> com.fahrnerlabs.nomadtrack.ui.model.BackupSeverity.AGING
        else -> com.fahrnerlabs.nomadtrack.ui.model.BackupSeverity.FRESH
    }
    val whenLabel = when {
        ageDays == 0 -> "today"
        ageDays == 1 -> "yesterday"
        ageDays < 30 -> "$ageDays days ago"
        else -> "$ageDays days ago — back up soon"
    }
    return com.fahrnerlabs.nomadtrack.ui.model.BackupStatusUi(
        label = "Last backup $whenLabel",
        severity = severity,
    )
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
            days += day.toEpochDays().toLong() * MS_PER_DAY
            day = day.plus(1, DateTimeUnit.DAY)
        }
    }
    return days
}
