package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.covers
import com.fahrnerlabs.nomadtrack.domain.model.isActiveFor
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_COUNTRIES
import com.fahrnerlabs.nomadtrack.domain.usecase.computePeriodStats
import com.fahrnerlabs.nomadtrack.domain.usecase.inclusiveStayDays
import com.fahrnerlabs.nomadtrack.domain.usecase.projectResidencyThreshold
import com.fahrnerlabs.nomadtrack.domain.usecase.withCalculatedConfidence
import com.fahrnerlabs.nomadtrack.ui.model.CountryDetailUiState
import com.fahrnerlabs.nomadtrack.ui.model.toRecentStayUi
import com.fahrnerlabs.nomadtrack.ui.model.CountryVisaSummaryUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

class CountryDetailViewModel(
    private val countryCode: String,
    private val dataSources: CountryDetailDataSources,
    private val visaRepository: VisaRepository,
    userPreferences: UserPreferences,
    observeCitizenships: ObserveCitizenships,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val prefsFlow = combine(
        userPreferences.taxYearStartMonth,
        userPreferences.useSimplifiedProjection,
        observeCitizenships(),
    ) { month, simplified, citizenships -> Triple(month, simplified, citizenships) }

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<CountryDetailUiState> = dataSources.stayRepository.observeAll()
        .flatMapLatest { allStays ->
            // The stays list shows Stay Confidence, which needs the pings in each
            // stay's window. Bound the subscription at this country's earliest
            // entry rather than pulling all history; old pings are thinned.
            val earliestEntry = allStays
                .filter { it.countryCode == countryCode }
                .minOfOrNull { it.entryAt }
            val pings = if (earliestEntry == null) {
                flowOf(emptyList<LocationPing>())
            } else {
                dataSources.pingRepository.observeSince(earliestEntry)
            }
            combine(
                pings,
                visaRepository.observeAll(),
                prefsFlow,
                dataSources.evidenceRepository.observeAll(),
            ) { allPings, allVisas, prefs, evidence ->
                buildState(
                    allStays,
                    allPings,
                    allVisas,
                    evidence,
                    taxYearStartMonth = prefs.first,
                    simplified = prefs.second,
                    citizenships = prefs.third,
                )
            }
        }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = CountryDetailUiState(
            countryCode = countryCode,
            countryName = CountryCatalog.nameFor(countryCode),
        ),
    )

    private suspend fun buildState(
        allStays: List<CountryStay>,
        allPings: List<LocationPing>,
        allVisas: List<Visa>,
        allEvidence: List<Evidence>,
        taxYearStartMonth: Int,
        simplified: Boolean,
        citizenships: Set<String> = emptySet(),
    ): CountryDetailUiState {
        val now = clock.now()
        val tz = TimeZone.currentSystemDefault()
        val today = now.toLocalDateTime(tz).date

        val countryStays = allStays
            .filter { it.countryCode == countryCode }
            .sortedByDescending { it.entryAt }
        val countryVisas = allVisas
            .filter { it.covers(countryCode) }
            .sortedByDescending { it.validFrom }

        val periodStats = computePeriodStats(
            stays = allStays,
            taxYearStartMonth = taxYearStartMonth,
            now = now,
            todayZone = tz,
        )
        val taxWindow = periodStats.window
        val daysThisPeriod = periodStats.daysByCountry[countryCode] ?: 0
        val daysLifetime = countryStays.sumOf {
            inclusiveStayDays(it, now)
        }

        val projection = projectResidencyThreshold(
            stays = allStays,
            countryCode = countryCode,
            today = today,
            taxYearWindow = taxWindow,
            now = now,
            simplified = simplified,
        )

        val isSchengen = countryCode in SCHENGEN_COUNTRIES
        val schengenDays = if (isSchengen) periodStats.schengenDays else null
        val schengenNextFullAllowanceEpochMs = if (isSchengen) {
            periodStats.schengenReentry
                .fullAllowance
                .takeIf { it > today }
                ?.atStartOfDayIn(tz)
                ?.toEpochMilliseconds()
        } else null

        val (active, past) = countryVisas.partition { it.isActiveFor(countryCode, now) }
        val activeUi = active.firstOrNull()?.toUi(now, tz, isActive = true)
        val pastUi = (past + active.drop(1)).map { it.toUi(now, tz, isActive = false) }

        // Plan 7 commit 7: evidence is anchored by country_code (or by a
        // crossing for crossing-attached files). Counting per-country is now
        // a country-code match against the evidence row, falling back to
        // crossings whose to_country matches.
        val evidenceCount = allEvidence.count {
            it.countryCode == countryCode
        }
        // Derivation writes a LOW placeholder; recompute the band from the same
        // day scores the Stays list and exports use.
        val enrichedCountryStays = countryStays.withCalculatedConfidence(
            pings = allPings,
            evidence = allEvidence,
            now = now,
        )

        return CountryDetailUiState(
            citizenships = citizenships,
            countryCode = countryCode,
            countryName = CountryCatalog.nameFor(countryCode),
            daysThisPeriod = daysThisPeriod,
            daysLifetime = daysLifetime,
            period = periodStats.period,
            projection = projection,
            isSchengen = isSchengen,
            schengenDaysInWindow = schengenDays,
            schengenNextFullAllowanceEpochMs = schengenNextFullAllowanceEpochMs,
            activeVisa = activeUi,
            pastVisas = pastUi,
            stays = enrichedCountryStays.map { it.toRecentStayUi(now) },
            evidenceCount = evidenceCount,
        )
    }


    private fun Visa.toUi(now: Instant, tz: TimeZone, isActive: Boolean): CountryVisaSummaryUi {
        val today = now.toLocalDateTime(tz).date
        val expiryDate = validUntil.toLocalDateTime(tz).date
        return CountryVisaSummaryUi(
            id = id,
            type = type,
            isSchengenScope = scope == VisaScope.SCHENGEN,
            validFromEpochMs = validFrom.toEpochMilliseconds(),
            validUntilEpochMs = validUntil.toEpochMilliseconds(),
            isActiveNow = isActive,
            daysRemaining = today.daysUntil(expiryDate),
        )
    }

}
