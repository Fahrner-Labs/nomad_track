package com.fahrnerlabs.nomadtrack.export

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainSegment
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainVerification
import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.dateLabel
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.usecase.StatsPeriod
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import java.io.OutputStream
import kotlin.time.Instant

object StayPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val LINE_HEIGHT = 16f
    private const val ROW_HEIGHT = 18f
    private const val FOOTER_RESERVE = 30f
    private const val MAX_INTEGRITY_LINES = 5

    private const val COL_COUNTRY_X = MARGIN
    private const val COL_ENTRY_X = MARGIN + 130f
    private const val COL_EXIT_X = MARGIN + 230f
    private const val COL_DAYS_X = MARGIN + 330f
    private const val COL_CONF_X = MARGIN + 380f
    private const val COL_SOURCE_X = MARGIN + 440f

    // Crossings log columns
    private const val COL_CROSS_FROM_X = MARGIN + 170f
    private const val COL_CROSS_TO_X = MARGIN + 290f
    private const val COL_CROSS_SOURCE_X = MARGIN + 410f

    /**
     * [res] is a resource handle already localized to the chosen export
     * language (see [StayPdfExportController]); every user-visible string is
     * pulled from it so the document renders in that language independent of
     * the app's UI locale. Calendar dates stay ISO (yyyy-MM-dd) — unambiguous
     * for any authority, in any language.
     */
    fun write(data: PdfExportData, output: OutputStream, res: Resources) {
        val pdf = PdfDocument()
        try {
            val ctx = DrawCtx(pdf, res)
            ctx.drawHeader(data)
            ctx.drawSummary(data)
            ctx.drawCountryBreakdown(data)
            ctx.drawCrossingsLog(data)
            ctx.drawStaysTable(data)
            ctx.finishPage()
            pdf.writeTo(output)
        } finally {
            pdf.close()
        }
    }

    private class DrawCtx(private val pdf: PdfDocument, private val res: Resources) {
        private var pageNumber = 1
        private var page: PdfDocument.Page = pdf.startPage(pageInfo(pageNumber))
        private var canvas: Canvas = page.canvas
        private var y: Float = MARGIN + LINE_HEIGHT

        private val title = paint(textSize = 18f, bold = true)
        private val subtitle = paint(textSize = 10f, color = Color.DKGRAY)
        private val section = paint(textSize = 13f, bold = true)
        private val body = paint(textSize = 10f)
        private val headerCell = paint(textSize = 10f, bold = true)
        private val footer = paint(textSize = 9f, color = Color.GRAY)
        private val rule = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 0.5f
        }

        private fun periodLabel(period: StatsPeriod): String = when (period) {
            is StatsPeriod.CalendarYear -> period.year.toString()
            is StatsPeriod.TaxYear ->
                res.getString(R.string.pdf_period_tax_year, period.startYear, period.endYearTwoDigit)
            StatsPeriod.AllTime -> res.getString(R.string.pdf_period_all_time)
        }

        private fun confidenceLabel(confidence: StayConfidence): String = res.getString(
            when (confidence) {
                StayConfidence.VERIFIED -> R.string.pdf_conf_verified
                StayConfidence.HIGH -> R.string.pdf_conf_high
                StayConfidence.MEDIUM -> R.string.pdf_conf_medium
                StayConfidence.LOW -> R.string.pdf_conf_low
            },
        )

        fun drawHeader(data: PdfExportData) {
            canvas.drawText(res.getString(R.string.pdf_title), MARGIN, y, title)
            val generated = res.getString(
                R.string.pdf_generated,
                formatDateTime(data.generatedAt, data.timeZone),
            )
            val w = subtitle.measureText(generated)
            canvas.drawText(generated, PAGE_WIDTH - MARGIN - w, y, subtitle)
            y += 8
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rule)
            y += LINE_HEIGHT
        }

        fun drawSummary(data: PdfExportData) {
            canvas.drawText(res.getString(R.string.pdf_section_summary), MARGIN, y, section)
            y += LINE_HEIGHT
            listOf(
                res.getString(R.string.pdf_summary_stays, data.stays.size),
                res.getString(R.string.pdf_summary_period, periodLabel(data.period)),
                if (data.schengenApplies) {
                    res.getString(R.string.pdf_summary_schengen, data.schengenDays)
                } else {
                    res.getString(R.string.pdf_summary_schengen_na)
                },
            ).forEach { line ->
                canvas.drawText(line, MARGIN, y, body)
                y += LINE_HEIGHT
            }
            for (line in integrityLines(data.integrityChain, res)) {
                canvas.drawText(line, MARGIN, y, body)
                y += LINE_HEIGHT
            }
            y += 6
        }

        fun drawCountryBreakdown(data: PdfExportData) {
            canvas.drawText(
                res.getString(R.string.pdf_section_days_by_country, periodLabel(data.period)),
                MARGIN, y, section,
            )
            y += LINE_HEIGHT
            val entries = data.daysByCountry.entries.sortedByDescending { it.value }
            if (entries.isEmpty()) {
                canvas.drawText(res.getString(R.string.pdf_no_stays_window), MARGIN, y, body)
                y += LINE_HEIGHT
            } else {
                for ((code, days) in entries) {
                    val line = res.getQuantityString(
                        R.plurals.pdf_country_days,
                        days,
                        code,
                        CountryCatalog.nameFor(code),
                        days,
                    )
                    canvas.drawText(line, MARGIN, y, body)
                    y += LINE_HEIGHT
                }
            }
            y += 8
        }

        fun drawCrossingsLog(data: PdfExportData) {
            // Plan 7's "first thing the auditor wants" view: chronological
            // entries and exits with date(s), origin, destination, and source.
            canvas.drawText(
                res.getString(R.string.pdf_section_crossings, data.crossings.size),
                MARGIN, y, section,
            )
            y += LINE_HEIGHT
            if (data.crossings.isEmpty()) {
                canvas.drawText(res.getString(R.string.pdf_no_crossings), MARGIN, y, body)
                y += LINE_HEIGHT
                y += 8
                return
            }
            drawCrossingsHeader()
            for (crossing in data.crossings.sortedBy { it.departureAt }) {
                ensureSpaceFor(ROW_HEIGHT)
                drawCrossingRow(crossing, data.timeZone)
            }
            y += 8
        }

        private fun drawCrossingsHeader() {
            canvas.drawText(res.getString(R.string.pdf_col_dates), MARGIN, y, headerCell)
            canvas.drawText(res.getString(R.string.pdf_col_from), COL_CROSS_FROM_X, y, headerCell)
            canvas.drawText(res.getString(R.string.pdf_col_to), COL_CROSS_TO_X, y, headerCell)
            canvas.drawText(res.getString(R.string.pdf_col_source), COL_CROSS_SOURCE_X, y, headerCell)
            y += 4
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rule)
            y += LINE_HEIGHT
        }

        private fun drawCrossingRow(crossing: BorderCrossing, tz: TimeZone) {
            val dateLabel = crossing.dateLabel(tz)
            val from = crossing.fromCountryCode?.let {
                "$it ${CountryCatalog.nameFor(it)}"
            } ?: "—"
            val to = crossing.toCountryCode?.let {
                "$it ${CountryCatalog.nameFor(it)}"
            } ?: res.getString(R.string.pdf_crossing_exit)
            canvas.drawText(dateLabel, MARGIN, y, body)
            canvas.drawText(from, COL_CROSS_FROM_X, y, body)
            canvas.drawText(to, COL_CROSS_TO_X, y, body)
            canvas.drawText(crossing.source.name.lowercase(), COL_CROSS_SOURCE_X, y, body)
            y += ROW_HEIGHT
        }

        fun drawStaysTable(data: PdfExportData) {
            canvas.drawText(res.getString(R.string.pdf_section_all_stays), MARGIN, y, section)
            y += LINE_HEIGHT
            drawTableHeader()
            for (stay in data.stays.sortedBy { it.entryAt }) {
                ensureSpaceFor(ROW_HEIGHT)
                drawStayRow(stay, data.timeZone, data.generatedAt)
            }
        }

        fun finishPage() {
            drawFooter()
            pdf.finishPage(page)
        }

        private fun drawTableHeader() {
            canvas.drawText(res.getString(R.string.pdf_col_country), COL_COUNTRY_X, y, headerCell)
            canvas.drawText(res.getString(R.string.pdf_col_entry), COL_ENTRY_X, y, headerCell)
            canvas.drawText(res.getString(R.string.pdf_col_exit), COL_EXIT_X, y, headerCell)
            canvas.drawText(res.getString(R.string.pdf_col_days), COL_DAYS_X, y, headerCell)
            canvas.drawText(res.getString(R.string.pdf_col_conf), COL_CONF_X, y, headerCell)
            canvas.drawText(res.getString(R.string.pdf_col_source), COL_SOURCE_X, y, headerCell)
            y += 4
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rule)
            y += LINE_HEIGHT
        }

        private fun drawStayRow(stay: CountryStay, tz: TimeZone, now: Instant) {
            val entryLocal = stay.entryAt.toLocalDateTime(tz)
            val exitLocal = stay.exitAt?.toLocalDateTime(tz)
            val effectiveExit = exitLocal ?: now.toLocalDateTime(tz)
            val days = entryLocal.date.daysUntil(effectiveExit.date) + 1
            canvas.drawText(
                "${stay.countryCode}  ${CountryCatalog.nameFor(stay.countryCode)}",
                COL_COUNTRY_X, y, body,
            )
            canvas.drawText(entryLocal.date.toString(), COL_ENTRY_X, y, body)
            canvas.drawText(exitLocal?.date?.toString() ?: "—", COL_EXIT_X, y, body)
            canvas.drawText(days.toString(), COL_DAYS_X, y, body)
            canvas.drawText(confidenceLabel(stay.confidence), COL_CONF_X, y, body)
            canvas.drawText(stay.source.name.lowercase(), COL_SOURCE_X, y, body)
            y += ROW_HEIGHT
        }

        private fun ensureSpaceFor(needed: Float) {
            if (y + needed <= PAGE_HEIGHT - MARGIN - FOOTER_RESERVE) return
            finishPage()
            pageNumber++
            page = pdf.startPage(pageInfo(pageNumber))
            canvas = page.canvas
            y = MARGIN + LINE_HEIGHT
            drawTableHeader()
        }

        private fun drawFooter() {
            val text = res.getString(R.string.pdf_footer, pageNumber)
            canvas.drawText(text, MARGIN, PAGE_HEIGHT - MARGIN + 14, footer)
        }

        private fun paint(textSize: Float, bold: Boolean = false, color: Int = Color.BLACK): Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.textSize = textSize
                this.color = color
                if (bold) typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

        private fun pageInfo(number: Int): PdfDocument.PageInfo =
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, number).create()

        private fun formatDateTime(instant: Instant, tz: TimeZone): String {
            val dt: LocalDateTime = instant.toLocalDateTime(tz)
            val date = dt.date.toString()
            val h = dt.hour.toString().padStart(2, '0')
            val m = dt.minute.toString().padStart(2, '0')
            return "$date $h:$m"
        }
    }

    internal fun integrityLines(verification: ChainVerification, res: Resources): List<String> =
        when (verification) {
            is ChainVerification.Empty -> listOf(res.getString(R.string.pdf_integrity_empty))
            is ChainVerification.Segments -> {
                val shown = verification.segments.take(MAX_INTEGRITY_LINES).map { integrityLine(it, res) }
                val omitted = verification.segments.size - shown.size
                if (omitted == 0) {
                    shown
                } else {
                    shown + res.getQuantityString(R.plurals.pdf_integrity_more, omitted, omitted)
                }
            }
        }

    private fun integrityLine(segment: ChainSegment, res: Resources): String = when (segment) {
        is ChainSegment.Verified -> {
            val head = segment.headHash.take(16)
            if (segment.fromDay == segment.toDay) {
                res.getString(R.string.pdf_integrity_verified_day, segment.fromDay.toString(), head)
            } else {
                res.getString(
                    R.string.pdf_integrity_verified_range,
                    segment.fromDay.toString(),
                    segment.toDay.toString(),
                    head,
                )
            }
        }
        is ChainSegment.Broken -> {
            if (segment.fromDay == segment.toDay) {
                res.getString(R.string.pdf_integrity_broken_day, segment.fromDay.toString())
            } else {
                res.getString(
                    R.string.pdf_integrity_broken_range,
                    segment.fromDay.toString(),
                    segment.toDay.toString(),
                )
            }
        }
    }
}
