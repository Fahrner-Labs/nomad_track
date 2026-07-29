package com.fahrnerlabs.nomadtrack.evidence

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Photo Picker URIs are short-lived — once the user navigates away, the grant can vanish.
 * We copy each picked image into our own filesDir under [EvidenceOwner.subdirectory] and
 * store the relative path, which keeps the file alive for as long as we want it and lets
 * us export evidence later without extra permission gymnastics.
 */
class EvidenceFileStore(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun copyFromUri(uri: Uri, owner: EvidenceOwner): String = withContext(ioDispatcher) {
        val ext = inferExtension(uri) ?: DEFAULT_EXT
        val relPath = "${owner.subdirectory}/${System.currentTimeMillis()}.$ext"
        val target = File(context.filesDir, relPath).apply { parentFile?.mkdirs() }
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Could not open input stream for $uri")
        input.use { src ->
            target.outputStream().use { dst -> src.copyTo(dst) }
        }
        relPath
    }

    /**
     * Copies an already-stored file into [owner]'s subdirectory under a fresh
     * name, returning the new relative path. Used when evidence graduates from a
     * planned trip onto a recorded stay (plan 9, phase 3b) — the caller deletes
     * the source afterwards. The byte copy (not a rename) keeps it correct even
     * if a future store spans volumes.
     */
    suspend fun copyExisting(fromRelativePath: String, owner: EvidenceOwner): String =
        withContext(ioDispatcher) {
            val source = File(context.filesDir, fromRelativePath)
            val ext = fromRelativePath.substringAfterLast('.', DEFAULT_EXT)
            val relPath = "${owner.subdirectory}/${System.currentTimeMillis()}.$ext"
            val target = File(context.filesDir, relPath).apply { parentFile?.mkdirs() }
            source.inputStream().use { src ->
                target.outputStream().use { dst -> src.copyTo(dst) }
            }
            relPath
        }

    suspend fun delete(relativePath: String) {
        withContext(ioDispatcher) {
            File(context.filesDir, relativePath).takeIf { it.exists() }?.delete()
        }
    }

    /**
     * Removes every stored file for [owner]. Call when the owning record is
     * deleted: DB rows cascade via foreign keys, but files do not — without this,
     * sensitive scans (passport photo pages etc.) linger on disk invisibly.
     */
    suspend fun deleteAllFor(owner: EvidenceOwner) {
        withContext(ioDispatcher) {
            File(context.filesDir, owner.subdirectory).deleteRecursively()
        }
    }

    /**
     * Wipes every stored evidence file across all owners. Used by "delete all
     * data" — DB rows are cleared separately; these files must go too or
     * sensitive scans linger on disk.
     */
    suspend fun deleteAllFiles() {
        withContext(ioDispatcher) {
            listOf("evidence", "visa_evidence", "personal_document_evidence", "planned_trip_evidence")
                .forEach { File(context.filesDir, it).deleteRecursively() }
        }
    }

    fun fileFor(relativePath: String): File = File(context.filesDir, relativePath)

    private fun inferExtension(uri: Uri): String? {
        val mimeType = context.contentResolver.getType(uri) ?: return null
        return MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
    }

    private companion object {
        const val DEFAULT_EXT = "jpg"
    }
}

sealed interface EvidenceOwner {
    val subdirectory: String

    data class Stay(val stayId: Long) : EvidenceOwner {
        override val subdirectory: String get() = "evidence/$stayId"
    }

    data class Visa(val visaId: Long) : EvidenceOwner {
        override val subdirectory: String get() = "visa_evidence/$visaId"
    }

    data class PersonalDocument(val documentId: Long) : EvidenceOwner {
        override val subdirectory: String get() = "personal_document_evidence/$documentId"
    }

    data class PlannedTrip(val tripId: Long) : EvidenceOwner {
        override val subdirectory: String get() = "planned_trip_evidence/$tripId"
    }
}
