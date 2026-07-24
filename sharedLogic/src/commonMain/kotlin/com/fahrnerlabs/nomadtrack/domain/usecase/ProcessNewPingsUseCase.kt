package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

/**
 * Runs [detectStays] over recently captured pings and applies the resulting mutations
 * to the country_stays table. Idempotent: re-running with no new pings (or pings that
 * stay inside the open stay's country) yields no mutations.
 *
 * Lookback window starts at the current open stay's entry timestamp (those pings are
 * already represented by the open stay) — if there is no open stay, falls back to
 * [DEFAULT_LOOKBACK] days so first-run still catches recent history.
 *
 * The window is additionally capped at [processingWindow]: this runs in the foreground
 * service on EVERY location fix, and an open stay can be months long — loading its full
 * ping history made each fix O(stay length) and the stay's lifetime O(n²). Pings older
 * than the cap cannot change the detector's decision: qualification needs only
 * [StayDetectionConfig.minPingsForStay] pings over [StayDetectionConfig.minStayDuration]
 * (2 over 4 h by default), and any earlier country change was already applied when its
 * own pings were processed.
 */
class ProcessNewPingsUseCase(
    private val stayRepository: CountryStayRepository,
    private val pingRepository: LocationPingRepository,
    private val config: StayDetectionConfig = StayDetectionConfig(),
    private val clock: Clock = Clock.System,
    private val fallbackLookback: Duration = DEFAULT_LOOKBACK,
    private val processingWindow: Duration = PROCESSING_WINDOW,
) {
    // §1.11: the service, the geofence receiver, and workers can all trigger a
    // pass at once (this is a process-wide singleton). Overlapping passes both
    // read the same open stay, both detect the same transition, and both apply
    // it — duplicate crossings, double-counted entry days. Serialize them.
    private val mutex = Mutex()

    suspend operator fun invoke(): List<StayMutation> = mutex.withLock {
        // The open-stay slot belongs to the detector regardless of source. A
        // user-asserted MANUAL/EDITED open stay (e.g. from the "Still here"
        // toggle, or the result of merging a manual stay into the current auto
        // one) is the user saying "I am here right now" — the detector should
        // respect that, extend it on same-country pings, and close it when the
        // user moves. Filtering by source=auto here used to cause a duplicate
        // open stay because the detector couldn't see the merged manual row.
        val openStay = stayRepository.getCurrent()
        val from = if (openStay != null) {
            maxOf(openStay.entryAt, clock.now() - processingWindow)
        } else {
            clock.now() - fallbackLookback
        }
        val pings = pingRepository.getSince(from)
        val mutations = detectStays(pings, openStay, config)
        // All mutations of one pass land atomically (§1.11): a crash between a
        // CloseStay and its paired OpenStay must not strand the tracker with
        // no open stay.
        stayRepository.applyMutations(mutations)
        mutations
    }

    private companion object {
        val DEFAULT_LOOKBACK: Duration = 30.days
        val PROCESSING_WINDOW: Duration = 7.days
    }
}
