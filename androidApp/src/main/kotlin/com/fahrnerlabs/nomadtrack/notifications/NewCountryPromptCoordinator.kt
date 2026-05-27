package com.fahrnerlabs.nomadtrack.notifications

import android.content.Context
import com.fahrnerlabs.nomadtrack.domain.model.covers
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.StayMutation
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Decides whether to fire the new-country prompt notification after stay processing.
 *
 * Triggers when:
 *  - a [StayMutation.OpenStay] was applied this cycle (a fresh country transition), and
 *  - the new country differs from the user's home country, and
 *  - no active visa (any type, incl. NO_VISA_REQUIRED) is on file for that country at now.
 *
 * Dedupe is implicit: [StayMutation.OpenStay] only emits on a country transition, so a
 * notification fires at most once per entry until the user leaves and re-enters.
 */
class NewCountryPromptCoordinator(
    private val context: Context,
    private val userPreferences: UserPreferences,
    private val visaRepository: VisaRepository,
    private val clock: Clock = Clock.System,
) {
    suspend fun handle(mutations: List<StayMutation>) {
        val opened = mutations.filterIsInstance<StayMutation.OpenStay>().lastOrNull() ?: return
        val home = userPreferences.homeCountryCode.value
        if (opened.countryCode == home) return
        if (hasActiveVisa(opened.countryCode, clock.now())) return
        VisaNotifications.postNewCountryPrompt(context, opened.countryCode)
    }

    private suspend fun hasActiveVisa(countryCode: String, now: Instant): Boolean =
        visaRepository.getActiveAt(now).any { it.covers(countryCode) }
}
