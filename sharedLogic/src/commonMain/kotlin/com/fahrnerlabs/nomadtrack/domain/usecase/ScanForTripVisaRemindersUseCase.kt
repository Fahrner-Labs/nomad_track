package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Pure scanner that decides which trip-visa reminders should fire now (plan 9,
 * phase 3). For every upcoming planned trip it reuses [tripVisaStatus]; trips
 * that [TripVisaStatus.NEEDS_VISA] and trips whose visa on file expires before
 * the trip starts ([TripVisaStatus.EXPIRES_BEFORE_TRIP]) both remind. A trip
 * whose only covering visa expires mid-trip counts as needing one, so that case
 * is caught too.
 *
 * Lead buckets are days-before-departure (visas take weeks): 60d, 30d, 14d.
 * Fires the tightest applicable bucket, at most once per bucket per trip
 * ([TripVisaReminderStore] dedupes). Trips already under way are skipped.
 */
class ScanForTripVisaRemindersUseCase(
    private val plannedTripRepository: PlannedTripRepository,
    private val visaRepository: VisaRepository,
    private val observeCitizenships: ObserveCitizenships,
    private val store: TripVisaReminderStore,
    private val clock: Clock = Clock.System,
    private val timeZone: () -> TimeZone = TimeZone.Companion::currentSystemDefault,
) {
    suspend operator fun invoke(): List<TripVisaReminder> = scan()

    /**
     * Records the currently reached buckets as already sent without notifying, so a
     * restore does not replay them.
     */
    suspend fun seedMarkers() {
        scan()
    }

    private suspend fun scan(): List<TripVisaReminder> {
        val now = clock.now()
        val today = now.toLocalDateTime(timeZone()).date
        val visas = visaRepository.getAll()
        val citizenships = observeCitizenships.current()
        val reminders = mutableListOf<TripVisaReminder>()
        for (trip in plannedTripRepository.getAll()) {
            val daysUntilStart = today.daysUntil(trip.startDate)
            if (daysUntilStart < 0) continue // already under way or past
            val visaStatus = tripVisaStatus(trip, visas, citizenships)
            if (visaStatus != TripVisaStatus.NEEDS_VISA && visaStatus != TripVisaStatus.EXPIRES_BEFORE_TRIP) {
                continue
            }
            val bucket = BUCKETS.firstOrNull { daysUntilStart <= it } ?: continue
            val lastFired = store.lastFiredBucket(trip.id)
            if (lastFired != null && lastFired <= bucket) continue
            reminders += TripVisaReminder(
                tripId = trip.id,
                countryCode = trip.countryCode,
                daysUntilStart = daysUntilStart,
            )
            store.setLastFiredBucket(trip.id, bucket)
        }
        return reminders
    }

    companion object {
        val BUCKETS = listOf(14, 30, 60)
    }
}

data class TripVisaReminder(
    val tripId: Long,
    val countryCode: String,
    val daysUntilStart: Int,
)

/**
 * Persists "last fired bucket" per planned trip so the same lead threshold
 * isn't re-notified. Cleared per-trip when the user edits the trip (dates or
 * country may have moved) or deletes it.
 */
interface TripVisaReminderStore {
    suspend fun lastFiredBucket(tripId: Long): Int?
    suspend fun setLastFiredBucket(tripId: Long, bucket: Int)
    suspend fun clearForTrip(tripId: Long)
    suspend fun clearAll()
}
