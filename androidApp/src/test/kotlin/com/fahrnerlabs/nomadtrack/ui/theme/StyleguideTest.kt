package com.fahrnerlabs.nomadtrack.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.io.File
import java.util.Locale
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Anti-drift check for `docs/design/styleguide.html`: every colour row, hex value and contrast
 * ratio on the page must equal the compiled palette, and every token must be documented.
 * Fix a failure with `python3 scripts/styleguide.py`.
 */
class StyleguideTest {
    private val html: String = locate("docs/design/styleguide.html").readText()
    private val light = tokens(LightNomadColors)
    private val dark = tokens(DarkNomadColors)

    @Test
    fun everyTokenIsDocumentedWithItsCurrentValues() {
        val rows = ROW.findAll(html).associate { it.groupValues[1] to (it.groupValues[2] to it.groupValues[3]) }
        assertEquals("tokens on the page and in Color.kt", light.keys, rows.keys)
        for ((name, hex) in rows) {
            assertEquals("$name light", light.getValue(name), hex.first)
            assertEquals("$name dark", dark.getValue(name), hex.second)
        }
    }

    @Test
    fun contrastRatiosMatchThePalette() {
        val cells = RATIO.findAll(html).toList()
        assertTrue("page lists contrast ratios", cells.isNotEmpty())
        for (m in cells) {
            val (fg, bg) = m.destructured
            val l = m.groupValues[3]
            val d = m.groupValues[4]
            assertEquals("$fg on $bg light", ratio(light.getValue(fg), light.getValue(bg)), l.toDouble(), 0.006)
            assertEquals("$fg on $bg dark", ratio(dark.getValue(fg), dark.getValue(bg)), d.toDouble(), 0.006)
        }
    }

    // NomadTrackColors holds Compose Colors (value class over long); read the fields reflectively so a
    // new token appears here without editing the test.
    private fun tokens(colors: NomadTrackColors): Map<String, String> =
        NomadTrackColors::class.java.declaredFields
            .filter { it.type == java.lang.Long.TYPE }
            .associate {
                it.isAccessible = true
                val argb = Color(it.getLong(colors).toULong()).toArgb() and 0xFFFFFF
                it.name to String.format(Locale.ROOT, "#%06X", argb)
            }

    private fun ratio(a: String, b: String): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun luminance(hex: String): Double {
        val c = (1..5 step 2).map { hex.substring(it, it + 2).toInt(16) / 255.0 }
            .map { if (it <= 0.03928) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]
    }

    private fun locate(path: String): File =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, path) }
            .first { it.exists() }

    private companion object {
        val ROW = Regex("""<tr data-token="(\w+)" data-light="(#\w{6})" data-dark="(#\w{6})"""")
        val RATIO = Regex("""data-fg="(\w+)" data-bg="(\w+)" data-light="([\d.]+)" data-dark="([\d.]+)"""")
    }
}
