package com.fahrnerlabs.nomadtrack.evidence

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.fahrnerlabs.nomadtrack.domain.model.parseExifCaptureDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/**
 * Pulls GPS + timestamp metadata out of a photo's EXIF block. Returns nulls
 * for the bits that aren't present — every field is optional. Used by
 * [com.fahrnerlabs.nomadtrack.viewmodel.StayDetailViewModel] and the share
 * receiver flow to attach a country (via ReverseGeocoder) and a sensible
 * default date to PHOTO evidence at insert time.
 */
class ExifReader(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun read(uri: Uri): ExifInfo = withContext(ioDispatcher) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                ExifInfo(
                    latLng = exif.readLatLng(),
                    captureDate = exif.readCaptureDate(),
                )
            }
        }.getOrNull() ?: ExifInfo.EMPTY
    }

    /** Backwards-compatible shorthand for callers that only need coords. */
    suspend fun readLatLng(uri: Uri): Pair<Double, Double>? = read(uri).latLng

    private fun ExifInterface.readLatLng(): Pair<Double, Double>? {
        val coords = FloatArray(2)
        return if (getLatLong(coords)) coords[0].toDouble() to coords[1].toDouble() else null
    }

    private fun ExifInterface.readCaptureDate(): LocalDate? =
        // Read the tags directly instead of the @RestrictedApi getters; the
        // timezone-naive wall-clock date is the day the user took the photo.
        parseExifCaptureDate(
            dateTimeOriginal = getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL),
            dateTime = getAttribute(ExifInterface.TAG_DATETIME),
        )
}

data class ExifInfo(
    val latLng: Pair<Double, Double>? = null,
    val captureDate: LocalDate? = null,
) {
    companion object {
        val EMPTY = ExifInfo()
    }
}
