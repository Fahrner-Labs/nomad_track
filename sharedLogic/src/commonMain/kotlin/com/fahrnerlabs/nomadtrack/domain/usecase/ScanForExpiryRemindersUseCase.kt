package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

/**
 * Pure scanner that decides which visa expiry notifications should fire now.
 *
 * Buckets (ascending — tighter first): 0d, 1d, 7d, 30d. For each visa, picks the
 * smallest bucket whose threshold is ≥ days-until-expiry. Dedupes via
 * [VisaReminderStore]: each visa progresses through buckets monotonically and we
 * fire at most once per bucket. If we first encounter a visa already inside a
 * tight bucket (e.g. 5 days left), we fire the 7-bucket and skip the missed 30.
 *
 * The Android worker calls this and dispatches notifications for each returned
 * [ExpiryReminder].
 */
class ScanForExpiryRemindersUseCase(
    private val visaRepository: VisaRepository,
    private val store: VisaReminderStore,
    private val clock: Clock = Clock.System,
    // Provider, not value: this class is a Koin singleton, and a captured zone
    // would freeze day-boundary math in whatever timezone the process started
    // in — wrong for an app whose user changes zones routinely.
    private val timeZone: () -> TimeZone = TimeZone.Companion::currentSystemDefault,
) {
    suspend operator fun invoke(): List<ExpiryReminder> {
        val now = clock.now()
        val zone = timeZone()
        val reminders = mutableListOf<ExpiryReminder>()
        for (visa in visaRepository.getAll()) {
            val daysLeft = visa.daysRemaining(now, zone)
            if (daysLeft < -GRACE_PERIOD_DAYS) continue
            val bucket = BUCKETS.firstOrNull { daysLeft <= it } ?: continue
            val lastFired = store.lastFiredBucket(visa.id)
            if (lastFired != null && lastFired <= bucket) continue
            reminders += ExpiryReminder(
                visaId = visa.id,
                countryCode = visa.countryCode,
                daysUntilExpiry = daysLeft.coerceAtLeast(0),
            )
            store.setLastFiredBucket(visa.id, bucket)
        }
        return reminders
    }

    companion object {
        val BUCKETS = listOf(0, 1, 7, 30)
        private const val GRACE_PERIOD_DAYS = 1
    }
}

data class ExpiryReminder(
    val visaId: Long,
    val countryCode: String,
    val daysUntilExpiry: Int,
)

/**
 * Persists "last fired bucket" per visa so we don't re-notify the same threshold.
 * The store is cleared per-visa when the user saves an edit (since validUntil may
 * have moved) or deletes the visa.
 */
interface VisaReminderStore {
    suspend fun lastFiredBucket(visaId: Long): Int?
    suspend fun setLastFiredBucket(visaId: Long, bucket: Int)
    suspend fun clearForVisa(visaId: Long)
    suspend fun clearAll()
}
