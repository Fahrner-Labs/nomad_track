package com.fahrnerlabs.nomadtrack.domain.repository

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

interface CountryStayRepository {
    fun observeAll(): Flow<List<CountryStay>>
    fun observeCurrent(): Flow<CountryStay?>
    suspend fun getAll(): List<CountryStay>
    suspend fun getCurrent(): CountryStay?
    suspend fun getCurrentAuto(): CountryStay?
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
}
