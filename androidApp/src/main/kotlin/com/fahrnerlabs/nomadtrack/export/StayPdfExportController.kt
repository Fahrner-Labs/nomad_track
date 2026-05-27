package com.fahrnerlabs.nomadtrack.export

import android.content.ContentResolver
import android.net.Uri
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateDaysInCountries
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateSchengenDays
import com.fahrnerlabs.nomadtrack.domain.usecase.calendarYearWindow
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class StayPdfExportController(
    private val stayRepository: CountryStayRepository,
    private val contentResolver: ContentResolver,
    private val clock: Clock = Clock.System,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun export(uri: Uri): Result<Int> = withContext(ioDispatcher) {
        runCatching {
            val stays = stayRepository.observeAll().first()
            val tz = TimeZone.currentSystemDefault()
            val now = clock.now()
            val today = now.toLocalDateTime(tz).date
            val data = PdfExportData(
                stays = stays,
                schengenDays = calculateSchengenDays(stays, today, tz, now),
                daysByCountry = calculateDaysInCountries(stays, calendarYearWindow(today.year), tz, now),
                year = today.year,
                generatedAt = now,
                timeZone = tz,
            )
            val stream = contentResolver.openOutputStream(uri)
                ?: error("Could not open output stream for $uri")
            stream.use { StayPdfExporter.write(data, it) }
            stays.size
        }
    }
}
