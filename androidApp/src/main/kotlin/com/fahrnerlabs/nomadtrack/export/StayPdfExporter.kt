package com.fahrnerlabs.nomadtrack.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.dateLabel
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import kotlinx.datetime.LocalDate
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

    fun write(data: PdfExportData, output: OutputStream) {
        val pdf = PdfDocument()
        try {
            val ctx = DrawCtx(pdf)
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

    private class DrawCtx(private val pdf: PdfDocument) {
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

        fun drawHeader(data: PdfExportData) {
            canvas.drawText("NomadTrack — Country stay overview", MARGIN, y, title)
            val generated = "Generated ${formatDateTime(data.generatedAt, data.timeZone)}"
            val w = subtitle.measureText(generated)
            canvas.drawText(generated, PAGE_WIDTH - MARGIN - w, y, subtitle)
            y += 8
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rule)
            y += LINE_HEIGHT
        }

        fun drawSummary(data: PdfExportData) {
            canvas.drawText("Summary", MARGIN, y, section)
            y += LINE_HEIGHT
            listOf(
                "Recorded stays: ${data.stays.size}",
                "Reporting year: ${data.periodLabel}",
                if (data.schengenApplies) {
                    "Schengen (rolling 180 days): ${data.schengenDays} / 90 days"
                } else {
                    "Schengen 90/180: not applicable (EU/EEA/CH citizen)"
                },
            ).forEach { line ->
                canvas.drawText(line, MARGIN, y, body)
                y += LINE_HEIGHT
            }
            data.integrityLine?.let { line ->
                canvas.drawText(line, MARGIN, y, body)
                y += LINE_HEIGHT
            }
            y += 6
        }

        fun drawCountryBreakdown(data: PdfExportData) {
            canvas.drawText("Days by country (${data.periodLabel})", MARGIN, y, section)
            y += LINE_HEIGHT
            val entries = data.daysByCountry.entries.sortedByDescending { it.value }
            if (entries.isEmpty()) {
                canvas.drawText("No stays in window.", MARGIN, y, body)
                y += LINE_HEIGHT
            } else {
                for ((code, days) in entries) {
                    canvas.drawText("$code  ${CountryCatalog.nameFor(code)} — $days days", MARGIN, y, body)
                    y += LINE_HEIGHT
                }
            }
            y += 8
        }

        fun drawCrossingsLog(data: PdfExportData) {
            // Plan 7's "first thing the auditor wants" view: chronological
            // entries and exits with date(s), origin, destination, and source.
            // Long-haul crossings show both departure and arrival dates side
            // by side so transit days are explicit.
            canvas.drawText("Border crossings log (${data.crossings.size})", MARGIN, y, section)
            y += LINE_HEIGHT
            if (data.crossings.isEmpty()) {
                canvas.drawText("No crossings recorded yet.", MARGIN, y, body)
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
            canvas.drawText("Date(s)", MARGIN, y, headerCell)
            canvas.drawText("From", COL_CROSS_FROM_X, y, headerCell)
            canvas.drawText("To", COL_CROSS_TO_X, y, headerCell)
            canvas.drawText("Source", COL_CROSS_SOURCE_X, y, headerCell)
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
            } ?: "(exit)"
            canvas.drawText(dateLabel, MARGIN, y, body)
            canvas.drawText(from, COL_CROSS_FROM_X, y, body)
            canvas.drawText(to, COL_CROSS_TO_X, y, body)
            canvas.drawText(crossing.source.name.lowercase(), COL_CROSS_SOURCE_X, y, body)
            y += ROW_HEIGHT
        }

        fun drawStaysTable(data: PdfExportData) {
            canvas.drawText("All stays", MARGIN, y, section)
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
            canvas.drawText("Country", COL_COUNTRY_X, y, headerCell)
            canvas.drawText("Entry", COL_ENTRY_X, y, headerCell)
            canvas.drawText("Exit", COL_EXIT_X, y, headerCell)
            canvas.drawText("Days", COL_DAYS_X, y, headerCell)
            canvas.drawText("Conf.", COL_CONF_X, y, headerCell)
            canvas.drawText("Source", COL_SOURCE_X, y, headerCell)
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
            canvas.drawText(stay.confidence.name, COL_CONF_X, y, body)
            canvas.drawText(stay.source.name, COL_SOURCE_X, y, body)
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
            val text = "NomadTrack export · Page $pageNumber"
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
}
