package com.fahrnerlabs.nomadtrack.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Fire an ACTION_VIEW for a content URI with a read grant (review §4.16 —
 * previously two private copies: evidence files and exported documents).
 */
fun openWithViewer(context: Context, uri: Uri) {
    val mime = context.contentResolver.getType(uri) ?: "*/*"
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(intent) }
}

/** View an app-private file through the FileProvider. */
fun openWithViewer(context: Context, file: File) {
    if (!file.exists()) return
    val authority = "${context.packageName}.fileprovider"
    openWithViewer(context, FileProvider.getUriForFile(context, authority, file))
}
