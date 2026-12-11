package com.fahrnerlabs.nomadtrack.release

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidVersionTest {
    @Test
    fun `final tag derives the version name and code`() {
        val release = AndroidVersion.parseTag("android-v0.1.0")

        assertEquals("android-v0.1.0", release.tag)
        assertEquals("0.1.0", release.versionName)
        assertEquals(1009, release.versionCode)
        assertFalse(release.prerelease)
    }

    @Test
    fun `release candidate keeps the rc suffix in the version name`() {
        val release = AndroidVersion.parseTag("android-v0.1.0-rc1")

        assertEquals("0.1.0-rc1", release.versionName)
        assertEquals(1001, release.versionCode)
        assertTrue(release.prerelease)
    }

    @Test
    fun `rc to final rises monotonically through the sentinel`() {
        assertEquals(1001, AndroidVersion.versionCode(0, 1, 0, 1))
        assertEquals(1008, AndroidVersion.versionCode(0, 1, 0, 8))
        assertEquals(1009, AndroidVersion.versionCode(0, 1, 0, null))
        assertEquals(1019, AndroidVersion.versionCode(0, 1, 1, null))
        assertEquals(2009, AndroidVersion.versionCode(0, 2, 0, null))
        assertEquals(100009, AndroidVersion.versionCode(1, 0, 0, null))
    }

    @Test
    fun `multi digit components are encoded without carrying`() {
        // 1*100000 + 99*1000 + 9*10 + 9
        assertEquals(199099, AndroidVersion.versionCode(1, 99, 9, null))
    }

    @Test
    fun `version name drops only the android-v prefix`() {
        assertEquals("12.34.5", AndroidVersion.parseTag("android-v12.34.5").versionName)
        assertEquals("12.34.5-rc8", AndroidVersion.parseTag("android-v12.34.5-rc8").versionName)
        assertEquals(1234058, AndroidVersion.parseTag("android-v12.34.5-rc8").versionCode)
    }

    @Test
    fun `tags outside the grammar are rejected`() {
        val invalid = listOf(
            "",
            "1.2.3",
            "v1.2.3",
            "android-1.2.3",
            "android-v1.2",
            "android-v1.2.3.4",
            "android-v1.2.3-rc",
            "android-v1.2.3-rc0",
            "android-v1.2.3-rc01",
            "android-v1.2.3-beta1",
            "android-v1.2.3 ",
            " android-v1.2.3",
            "nomadtrack-v1.2.3",
        )

        invalid.forEach { tag ->
            assertThrows("expected '$tag' to be rejected", IllegalArgumentException::class.java) {
                AndroidVersion.parseTag(tag)
            }
        }
    }

    @Test
    fun `components that would collide in the formula are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { AndroidVersion.versionCode(1, 100, 0, null) }
        assertThrows(IllegalArgumentException::class.java) { AndroidVersion.versionCode(1, 0, 10, null) }
        assertThrows(IllegalArgumentException::class.java) { AndroidVersion.versionCode(1, 0, 0, 0) }
        assertThrows(IllegalArgumentException::class.java) { AndroidVersion.versionCode(1, 0, 0, 9) }
        assertThrows(IllegalArgumentException::class.java) { AndroidVersion.parseTag("android-v1.2.3-rc9") }
    }
}
