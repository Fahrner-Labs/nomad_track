package com.fahrnerlabs.nomadtrack.domain.integrity

import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PingChainRepository
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * Full re-verification of the integrity chain from the surviving pings
 * (plan 8). Everything is recomputed — nothing is trusted from the chain
 * rows except what the hashes themselves prove. The walk never stops at the
 * first failure: every broken day or missing-day range is reported, and later
 * days whose own digest, row hash and link check out stay verified
 * (FAH-697, ADR 0013's claim is per sealed day).
 */
sealed interface ChainVerification {
    /** No days sealed yet (fresh install / first day still running). */
    data object Empty : ChainVerification

    data class Segments(val segments: List<ChainSegment>) : ChainVerification {
        val allVerified: Boolean
            get() = segments.isNotEmpty() && segments.all { it is ChainSegment.Verified }

        val verifiedDays: Int
            get() = segments.sumOf { (it as? ChainSegment.Verified)?.sealedDays ?: 0 }

        val brokenDays: Int
            get() = segments.sumOf { segment ->
                if (segment is ChainSegment.Broken) {
                    (segment.toDay.toEpochDays() - segment.fromDay.toEpochDays() + 1).toInt()
                } else {
                    0
                }
            }

        val hasBroken: Boolean get() = brokenDays > 0
    }
}

enum class ChainBreakReason {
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

sealed interface ChainSegment {
    val fromDay: LocalDate
    val toDay: LocalDate

    data class Verified(
        override val fromDay: LocalDate,
        override val toDay: LocalDate,
        val sealedDays: Int,
        /** Last sealed day's chain hash in this range — the range's head. */
        val headHash: String,
    ) : ChainSegment

    data class Broken(
        override val fromDay: LocalDate,
        override val toDay: LocalDate,
        val reason: ChainBreakReason,
    ) : ChainSegment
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

        val segments = mutableListOf<ChainSegment>()
        var expectedPrev: String? = GENESIS_HASH
        var expectedDay = chain.first().dayEpoch
        var verifiedStart: Long? = null
        var verifiedLast: SealedDay? = null

        fun flushVerified() {
            val start = verifiedStart ?: return
            val last = verifiedLast ?: return
            segments += ChainSegment.Verified(
                fromDay = LocalDate.fromEpochDays(start.toInt()),
                toDay = LocalDate.fromEpochDays(last.dayEpoch.toInt()),
                sealedDays = (last.dayEpoch - start + 1).toInt(),
                headHash = last.chainHash,
            )
            verifiedStart = null
            verifiedLast = null
        }

        for (sealed in chain) {
            if (sealed.dayEpoch > expectedDay) {
                flushVerified()
                segments += ChainSegment.Broken(
                    fromDay = LocalDate.fromEpochDays(expectedDay.toInt()),
                    toDay = LocalDate.fromEpochDays((sealed.dayEpoch - 1).toInt()),
                    reason = ChainBreakReason.GAP,
                )
                // A deleted row ends one verified range; the next present row starts a new
                // one from its own prev_hash instead of a link to the missing row.
                expectedPrev = null
            }

            val linkOk = expectedPrev == null || sealed.prevHash == expectedPrev
            val lines = canonicalPingsForDigest(byDay[sealed.dayEpoch].orEmpty())
            val dataOk = dayDigest(sealed.dayEpoch, lines, hasher) == sealed.digest
            val rowOk = chainHash(sealed.prevHash, sealed.dayEpoch, sealed.digest, hasher) == sealed.chainHash
            val reason = when {
                !linkOk -> ChainBreakReason.LINK
                !dataOk -> ChainBreakReason.DATA
                !rowOk -> ChainBreakReason.ROW
                else -> null
            }
            if (reason != null) {
                flushVerified()
                val day = LocalDate.fromEpochDays(sealed.dayEpoch.toInt())
                segments += ChainSegment.Broken(fromDay = day, toDay = day, reason = reason)
            } else {
                if (verifiedStart == null) verifiedStart = sealed.dayEpoch
                verifiedLast = sealed
            }
            expectedPrev = sealed.chainHash
            expectedDay = sealed.dayEpoch + 1
        }
        flushVerified()
        return ChainVerification.Segments(segments)
    }
}
