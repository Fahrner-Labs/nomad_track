package com.fahrnerlabs.nomadtrack.domain.integrity

import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.usecase.selectCanonicalPingIds
import kotlin.time.Instant

/**
 * The ping hash chain (plan 8, review §7.1): one sealed record per finished
 * UTC day, each linking to the previous day's chain hash. The digest covers
 * the day's *canonical* ping subset ([selectCanonicalPingIds]) — the same
 * set thinning preserves — so sealed days stay verifiable after pruning.
 */
data class SealedDay(
    /** UTC epoch day (timestampMs / 86_400_000). */
    val dayEpoch: Long,
    /** SHA-256 of the day's canonical serialization. */
    val digest: String,
    /** Previous day's [chainHash]; [GENESIS_HASH] for the first sealed day. */
    val prevHash: String,
    /** SHA-256 over (prevHash, dayEpoch, digest) — the link auditors follow. */
    val chainHash: String,
    val pingCount: Int,
    val sealedAt: Instant,
)

const val GENESIS_HASH = "GENESIS"
const val CHAIN_FORMAT = "v1"
const val MS_PER_UTC_DAY = 86_400_000L

fun Instant.toUtcEpochDay(): Long = toEpochMilliseconds().floorDiv(MS_PER_UTC_DAY)

/**
 * The day's canonical pings in deterministic order: the thinning survivors,
 * sorted by their serialized form. Idempotent — running it on an already
 * thinned day returns the same list, which is what lets sealing happen
 * before OR after thinning with an identical digest.
 */
fun canonicalPingsForDigest(dayPings: List<LocationPing>): List<String> {
    val keep = selectCanonicalPingIds(dayPings)
    return dayPings
        .filter { it.id in keep }
        .map(::serializePing)
        .sorted()
}

/**
 * Id-free, bit-stable serialization (plan 8): ids are excluded because backup
 * restore reassigns them; doubles go through [Double.toBits] hex so the value
 * hashed is the exact IEEE 754 payload SQLite stores and kotlinx-serialization
 * round-trips. Any change to this format is a breaking change to every
 * sealed chain in existence — version-bump [CHAIN_FORMAT] instead.
 */
internal fun serializePing(p: LocationPing): String = listOf(
    p.timestamp.toEpochMilliseconds().toString(),
    p.latitude.toBits().toString(16),
    p.longitude.toBits().toString(16),
    p.accuracyMeters?.toBits()?.toString(16) ?: "null",
    p.countryCode ?: "null",
    p.source.dbValue,
    if (p.isMock) "1" else "0",
    p.tz ?: "null",
).joinToString("|")

/** Digest of one UTC day. Empty days seal too — absence is also a claim. */
fun dayDigest(dayEpoch: Long, canonicalLines: List<String>, hasher: Hasher): String {
    val payload = buildString {
        append(CHAIN_FORMAT).append("|day=").append(dayEpoch)
        append("|n=").append(canonicalLines.size)
        for (line in canonicalLines) {
            append('\n').append(line)
        }
    }
    return hasher.sha256Hex(payload.encodeToByteArray())
}

fun chainHash(prevHash: String, dayEpoch: Long, digest: String, hasher: Hasher): String =
    hasher.sha256Hex("$CHAIN_FORMAT|$prevHash|$dayEpoch|$digest".encodeToByteArray())
