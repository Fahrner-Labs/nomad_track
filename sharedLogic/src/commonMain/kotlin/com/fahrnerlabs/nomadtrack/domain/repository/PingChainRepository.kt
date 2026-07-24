package com.fahrnerlabs.nomadtrack.domain.repository

import com.fahrnerlabs.nomadtrack.domain.integrity.SealedDay

interface PingChainRepository {
    /** All sealed days, ascending by day. */
    suspend fun getAll(): List<SealedDay>

    /** The most recently sealed day, or null for an empty chain. */
    suspend fun lastSealed(): SealedDay?

    /** Append new sealed days; implementations batch into one transaction. */
    suspend fun appendAll(days: List<SealedDay>)

    suspend fun count(): Long

    suspend fun deleteAll()
}
