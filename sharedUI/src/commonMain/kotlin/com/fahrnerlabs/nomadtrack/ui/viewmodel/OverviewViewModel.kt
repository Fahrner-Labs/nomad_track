package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.data.seed.SampleDataSeeder
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.covers
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.StayDetectionConfig
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateDaysInCountries
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateSchengenDays
import com.fahrnerlabs.nomadtrack.domain.usecase.calendarYearWindow
import com.fahrnerlabs.nomadtrack.domain.usecase.computePendingStay
import com.fahrnerlabs.nomadtrack.ui.model.CurrentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.OverviewUiState
import com.fahrnerlabs.nomadtrack.ui.model.PendingStayUi
import com.fahrnerlabs.nomadtrack.ui.model.RecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.Rule183Ui
import com.fahrnerlabs.nomadtrack.ui.model.SchengenUi
import com.fahrnerlabs.nomadtrack.ui.model.VisaPromptUi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val RECENT_STAYS_LIMIT = 5
private const val RECENT_PINGS_FOR_PENDING = 5L
private const val MS_PER_DAY = 86_400_000L

class OverviewViewModel(
    private val stayRepository: CountryStayRepository,
    private val sampleDataSeeder: SampleDataSeeder,
    private val pingRepository: LocationPingRepository,
    private val userPreferences: UserPreferences,
    private val visaRepository: VisaRepository,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    init {
        viewModelScope.launch { sampleDataSeeder.seedIfEmpty() }
    }

    val state: StateFlow<OverviewUiState> = combine(
        stayRepository.observeCurrent(),
        stayRepository.observeAll(),
        pingRepository.observeRecent(limit = RECENT_PINGS_FOR_PENDING),
        userPreferences.homeCountryCode,
        visaRepository.observeAll(),
    ) { current, all, recentPings, homeCountry, visas ->
        buildUiState(current, all, recentPings, homeCountry, visas)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = emptyState(),
    )

    private fun buildUiState(
        current: CountryStay?,
        all: List<CountryStay>,
        recentPings: List<LocationPing>,
        homeCountryCode: String?,
        visas: List<Visa>,
    ): OverviewUiState {
        val lastPing = recentPings.firstOrNull()
        val nowInstant = clock.now()
        val nowMs = nowInstant.toEpochMilliseconds()
        val timeZone = TimeZone.currentSystemDefault()
        val today = nowInstant.toLocalDateTime(timeZone).date
        val daysByCountry = calculateDaysInCountries(
            stays = all,
            window = calendarYearWindow(today.year),
            timeZone = timeZone,
            now = nowInstant,
        )
        val schengenDays = calculateSchengenDays(
            stays = all,
            referenceDate = today,
            timeZone = timeZone,
            now = nowInstant,
        )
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
        val rule183Country = homeCountryCode ?: currentCode
        val rule183Label = when {
            homeCountryCode != null -> "$homeCountryCode · home · ${today.year}"
            currentCode != null -> "$currentCode · ${today.year} calendar year"
            else -> "Set a home country in Settings"
        }
        return OverviewUiState(
            currentStay = current?.toCurrentUi(nowMs, lastPing),
            rule183 = Rule183Ui(
                countryCode = rule183Country ?: EMPTY_COUNTRY_CODE,
                daysInWindow = rule183Country?.let { daysByCountry[it] } ?: 0,
                windowLabel = rule183Label,
            ),
            schengen = SchengenUi(daysInWindow = schengenDays),
            recentStays = all
                .filter { it.exitAt != null }
                .sortedByDescending { it.entryAt }
                .take(RECENT_STAYS_LIMIT)
                .map(::toRecentUi),
            visaPrompt = visaPrompt,
            pendingStay = pendingStay,
        )
    }

    private fun Visa.matchesActiveFor(countryCode: String, now: kotlin.time.Instant): Boolean =
        covers(countryCode) && validFrom <= now && validUntil >= now

    private fun CountryStay.toCurrentUi(nowEpochMs: Long, lastPing: LocationPing?): CurrentStayUi {
        val entry = entryAt.toEpochMilliseconds()
        val days = ((nowEpochMs - entry) / MS_PER_DAY).toInt().coerceAtLeast(0)
        return CurrentStayUi(
            countryCode = countryCode,
            countryName = CountryCatalog.nameFor(countryCode),
            cityLabel = null,
            sinceEpochMs = entry,
            daysInCountry = days,
            lastPingEpochMs = lastPing?.timestamp?.toEpochMilliseconds(),
        )
    }

    private fun toRecentUi(stay: CountryStay): RecentStayUi {
        val entry = stay.entryAt.toEpochMilliseconds()
        val exit = stay.exitAt?.toEpochMilliseconds()
        val durationDays = exit?.let { ((it - entry) / MS_PER_DAY).toInt() } ?: 0
        return RecentStayUi(
            id = stay.id,
            countryCode = stay.countryCode,
            countryName = CountryCatalog.nameFor(stay.countryCode),
            entryEpochMs = entry,
            exitEpochMs = exit,
            durationDays = durationDays,
        )
    }

    private fun emptyState(): OverviewUiState = OverviewUiState(
        currentStay = null,
        rule183 = Rule183Ui(countryCode = "", daysInWindow = 0, windowLabel = "—"),
        schengen = SchengenUi(daysInWindow = 0, windowLabel = "—"),
        recentStays = emptyList(),
    )

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
        const val EMPTY_COUNTRY_CODE = "—"
    }
}
