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
 * We copy each picked image into our own filesDir and store the relative path, which keeps
 * the file alive for as long as we want it and lets us export evidence later without
 * extra permission gymnastics.
 */
class EvidenceFileStore(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun copyFromUri(uri: Uri, stayId: Long): String = withContext(ioDispatcher) {
        val ext = inferExtension(uri) ?: DEFAULT_EXT
        val relPath = "$EVIDENCE_DIR/$stayId/${System.currentTimeMillis()}.$ext"
        val target = File(context.filesDir, relPath).apply { parentFile?.mkdirs() }
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Could not open input stream for $uri")
        input.use { src ->
            target.outputStream().use { dst ->
                src.copyTo(dst)
            }
        }
        relPath
    }

    suspend fun delete(relativePath: String) {
        withContext(ioDispatcher) {
            File(context.filesDir, relativePath).takeIf { it.exists() }?.delete()
        }
    }

    fun fileFor(relativePath: String): File = File(context.filesDir, relativePath)

    private fun inferExtension(uri: Uri): String? {
        val mimeType = context.contentResolver.getType(uri) ?: return null
        return MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
    }

    private companion object {
        const val EVIDENCE_DIR = "evidence"
        const val DEFAULT_EXT = "jpg"
    }
}
