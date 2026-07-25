package com.fahrnerlabs.nomadtrack.export

import android.content.ContentResolver
import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import com.fahrnerlabs.nomadtrack.domain.model.isSchengenExempt
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import kotlinx.datetime.LocalDate
import com.fahrnerlabs.nomadtrack.domain.repository.PingChainRepository
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.computePeriodStats
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import java.util.Locale
import kotlin.time.Clock

class StayPdfExportController(
    private val context: Context,
    private val stayRepository: CountryStayRepository,
    private val crossingsRepository: BorderCrossingRepository,
    private val chainRepository: PingChainRepository,
    private val observeCitizenships: ObserveCitizenships,
    private val contentResolver: ContentResolver,
    private val userPreferences: UserPreferences,
    private val clock: Clock = Clock.System,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun export(
        uri: Uri,
        language: PdfExportLanguage = PdfExportLanguage.ENGLISH,
    ): Result<Int> = withContext(ioDispatcher) {
        runCatching {
            val stays = stayRepository.observeAll().first()
            val crossings = crossingsRepository.observeAll().first()
            // Plan 8: the printed report binds to the chain state at export
            // time — an auditor holding the PDF and the device can verify.
            val sealed = chainRepository.lastSealed()
            val tz = TimeZone.currentSystemDefault()
            val now = clock.now()
            val startMonth = userPreferences.taxYearStartMonth.value
            // Same assembly the Stats screen uses — the exported report can
            // never disagree with the numbers on screen.
            val periodStats = computePeriodStats(
                stays = stays,
                taxYearStartMonth = startMonth,
                now = now,
                todayZone = tz,
            )
            val data = PdfExportData(
                stays = stays,
                crossings = crossings,
                schengenDays = periodStats.schengenDays,
                daysByCountry = periodStats.daysByCountry,
                period = periodStats.period,
                generatedAt = now,
                integritySealedThrough = sealed?.let { LocalDate.fromEpochDays(it.dayEpoch.toInt()) },
                integrityHead = sealed?.chainHash?.take(16),
                schengenApplies = !isSchengenExempt(observeCitizenships.current()),
                timeZone = tz,
            )
            val stream = contentResolver.openOutputStream(uri)
                ?: error("Could not open output stream for $uri")
            stream.use { StayPdfExporter.write(data, it, localizedResources(language)) }
            stays.size
        }
    }

    /**
     * A resource handle forced to the chosen export language, regardless of
     * the device/app locale — so the report renders in that one language.
     */
    private fun localizedResources(language: PdfExportLanguage) =
        context.createConfigurationContext(
            Configuration(context.resources.configuration).apply {
                setLocale(Locale.forLanguageTag(language.languageTag))
            },
        ).resources
}
