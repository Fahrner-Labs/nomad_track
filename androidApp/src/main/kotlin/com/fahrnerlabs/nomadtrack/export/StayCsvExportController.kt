package com.fahrnerlabs.nomadtrack.export

import android.content.ContentResolver
import android.net.Uri
import com.fahrnerlabs.nomadtrack.domain.export.StayCsvExporter
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class StayCsvExportController(
    private val stayRepository: CountryStayRepository,
    private val contentResolver: ContentResolver,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun export(uri: Uri): Result<Int> = withContext(ioDispatcher) {
        runCatching {
            val stays = stayRepository.observeAll().first()
            val stream = contentResolver.openOutputStream(uri)
                ?: error("Could not open output stream for $uri")
            stream.bufferedWriter().use { writer ->
                StayCsvExporter.write(stays, writer)
            }
            stays.size
        }
    }
}
