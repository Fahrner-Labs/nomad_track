package com.fahrnerlabs.nomadtrack.data.repository

import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.data.database.Ping_chain
import com.fahrnerlabs.nomadtrack.domain.integrity.SealedDay
import com.fahrnerlabs.nomadtrack.domain.repository.PingChainRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlin.time.Instant

class SqlDelightPingChainRepository(
    private val database: NomadTrackDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : PingChainRepository {

    private val queries get() = database.pingChainQueries

    override suspend fun getAll(): List<SealedDay> = withContext(ioDispatcher) {
        queries.selectAll().executeAsList().map(Ping_chain::toDomain)
    }

    override suspend fun lastSealed(): SealedDay? = withContext(ioDispatcher) {
        queries.selectLast().executeAsOneOrNull()?.toDomain()
    }

    override suspend fun appendAll(days: List<SealedDay>) {
        if (days.isEmpty()) return
        withContext(ioDispatcher) {
            database.transaction {
                for (d in days) {
                    queries.insertDay(
                        day_epoch = d.dayEpoch,
                        digest = d.digest,
                        prev_hash = d.prevHash,
                        chain_hash = d.chainHash,
                        ping_count = d.pingCount.toLong(),
                        sealed_at = d.sealedAt.toEpochMilliseconds(),
                    )
                }
            }
        }
    }

    override suspend fun count(): Long = withContext(ioDispatcher) {
        queries.countAll().executeAsOne()
    }

    override suspend fun deleteAll() {
        withContext(ioDispatcher) { queries.deleteAll() }
    }
}

private fun Ping_chain.toDomain(): SealedDay = SealedDay(
    dayEpoch = day_epoch,
    digest = digest,
    prevHash = prev_hash,
    chainHash = chain_hash,
    pingCount = ping_count.toInt(),
    sealedAt = Instant.fromEpochMilliseconds(sealed_at),
)
