package com.fahrnerlabs.nomadtrack.domain.applock

/**
 * How long the app may stay unlocked after leaving the foreground before the
 * next return requires authentication again. [COLD_START_ONLY] never re-locks
 * on backgrounding — only a fresh process launch does.
 */
enum class AppLockTimeout(val graceMillis: Long?) {
    IMMEDIATE(0L),
    AFTER_30_SECONDS(30_000L),
    AFTER_5_MINUTES(300_000L),
    COLD_START_ONLY(null),
    ;

    fun shouldRelock(elapsedMillis: Long): Boolean {
        val grace = graceMillis ?: return false
        return elapsedMillis >= grace
    }

    companion object {
        val DEFAULT = IMMEDIATE

        /** Storage-safe parse: unknown/legacy values fall back to the default. */
        fun fromStorageName(name: String?): AppLockTimeout =
            entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}
