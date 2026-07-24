package com.fahrnerlabs.nomadtrack.domain.repository

import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

interface VisaRepository {
    fun observeAll(): Flow<List<Visa>>
    suspend fun getAll(): List<Visa>
    suspend fun getById(id: Long): Visa?
    suspend fun getByCountry(countryCode: String): List<Visa>
    suspend fun getActiveAt(instant: Instant): List<Visa>

    @Suppress("LongParameterList")
    suspend fun insert(
        countryCode: String,
        type: VisaType,
        scope: VisaScope,
        documentNumber: String?,
        issuedAt: Instant?,
        validFrom: Instant,
        validUntil: Instant,
        maxStayDays: Int?,
        multiEntry: Boolean,
        notes: String?,
        createdAt: Instant? = null,
    ): Long

    @Suppress("LongParameterList")
    suspend fun update(
        id: Long,
        countryCode: String,
        type: VisaType,
        scope: VisaScope,
        documentNumber: String?,
        issuedAt: Instant?,
        validFrom: Instant,
        validUntil: Instant,
        maxStayDays: Int?,
        multiEntry: Boolean,
        notes: String?,
    )

    suspend fun deleteById(id: Long)
    suspend fun deleteAll()
    suspend fun count(): Long
}
