package com.fahrnerlabs.nomadtrack.backup

/** Whether this phone already holds records the restore would replace. */
fun interface UserDataPresence {
    suspend fun hasData(): Boolean
}
