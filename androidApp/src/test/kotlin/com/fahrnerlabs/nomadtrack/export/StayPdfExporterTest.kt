package com.fahrnerlabs.nomadtrack.export

import android.app.Application
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainBreakReason
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainSegment
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainVerification
import java.util.Locale
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StayPdfExporterTest {

    private fun resources(locale: Locale): Resources {
        val base = RuntimeEnvironment.getApplication()
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config).resources
    }

    private fun date(day: Int): LocalDate = LocalDate(2026, 10, day)

    private fun segments(count: Int): List<ChainSegment> = List(count) { index ->
        if (index % 2 == 0) {
            ChainSegment.Verified(date(1 + index), date(1 + index), 1, "0123456789abcdef0123456789abcdef")
        } else {
            ChainSegment.Broken(date(1 + index), date(1 + index), ChainBreakReason.DATA)
        }
    }

    @Test
    fun manySegmentsAreBoundedAndReportTheOmittedCount() {
        val lines = StayPdfExporter.integrityLines(
            ChainVerification.Segments(segments(20)),
            resources(Locale.ENGLISH),
        )
        assertEquals(6, lines.size)
        assertEquals("Integrity: 15 more ranges could not be listed.", lines.last())
    }

    @Test
    fun atMostFiveSegmentsAreListedWithoutOmittedLine() {
        val lines = StayPdfExporter.integrityLines(
            ChainVerification.Segments(segments(5)),
            resources(Locale.ENGLISH),
        )
        assertEquals(5, lines.size)
        assertTrue(lines.none { it.contains("could not be listed") })
    }

    @Test
    fun oneOmittedSegmentUsesSingularWording() {
        val lines = StayPdfExporter.integrityLines(
            ChainVerification.Segments(segments(6)),
            resources(Locale.ENGLISH),
        )
        assertEquals("Integrity: 1 more range could not be listed.", lines.last())
    }

    @Test
    fun longestVerifiedRangeLineFitsThePageInBothLanguages() {
        val longest = ChainVerification.Segments(
            listOf(
                ChainSegment.Verified(
                    LocalDate(2026, 10, 14),
                    LocalDate(2026, 12, 31),
                    79,
                    "0123456789abcdef0123456789abcdef",
                ),
            ),
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 10f }
        val available = 595f - 2 * 36f
        for (locale in listOf(Locale.ENGLISH, Locale.GERMAN)) {
            val line = StayPdfExporter.integrityLines(longest, resources(locale)).single()
            val width = paint.measureText(line)
            assertTrue("$locale width measurement looks stubbed: $width", width > available / 2)
            assertTrue("$locale line clips (${width}pt > ${available}pt): $line", width <= available)
        }
    }
}
