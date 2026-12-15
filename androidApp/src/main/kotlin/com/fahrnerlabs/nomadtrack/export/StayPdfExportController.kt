package com.fahrnerlabs.nomadtrack.export

import android.content.ContentResolver
import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.model.isSchengenExempt
import com.fahrnerlabs.nomadtrack.domain.usecase.computePeriodStats
import com.fahrnerlabs.nomadtrack.domain.usecase.withCalculatedConfidence
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import java.util.Locale
import kotlin.time.Clock

class StayPdfExportController(
    private val context: Context,
    private val sources: PdfExportDataSources,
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
            val now = clock.now()
            // Derivation writes LOW on every stay (it has no pings/evidence);
            // recompute before printing so the table shows Stay Confidence.
            val stays = sources.stayRepository.observeAll().first()
                .withCalculatedConfidence(
                    pings = sources.pingRepository.getAll(),
                    evidence = sources.evidenceRepository.getAll(),
                    now = now,
                )
            val crossings = sources.crossingsRepository.observeAll().first()
            // FAH-697: re-verify at export time so the report states per-range
            // facts, never more than ADR 0013's per-sealed-day claim.
            val integrity = sources.verifyPingChain()
            val tz = TimeZone.currentSystemDefault()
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
                integrityChain = integrity,
                schengenApplies = !isSchengenExempt(sources.observeCitizenships.current()),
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
