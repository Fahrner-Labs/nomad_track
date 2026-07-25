package com.fahrnerlabs.nomadtrack.domain.applock

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppLockTimeoutTest {

    @Test
    fun immediateRelocksOnAnyBackgrounding() {
        assertTrue(AppLockTimeout.IMMEDIATE.shouldRelock(0L))
        assertTrue(AppLockTimeout.IMMEDIATE.shouldRelock(1L))
    }

    @Test
    fun thirtySecondsGraceBoundary() {
        assertFalse(AppLockTimeout.AFTER_30_SECONDS.shouldRelock(29_999L))
        assertTrue(AppLockTimeout.AFTER_30_SECONDS.shouldRelock(30_000L))
    }

    @Test
    fun fiveMinutesGraceBoundary() {
        assertFalse(AppLockTimeout.AFTER_5_MINUTES.shouldRelock(299_999L))
        assertTrue(AppLockTimeout.AFTER_5_MINUTES.shouldRelock(300_000L))
    }

    @Test
    fun coldStartOnlyNeverRelocksOnBackgrounding() {
        assertFalse(AppLockTimeout.COLD_START_ONLY.shouldRelock(0L))
        assertFalse(AppLockTimeout.COLD_START_ONLY.shouldRelock(Long.MAX_VALUE))
    }

    @Test
    fun storageParseRoundTripsAndFallsBack() {
        AppLockTimeout.entries.forEach {
            assertEquals(it, AppLockTimeout.fromStorageName(it.name))
        }
        assertEquals(AppLockTimeout.DEFAULT, AppLockTimeout.fromStorageName(null))
        assertEquals(AppLockTimeout.DEFAULT, AppLockTimeout.fromStorageName("bogus"))
    }
}
