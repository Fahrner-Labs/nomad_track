package com.fahrnerlabs.nomadtrack.domain.integrity

/**
 * SHA-256 for the integrity chain (plan 8). Interface-in-common,
 * implementation-per-platform (project convention over expect/actual) —
 * Android/JVM uses `java.security.MessageDigest`; iOS gets CommonCrypto
 * when the target revives.
 */
interface Hasher {
    /** Lowercase hex SHA-256 of [input]. */
    fun sha256Hex(input: ByteArray): String
}
