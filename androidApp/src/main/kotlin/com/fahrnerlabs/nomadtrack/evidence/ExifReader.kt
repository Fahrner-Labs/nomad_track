package com.fahrnerlabs.nomadtrack.evidence

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pulls a GPS fix out of a photo's EXIF metadata, if present. Returns null when
 * the photo has no EXIF GPS block or the URI can't be opened (rare with photos
 * picked via the platform Photo Picker, but defensible).
 *
 * Used by [com.fahrnerlabs.nomadtrack.viewmodel.StayDetailViewModel] to attach a
 * resolved country code to PHOTO evidence at insert time — the day-confidence
 * scorer then boosts photos whose geotag matches the stay's country.
 */
class ExifReader(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun readLatLng(uri: Uri): Pair<Double, Double>? = withContext(ioDispatcher) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val coords = FloatArray(2)
                if (exif.getLatLong(coords)) coords[0].toDouble() to coords[1].toDouble() else null
            }
        }.getOrNull()
    }
}
