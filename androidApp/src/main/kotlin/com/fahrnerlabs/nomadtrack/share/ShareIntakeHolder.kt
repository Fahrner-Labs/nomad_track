package com.fahrnerlabs.nomadtrack.share

import android.net.Uri

/**
 * A short-lived hand-off slot for share-intent payloads on their way from
 * MainActivity (which extracts the URIs out of an ACTION_SEND intent) into
 * the [com.fahrnerlabs.nomadtrack.viewmodel.ShareReceiverViewModel] that
 * runs the suggester and attaches the file.
 *
 * URIs from the share sheet are valid for the receiving Activity's lifetime
 * because the sender stamps the intent with FLAG_GRANT_READ_URI_PERMISSION.
 * Since we navigate inside MainActivity, the URI stays alive — no need to
 * copy to disk just to bridge the navigation step.
 *
 * **Process-death caveat**: if Android kills the app while the user is in
 * the share flow, the URI is gone on restart. That's an acceptable v1
 * limitation — the user can simply re-share. We'd graduate to disk staging
 * if this becomes a real complaint.
 */
class ShareIntakeHolder {
    @Volatile
    private var pending: IncomingShare? = null

    fun stage(share: IncomingShare) {
        pending = share
    }

    /** Read-and-clear so the next screen creation doesn't replay an old share. */
    fun consume(): IncomingShare? {
        val current = pending
        pending = null
        return current
    }
}

data class IncomingShare(
    val uri: Uri,
    val mimeType: String,
)
