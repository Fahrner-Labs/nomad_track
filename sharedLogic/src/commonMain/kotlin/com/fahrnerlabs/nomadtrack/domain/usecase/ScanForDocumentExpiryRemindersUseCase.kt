package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.daysRemaining
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Personal-document analogue of [ScanForExpiryRemindersUseCase]. Same bucket-and-store
 * pattern, but the thresholds are wider: passports are renewed months ahead because many
 * destinations enforce a six-month-validity-on-entry rule, and the queue at a consulate
 * is rarely empty.
 *
 * Documents with no validUntil are silently skipped — there is nothing to warn about.
 */
class ScanForDocumentExpiryRemindersUseCase(
    private val documentRepository: PersonalDocumentRepository,
    private val store: DocumentReminderStore,
    private val clock: Clock = Clock.System,
    // Provider, not value — see ScanForExpiryRemindersUseCase: singletons must not
    // freeze the timezone at first-injection time.
    private val timeZone: () -> TimeZone = TimeZone.Companion::currentSystemDefault,
    private val context: ExpiredDocumentContextLoaders = ExpiredDocumentContextLoaders(),
) {
    suspend operator fun invoke(): List<DocumentExpiryReminder> = scan()

    /**
     * Records the currently reached buckets as already sent without notifying, so a
     * restore does not replay them.
     */
    suspend fun seedMarkers() {
        scan()
    }

    private suspend fun scan(): List<DocumentExpiryReminder> {
        val now = clock.now()
        val zone = timeZone()
        val today = now.toLocalDateTime(zone).date
        val documents = documentRepository.getAll()
        val expiredStates = expiredDocumentStates(
            today = today,
            now = now,
            currentStayCountryCode = context.openStayCountry(),
            plannedTrips = context.plannedTrips(),
            visas = context.visas(),
            personalDocuments = documents,
            tz = zone,
        )
        val reminders = mutableListOf<DocumentExpiryReminder>()
        for (doc in documents) {
            val daysLeft = doc.daysRemaining(now, zone) ?: continue
            if (daysLeft < -GRACE_PERIOD_DAYS) continue
            val ref = ExpiredDocumentRef(VisasDocumentSource.PERSONAL_DOCUMENT, doc.id)
            if (expiredStates[ref]?.isQuiet == true) continue
            val bucket = BUCKETS.firstOrNull { daysLeft <= it } ?: continue
            val lastFired = store.lastFiredBucket(doc.id)
            if (lastFired != null && lastFired <= bucket) continue
            reminders += DocumentExpiryReminder(
                documentId = doc.id,
                type = doc.type,
                countryCode = doc.countryCode,
                daysUntilExpiry = daysLeft.coerceAtLeast(0),
            )
            store.setLastFiredBucket(doc.id, bucket)
        }
        return reminders
    }

    companion object {
        val BUCKETS = listOf(0, 30, 90, 180)
        private const val GRACE_PERIOD_DAYS = 1
    }
}

data class DocumentExpiryReminder(
    val documentId: Long,
    val type: PersonalDocumentType,
    val countryCode: String,
    val daysUntilExpiry: Int,
)

/** Persists the last fired bucket per personal document. Mirrors [VisaReminderStore]. */
interface DocumentReminderStore {
    suspend fun lastFiredBucket(documentId: Long): Int?
    suspend fun setLastFiredBucket(documentId: Long, bucket: Int)
    suspend fun clearForDocument(documentId: Long)
    suspend fun clearAll()
}
