package com.fahrnerlabs.nomadtrack.data.integrity

import com.fahrnerlabs.nomadtrack.domain.integrity.Hasher
import java.security.MessageDigest

class MessageDigestHasher : Hasher {
    override fun sha256Hex(input: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(input)
            .joinToString("") { byte -> ((byte.toInt() and 0xFF) + 0x100).toString(16).substring(1) }
}
