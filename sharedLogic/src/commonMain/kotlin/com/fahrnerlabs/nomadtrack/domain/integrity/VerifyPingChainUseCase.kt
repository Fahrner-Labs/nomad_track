package com.fahrnerlabs.nomadtrack.domain.integrity

import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PingChainRepository
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * Full re-verification of the integrity chain from the surviving pings
 * (plan 8). Everything is recomputed — nothing is trusted from the chain
 * rows except what the hashes themselves prove. First failure wins.
 */
sealed interface ChainVerification {
    /** No days sealed yet (fresh install / first day still running). */
    data object Empty : ChainVerification

    data class Verified(
        val sealedDays: Int,
        /** Last sealed UTC day. */
        val throughDay: LocalDate,
        /** The chain head an export or auditor pins against. */
        val headHash: String,
    ) : ChainVerification

    data class Broken(
        val atDay: LocalDate,
        val reason: Reason,
    ) : ChainVerification {
        enum class Reason {
            /** A sealed day is missing from the chain — a row was deleted. */
            GAP,

            /** prev_hash doesn't match the previous day's chain hash. */
            LINK,

            /** Recomputed ping digest differs — pings on a sealed day were
             *  modified, inserted, or deleted (beyond canonical thinning). */
            DATA,

            /** The row's chain_hash doesn't match its own fields. */
            ROW,
        }
    }
}

class VerifyPingChainUseCase(
    private val pingRepository: LocationPingRepository,
    private val chainRepository: PingChainRepository,
    private val hasher: Hasher,
) {
    suspend operator fun invoke(): ChainVerification {
        val chain = chainRepository.getAll()
        if (chain.isEmpty()) return ChainVerification.Empty

        val lastDay = chain.last().dayEpoch
        val pings = pingRepository.getBefore(
            cutoff = Instant.fromEpochMilliseconds((lastDay + 1) * MS_PER_UTC_DAY),
        )
        val byDay = pings.groupBy { it.timestamp.toUtcEpochDay() }

        var prev = GENESIS_HASH
        var expectedDay = chain.first().dayEpoch
        for (sealed in chain) {
            if (sealed.dayEpoch != expectedDay) {
                return broken(expectedDay, ChainVerification.Broken.Reason.GAP)
            }
            if (sealed.prevHash != prev) {
                return broken(sealed.dayEpoch, ChainVerification.Broken.Reason.LINK)
            }
            val lines = canonicalPingsForDigest(byDay[sealed.dayEpoch].orEmpty())
            if (dayDigest(sealed.dayEpoch, lines, hasher) != sealed.digest) {
                return broken(sealed.dayEpoch, ChainVerification.Broken.Reason.DATA)
            }
            if (chainHash(prev, sealed.dayEpoch, sealed.digest, hasher) != sealed.chainHash) {
                return broken(sealed.dayEpoch, ChainVerification.Broken.Reason.ROW)
            }
            prev = sealed.chainHash
            expectedDay++
        }
        return ChainVerification.Verified(
            sealedDays = chain.size,
            throughDay = LocalDate.fromEpochDays(lastDay.toInt()),
            headHash = prev,
        )
    }

    private fun broken(day: Long, reason: ChainVerification.Broken.Reason) =
        ChainVerification.Broken(atDay = LocalDate.fromEpochDays(day.toInt()), reason = reason)
}
