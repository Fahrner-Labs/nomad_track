package com.fahrnerlabs.nomadtrack.domain.repository

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.usecase.StayMutation
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/** Notified after a user-initiated stay mutation so features like limit reminders can rescan. */
fun interface StayChangeListener {
    fun onStaysChanged()
}

interface CountryStayRepository {
    /**
     * Apply one detector pass's mutations as a unit. Implementations should run
     * the whole list in a single DB transaction (§1.11) so a crash between a
     * CloseStay and its paired OpenStay can't leave the tracker with no open
     * stay. The default loop is a non-atomic fallback for fakes.
     */
    suspend fun applyMutations(mutations: List<StayMutation>) {
        for (m in mutations) when (m) {
            is StayMutation.CloseStay -> closeStay(m.stayId, m.exitAt, m.exitLat, m.exitLng)
            is StayMutation.OpenStay -> insertOpenStay(
                countryCode = m.countryCode,
                entryAt = m.entryAt,
                entryLat = m.entryLat,
                entryLng = m.entryLng,
                confidence = m.confidence,
            )
            is StayMutation.InsertClosedStay -> insertClosedStay(
                countryCode = m.countryCode,
                entryAt = m.entryAt,
                exitAt = m.exitAt,
                entryLat = m.entryLat,
                entryLng = m.entryLng,
                exitLat = m.exitLat,
                exitLng = m.exitLng,
                confidence = m.confidence,
            )
        }
    }

    fun observeAll(): Flow<List<CountryStay>>
    fun observeCurrent(): Flow<CountryStay?>
    suspend fun getAll(): List<CountryStay>
    suspend fun getCurrent(): CountryStay?
    suspend fun getById(id: Long): CountryStay?
    suspend fun count(): Long
    suspend fun deleteAll()
    suspend fun deleteById(id: Long)
    suspend fun insertOpenStay(
        countryCode: String,
        entryAt: Instant,
        entryLat: Double?,
        entryLng: Double?,
        confidence: StayConfidence,
        source: StaySource = StaySource.AUTO,
        notes: String? = null,
    ): Long
    suspend fun insertClosedStay(
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant,
        entryLat: Double?,
        entryLng: Double?,
        exitLat: Double?,
        exitLng: Double?,
        confidence: StayConfidence,
        source: StaySource = StaySource.AUTO,
        notes: String? = null,
    ): Long
    suspend fun closeStay(id: Long, exitAt: Instant, exitLat: Double?, exitLng: Double?)

    /**
     * Replace the editable fields of a stay. If the row was [StaySource.AUTO] it is
     * promoted to [StaySource.EDITED] so the detector knows to leave it alone going
     * forward. Rows that are already [StaySource.MANUAL] or [StaySource.EDITED] keep
     * their source.
     */
    suspend fun updateStay(
        id: Long,
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        confidence: StayConfidence,
        notes: String?,
    )

    /**
     * Split a stay at [atInstant] into two consecutive rows. The original row is
     * closed at [atInstant]; a new row is inserted from [atInstant] to the original
     * exit (which may be null for open stays). Both halves are promoted
     * [StaySource.AUTO] → [StaySource.EDITED]; other sources stay as-is. Lat/lng at
     * the split boundary are dropped (unknown). Returns the new (second-half) row's
     * ID, or throws if [atInstant] is outside the original (entry, exit) range.
     */
    suspend fun splitStay(id: Long, atInstant: Instant): Long

    /**
     * Merge two same-country stays into one. The earlier (by entry timestamp) stay
     * survives and absorbs the later one. Result spans [first.entry, second.exit];
     * confidence is the max of the two; source is MANUAL if either is MANUAL, else
     * EDITED. Notes are concatenated with a separator. Evidence attached to the
     * second row is reparented to the first. Returns the surviving row's ID.
     *
     * Throws when the two stays belong to different countries.
     */
    suspend fun mergeStays(firstId: Long, secondId: Long): Long
}
