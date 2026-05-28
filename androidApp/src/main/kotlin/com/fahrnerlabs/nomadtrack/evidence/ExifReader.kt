package com.fahrnerlabs.nomadtrack.evidence

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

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

    private fun ExifInterface.readCaptureDate(): LocalDate? {
        // dateTimeOriginal is the moment the shutter fired (timezone-naive,
        // wall-clock string like "2026:04:12 14:32:01"). The androidx
        // ExifInterface exposes a parsed UTC millis fallback via dateTime, but
        // for our purposes the *local* calendar date is what the user means
        // when they say "the day I took this photo".
        val captureMillis = dateTimeOriginal ?: dateTime ?: return null
        return runCatching {
            Instant.fromEpochMilliseconds(captureMillis)
                .toLocalDateTime(TimeZone.currentSystemDefault())
                .date
        }.getOrNull()
    }
}

data class ExifInfo(
    val latLng: Pair<Double, Double>? = null,
    val captureDate: LocalDate? = null,
) {
    companion object {
        val EMPTY = ExifInfo()
    }
}
