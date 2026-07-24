package com.fahrnerlabs.nomadtrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.covers
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_COUNTRIES
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateDaysInCountries
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateSchengenDays
import com.fahrnerlabs.nomadtrack.domain.usecase.inclusiveStayDays
import com.fahrnerlabs.nomadtrack.domain.usecase.nextSafeSchengenEntry
import com.fahrnerlabs.nomadtrack.domain.usecase.projectResidencyThreshold
import com.fahrnerlabs.nomadtrack.domain.usecase.taxYearLabel
import com.fahrnerlabs.nomadtrack.domain.usecase.taxYearWindow
import com.fahrnerlabs.nomadtrack.ui.model.CountryDetailUiState
import com.fahrnerlabs.nomadtrack.ui.model.CountryVisaSummaryUi
import com.fahrnerlabs.nomadtrack.ui.model.RecentStayUi
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
    private val stayRepository: CountryStayRepository,
    private val visaRepository: VisaRepository,
    private val evidenceRepository: EvidenceRepository,
    userPreferences: UserPreferences,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val prefsFlow = combine(
        userPreferences.taxYearStartMonth,
        userPreferences.useSimplifiedProjection,
    ) { month, simplified -> month to simplified }

    val state: StateFlow<CountryDetailUiState> = combine(
        stayRepository.observeAll(),
        visaRepository.observeAll(),
        prefsFlow,
    ) { allStays, allVisas, prefs ->
        buildState(allStays, allVisas, taxYearStartMonth = prefs.first, simplified = prefs.second)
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
        allVisas: List<Visa>,
        taxYearStartMonth: Int,
        simplified: Boolean,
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

        val taxWindow = taxYearWindow(today, taxYearStartMonth)
        val periodLabel = taxYearLabel(taxWindow, taxYearStartMonth)
        val daysThisPeriod =
            calculateDaysInCountries(allStays, taxWindow, tz, now)[countryCode] ?: 0
        val daysLifetime = countryStays.sumOf {
            inclusiveStayDays(it.entryAt, it.exitAt, now, tz)
        }

        val projection = projectResidencyThreshold(
            stays = allStays,
            countryCode = countryCode,
            today = today,
            taxYearWindow = taxWindow,
            timeZone = tz,
            now = now,
            simplified = simplified,
        )
        val projectionLabel = formatProjectionLabel(projection, periodLabel, tz)

        val isSchengen = countryCode in SCHENGEN_COUNTRIES
        val schengenDays = if (isSchengen) calculateSchengenDays(allStays, today, tz, now) else null
        val schengenNextFullAllowanceEpochMs = if (isSchengen) {
            nextSafeSchengenEntry(allStays, today, tz, now)
                .fullAllowance
                .takeIf { it > today }
                ?.atStartOfDayIn(tz)
                ?.toEpochMilliseconds()
        } else null

        val (active, past) = countryVisas.partition { it.matchesActiveFor(countryCode, now) }
        val activeUi = active.firstOrNull()?.toUi(now, tz, isActive = true)
        val pastUi = (past + active.drop(1)).map { it.toUi(now, tz, isActive = false) }

        // Plan 7 commit 7: evidence is anchored by country_code (or by a
        // crossing for crossing-attached files). Counting per-country is now
        // a country-code match against the evidence row, falling back to
        // crossings whose to_country matches.
        val evidenceCount = evidenceRepository.getAll().count {
            it.countryCode == countryCode
        }

        return CountryDetailUiState(
            countryCode = countryCode,
            countryName = CountryCatalog.nameFor(countryCode),
            daysThisPeriod = daysThisPeriod,
            daysLifetime = daysLifetime,
            periodLabel = periodLabel,
            projectionLabel = projectionLabel,
            isSchengen = isSchengen,
            schengenDaysInWindow = schengenDays,
            schengenNextFullAllowanceEpochMs = schengenNextFullAllowanceEpochMs,
            activeVisa = activeUi,
            pastVisas = pastUi,
            stays = countryStays.map { it.toRecentUi(now, tz) },
            evidenceCount = evidenceCount,
        )
    }

    private fun Visa.matchesActiveFor(targetCountryCode: String, now: Instant): Boolean =
        covers(targetCountryCode) && validFrom <= now && validUntil >= now

    private fun Visa.toUi(now: Instant, tz: TimeZone, isActive: Boolean): CountryVisaSummaryUi {
        val today = now.toLocalDateTime(tz).date
        val expiryDate = validUntil.toLocalDateTime(tz).date
        return CountryVisaSummaryUi(
            id = id,
            typeLabel = type.displayLabel(),
            isSchengenScope = scope == VisaScope.SCHENGEN,
            validFromEpochMs = validFrom.toEpochMilliseconds(),
            validUntilEpochMs = validUntil.toEpochMilliseconds(),
            isActiveNow = isActive,
            daysRemaining = today.daysUntil(expiryDate),
        )
    }

    private fun CountryStay.toRecentUi(now: Instant, tz: TimeZone): RecentStayUi = RecentStayUi(
        id = id,
        countryCode = countryCode,
        countryName = CountryCatalog.nameFor(countryCode),
        entryEpochMs = entryAt.toEpochMilliseconds(),
        exitEpochMs = exitAt?.toEpochMilliseconds(),
        durationDays = inclusiveStayDays(entryAt, exitAt, now, tz),
        confidence = confidence,
    )

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}
