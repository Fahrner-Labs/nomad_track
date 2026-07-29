package com.fahrnerlabs.nomadtrack.logging

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/**
 * Shares the on-device diagnostic log via the system share sheet. The file is
 * served through the app's FileProvider, so nothing leaves the device until the
 * user picks a target. Shows [noLogsMessage] when there's nothing to share yet.
 *
 * Shared by both entry points: Settings → Troubleshoot and the Recent-pings screen.
 */
fun shareDiagnosticLog(context: Context, logFile: File?, noLogsMessage: String) {
    if (logFile == null) {
        Toast.makeText(context, noLogsMessage, Toast.LENGTH_SHORT).show()
        return
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", logFile)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "NomadTrack diagnostics")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}
