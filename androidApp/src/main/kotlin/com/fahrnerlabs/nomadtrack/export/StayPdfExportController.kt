package com.fahrnerlabs.nomadtrack.export

import android.content.ContentResolver
import android.net.Uri
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateDaysInCountries
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateSchengenDays
import com.fahrnerlabs.nomadtrack.domain.usecase.taxYearLabel
import com.fahrnerlabs.nomadtrack.domain.usecase.taxYearWindow
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class StayPdfExportController(
    private val stayRepository: CountryStayRepository,
    private val crossingsRepository: BorderCrossingRepository,
    private val contentResolver: ContentResolver,
    private val userPreferences: UserPreferences,
    private val clock: Clock = Clock.System,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun export(uri: Uri): Result<Int> = withContext(ioDispatcher) {
        runCatching {
            val stays = stayRepository.observeAll().first()
            val crossings = crossingsRepository.observeAll().first()
            val tz = TimeZone.currentSystemDefault()
            val now = clock.now()
            val today = now.toLocalDateTime(tz).date
            val startMonth = userPreferences.taxYearStartMonth.value
            val window = taxYearWindow(today, startMonth)
            val data = PdfExportData(
                stays = stays,
                crossings = crossings,
                schengenDays = calculateSchengenDays(stays, today, tz, now),
                daysByCountry = calculateDaysInCountries(stays, window, tz, now),
                periodLabel = taxYearLabel(window, startMonth),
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
