package com.fahrnerlabs.nomadtrack.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The palette contract in DESIGN.md ("Status levels, colours and thresholds"
 * and the palette table in "Palette proposal"). Expected values are copied from
 * the design document, not derived from the implementation.
 */
class TokenPaletteTest {

    @Test
    fun lightPaletteMatchesDesignContract() {
        assertTokens(LightNomadColors, LIGHT_EXPECTED)
    }

    @Test
    fun darkPaletteMatchesDesignContract() {
        assertTokens(DarkNomadColors, DARK_EXPECTED)
    }

    @Test
    fun lightThemePassesDesignContrastTable() {
        assertContrastTable(LightNomadColors)
    }

    @Test
    fun darkThemePassesDesignContrastTable() {
        assertContrastTable(DarkNomadColors)
    }

    private fun assertTokens(actual: NomadTrackColors, expected: Map<String, Long>) {
        assertEquals("page", Color(expected.getValue("page")), actual.page)
        assertEquals("card", Color(expected.getValue("card")), actual.card)
        assertEquals("ink", Color(expected.getValue("ink")), actual.ink)
        assertEquals("muted", Color(expected.getValue("muted")), actual.muted)
        assertEquals("accent", Color(expected.getValue("accent")), actual.accent)
        assertEquals("onAccent", Color(expected.getValue("onAccent")), actual.onAccent)
        assertEquals("line", Color(expected.getValue("line")), actual.line)
        assertEquals("track", Color(expected.getValue("track")), actual.track)
        assertEquals("badge", Color(expected.getValue("badge")), actual.badge)
        assertEquals("bottomBar", Color(expected.getValue("bottomBar")), actual.bottomBar)
        assertEquals("warning", Color(expected.getValue("warning")), actual.warning)
        assertEquals(
            "warningCalmTint",
            Color(expected.getValue("warningCalmTint")),
            actual.warningCalmTint,
        )
        assertEquals(
            "warningLoudFill",
            Color(expected.getValue("warningLoudFill")),
            actual.warningLoudFill,
        )
        assertEquals("danger", Color(expected.getValue("danger")), actual.danger)
        assertEquals(
            "dangerCalmTint",
            Color(expected.getValue("dangerCalmTint")),
            actual.dangerCalmTint,
        )
        assertEquals(
            "dangerLoudFill",
            Color(expected.getValue("dangerLoudFill")),
            actual.dangerLoudFill,
        )
        assertEquals("good", Color(expected.getValue("good")), actual.good)
        assertEquals("goodTint", Color(expected.getValue("goodTint")), actual.goodTint)
        assertEquals(
            "supportingOnLoudFill",
            Color(expected.getValue("supportingOnLoudFill")),
            actual.supportingOnLoudFill,
        )
    }

    private fun assertContrastTable(tokens: NomadTrackColors) {
        val pairs = listOf(
            ContrastPair("ink on card", tokens.ink, tokens.card, TEXT_MINIMUM),
            ContrastPair("muted on card", tokens.muted, tokens.card, TEXT_MINIMUM),
            ContrastPair("accent button text", tokens.onAccent, tokens.accent, TEXT_MINIMUM),
            ContrastPair(
                "warning on loud fill",
                tokens.warning,
                tokens.warningLoudFill,
                TEXT_MINIMUM,
            ),
            ContrastPair(
                "warning on calm tint",
                tokens.warning,
                tokens.warningCalmTint,
                TEXT_MINIMUM,
            ),
            ContrastPair("warning on card", tokens.warning, tokens.card, TEXT_MINIMUM),
            ContrastPair(
                "warning bar on track",
                tokens.warning,
                tokens.track,
                NON_TEXT_MINIMUM,
            ),
            ContrastPair("danger on loud fill", tokens.danger, tokens.dangerLoudFill, TEXT_MINIMUM),
            ContrastPair("danger on calm tint", tokens.danger, tokens.dangerCalmTint, TEXT_MINIMUM),
            ContrastPair("danger on card", tokens.danger, tokens.card, TEXT_MINIMUM),
            ContrastPair("danger bar on track", tokens.danger, tokens.track, NON_TEXT_MINIMUM),
            ContrastPair(
                "supporting text on warning loud fill",
                tokens.supportingOnLoudFill,
                tokens.warningLoudFill,
                TEXT_MINIMUM,
            ),
            ContrastPair(
                "supporting text on danger loud fill",
                tokens.supportingOnLoudFill,
                tokens.dangerLoudFill,
                TEXT_MINIMUM,
            ),
            ContrastPair("good on card", tokens.good, tokens.card, TEXT_MINIMUM),
            ContrastPair("good on page", tokens.good, tokens.page, TEXT_MINIMUM),
            ContrastPair("good bar on track", tokens.good, tokens.track, NON_TEXT_MINIMUM),
            ContrastPair("good on tint", tokens.good, tokens.goodTint, TEXT_MINIMUM),
            ContrastPair("ink on page", tokens.ink, tokens.page, TEXT_MINIMUM),
            ContrastPair("muted on page", tokens.muted, tokens.page, TEXT_MINIMUM),
            ContrastPair("ink on badge", tokens.ink, tokens.badge, TEXT_MINIMUM),
            ContrastPair("muted on badge", tokens.muted, tokens.badge, TEXT_MINIMUM),
            ContrastPair("ink on track", tokens.ink, tokens.track, TEXT_MINIMUM),
            ContrastPair("muted on track", tokens.muted, tokens.track, TEXT_MINIMUM),
            ContrastPair("accent on card", tokens.accent, tokens.card, TEXT_MINIMUM),
            ContrastPair("accent on page", tokens.accent, tokens.page, TEXT_MINIMUM),
        )

        pairs.forEach { pair ->
            val ratio = contrast(pair.foreground, pair.background)
            assertTrue(
                "${pair.name}: ${format(ratio)}:1 is below ${pair.minimum}:1",
                ratio >= pair.minimum,
            )
        }
    }

    private fun contrast(foreground: Color, background: Color): Double {
        val first = luminance(foreground)
        val second = luminance(background)
        val lighter = max(first, second)
        val darker = min(first, second)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun luminance(color: Color): Double {
        fun channel(value: Float): Double {
            val c = value.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) +
            0.7152 * channel(color.green) +
            0.0722 * channel(color.blue)
    }

    private fun format(value: Double): String = "%.2f".format(value)

    private data class ContrastPair(
        val name: String,
        val foreground: Color,
        val background: Color,
        val minimum: Double,
    )

    private companion object {
        const val TEXT_MINIMUM = 4.5
        const val NON_TEXT_MINIMUM = 3.0

        val LIGHT_EXPECTED = mapOf(
            "page" to 0xFFF2F4F6,
            "card" to 0xFFFFFFFF,
            "ink" to 0xFF141A1F,
            "muted" to 0xFF5A6873,
            "accent" to 0xFF3550D6,
            "onAccent" to 0xFFFFFFFF,
            "line" to 0xFFE6E8ED,
            "track" to 0xFFE3E6EC,
            "badge" to 0xFFE4E7EE,
            "bottomBar" to 0xFFFFFFFF,
            "warning" to 0xFF8A5300,
            "warningCalmTint" to 0xFFFFF1D6,
            "warningLoudFill" to 0xFFFFD98A,
            "danger" to 0xFFB3122B,
            "dangerCalmTint" to 0xFFFDEAED,
            "dangerLoudFill" to 0xFFF9C3CB,
            "good" to 0xFF1F7A4A,
            "goodTint" to 0xFFE4F4EB,
            "supportingOnLoudFill" to 0xFF44505B,
        )

        val DARK_EXPECTED = mapOf(
            "page" to 0xFF12171B,
            "card" to 0xFF1B2229,
            "ink" to 0xFFEAEFF2,
            "muted" to 0xFF9AA8B3,
            "accent" to 0xFF8FA8FF,
            "onAccent" to 0xFF0B1226,
            "line" to 0xFF262A32,
            "track" to 0xFF2A2F38,
            "badge" to 0xFF2A303A,
            "bottomBar" to 0xFF14171C,
            "warning" to 0xFFF2B44A,
            "warningCalmTint" to 0xFF3A2B10,
            "warningLoudFill" to 0xFF5E4207,
            "danger" to 0xFFFF8A97,
            "dangerCalmTint" to 0xFF3D151C,
            "dangerLoudFill" to 0xFF661A26,
            "good" to 0xFF5FC58A,
            "goodTint" to 0xFF14301F,
            "supportingOnLoudFill" to 0xFFD2D7DF,
        )
    }
}
