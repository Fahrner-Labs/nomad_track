package com.fahrnerlabs.nomadtrack.backup

import kotlinx.coroutines.CancellationException

/** Whether this phone already holds records the restore would replace. */
fun interface UserDataPresence {
    suspend fun hasData(): Boolean
}

/**
 * Fail-safe read for destructive warnings: a database error assumes existing data,
 * and cancellation still cancels the caller.
 */
suspend fun UserDataPresence.hasDataOrAssumePresent(): Boolean =
    try {
        hasData()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Throwable) {
        true
    }
