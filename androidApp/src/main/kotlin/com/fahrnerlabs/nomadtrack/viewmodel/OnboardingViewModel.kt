package com.fahrnerlabs.nomadtrack.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.backup.UserDataPresence
import com.fahrnerlabs.nomadtrack.backup.hasDataOrAssumePresent
import com.fahrnerlabs.nomadtrack.data.geocoding.ReverseGeocoder
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.time.Clock

/**
 * Drives the "where are you starting from?" step at the end of the
 * permission-onboarding flow. Plan 7 needs the user to confirm a starting
 * country so the derivation engine has a BASELINE crossing to anchor every
 * stay to; without it, a fresh install has no stays until the detector
 * sees a country change in the ping stream (which doesn't happen on day 1
 * because there's only one country in the pings).
 *
 * The flow:
 *  - User grants location permissions
 *  - We fetch one-shot current location → reverse-geocode → country code
 *  - User confirms (or proceeds without — they can manually add a stay later)
 *  - We insert a BASELINE crossing (from_country = null, to_country = X)
 */
class OnboardingViewModel(
    private val context: Context,
    private val reverseGeocoder: ReverseGeocoder,
    private val crossingsRepository: BorderCrossingRepository,
    private val userDataPresence: UserDataPresence,
    private val clock: Clock = Clock.System,
) : ViewModel() {

    private val log = Logger.withTag(TAG)

    private val _state = MutableStateFlow<BaselineResolveState>(BaselineResolveState.Idle)
    val state: StateFlow<BaselineResolveState> = _state.asStateFlow()

    private val _hasExistingData = MutableStateFlow(false)
    val hasExistingData: StateFlow<Boolean> = _hasExistingData.asStateFlow()

    init {
        viewModelScope.launch {
            _hasExistingData.value = userDataPresence.hasDataOrAssumePresent()
        }
    }

    /**
     * Skips the baseline step. The user proceeds without seeding a crossing
     * — the first manual stay they create or the first detector-emitted
     * crossing fills the gap.
     */
    fun skip() {
        _state.value = BaselineResolveState.Skipped
    }

    /** Sets the starting country from the manual country picker. */
    fun selectCountry(countryCode: String) {
        _state.value = BaselineResolveState.Resolved(
            countryCode = countryCode,
            countryName = CountryCatalog.nameFor(countryCode),
        )
    }

    /**
     * One-shot location resolve. Caller is expected to have already
     * granted the foreground location permission — onboarding's gating
     * ensures this.
     */
    fun resolveCurrentCountry() {
        if (_state.value is BaselineResolveState.Resolving) return
        _state.value = BaselineResolveState.Resolving
        viewModelScope.launch {
            val location = runCatching { fetchOneShotLocation() }
                .onFailure { error -> log.w(error) { "one-shot location fetch failed" } }
                .getOrNull()
            if (location == null) {
                _state.value = BaselineResolveState.Failed(R.string.onboarding_baseline_error_location)
                return@launch
            }
            val countryCode = runCatching {
                reverseGeocoder.resolveCountryCode(location.latitude, location.longitude)
            }.onFailure { error -> log.w(error) { "geocode failed" } }
                .getOrNull()
            if (countryCode == null) {
                _state.value = BaselineResolveState.Failed(R.string.onboarding_baseline_error_country)
                return@launch
            }
            _state.update {
                BaselineResolveState.Resolved(
                    countryCode = countryCode,
                    countryName = CountryCatalog.nameFor(countryCode),
                )
            }
        }
    }

    /**
     * Persists the BASELINE crossing for the resolved country. Idempotent —
     * if the state isn't [BaselineResolveState.Resolved], this is a no-op.
     */
    fun confirmBaseline() {
        val resolved = _state.value as? BaselineResolveState.Resolved ?: return
        viewModelScope.launch {
            // The baseline seeds the FIRST crossing on an empty install. If presence
            // is already recorded (e.g. onboarding re-run, or a backup restore that
            // left onboarding incomplete), inserting an "arrived now, from nowhere"
            // crossing reads to the derivation as leave-and-reenter and truncates the
            // current stay. Never seed on top of existing history — just confirm.
            if (crossingsRepository.count() > 0L) {
                _state.value = BaselineResolveState.Confirmed(resolved.countryCode, resolved.countryName)
                return@launch
            }
            runCatching {
                val now = clock.now()
                crossingsRepository.insert(
                    departureAt = now,
                    arrivalAt = now,
                    fromCountryCode = null,
                    toCountryCode = resolved.countryCode,
                    notes = null,
                    source = CrossingSource.BASELINE,
                    createdAt = now,
                )
            }.onSuccess {
                _state.value = BaselineResolveState.Confirmed(resolved.countryCode, resolved.countryName)
            }.onFailure { error ->
                log.e(error) { "baseline crossing insert failed" }
                _state.value = BaselineResolveState.Failed(R.string.onboarding_baseline_error_save)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchOneShotLocation(): Location? {
        val client = LocationServices.getFusedLocationProviderClient(context)
        return suspendCancellableCoroutine { cont ->
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resume(null) }
        }
    }

    private companion object {
        const val TAG = "OnboardingVM"
    }
}

sealed interface BaselineResolveState {
    data object Idle : BaselineResolveState
    data object Resolving : BaselineResolveState
    data class Resolved(val countryCode: String, val countryName: String) : BaselineResolveState
    data class Confirmed(val countryCode: String, val countryName: String) : BaselineResolveState
    data class Failed(@StringRes val messageRes: Int) : BaselineResolveState
    data object Skipped : BaselineResolveState
}
