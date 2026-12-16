package com.fahrnerlabs.nomadtrack.screenshot

import com.fahrnerlabs.nomadtrack.domain.backup.BackupInspection
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainBreakReason
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainSegment
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainVerification
import com.fahrnerlabs.nomadtrack.ui.model.RestoreFailure
import com.fahrnerlabs.nomadtrack.ui.model.RestoreFailureKind
import com.fahrnerlabs.nomadtrack.ui.model.RestoreUiState
import com.fahrnerlabs.nomadtrack.ui.model.RestoredCounts
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** Fixed states for the restore-flow tests and Roborazzi goldens (FAH-690 mockup). */
object RestoreSampleData {
    const val fileName = "nomadtrack-backup-2026-12-15.zip"
    const val longFileName = "fa717-nomadtrack-backup-2026-12-15.zip"
    private val exportedAt = Instant.parse("2026-12-15T10:00:00Z")
    private val firstCrossingAt = Instant.parse("2026-09-19T00:00:00Z")
    private val lastCrossingAt = Instant.parse("2026-12-03T00:00:00Z")

    val brokenChain = ChainVerification.Segments(
        listOf(
            ChainSegment.Broken(
                fromDay = LocalDate(2026, 10, 14),
                toDay = LocalDate(2026, 10, 14),
                reason = ChainBreakReason.DATA,
            ),
            ChainSegment.Verified(
                fromDay = LocalDate(2026, 10, 15),
                toDay = LocalDate(2026, 10, 16),
                sealedDays = 2,
                headHash = "abcdef1234567890",
            ),
        ),
    )

    val defaultInspection = BackupInspection(
        formatVersion = 9,
        supported = true,
        exportedAt = exportedAt,
        crossings = 17,
        staysDerived = 12,
        pings = 0,
        evidenceRows = 0,
        evidenceFilesPresent = 0,
        evidenceFilesMissing = 0,
        visas = 0,
        personalDocuments = 2,
        plannedTrips = 1,
        chainDays = 0,
        settingsIncluded = true,
        chain = null,
        firstCrossingAt = firstCrossingAt,
        lastCrossingAt = lastCrossingAt,
        trackingEnabled = true,
    )

    val warningInspection = defaultInspection.copy(
        staysDerived = 31,
        crossings = 44,
        pings = 1204,
        evidenceRows = 9,
        evidenceFilesPresent = 7,
        evidenceFilesMissing = 2,
        visas = 2,
        personalDocuments = 3,
        plannedTrips = 2,
        chainDays = 3,
        chain = brokenChain,
    )

    val oldInspection = defaultInspection.copy(
        formatVersion = 8,
        settingsIncluded = false,
    )

    val checking = RestoreUiState.Checking(fileName)
    val summaryEmpty = RestoreUiState.Summary(
        fileName = fileName,
        inspection = defaultInspection,
        databaseNotEmpty = false,
    )
    val summaryReplaces = summaryEmpty.copy(databaseNotEmpty = true)
    val summaryLongName = summaryEmpty.copy(fileName = longFileName)
    val summaryWarning = RestoreUiState.Summary(
        fileName = fileName,
        inspection = warningInspection,
        databaseNotEmpty = false,
    )
    val summaryOldSettings = RestoreUiState.Summary(
        fileName = fileName,
        inspection = oldInspection,
        databaseNotEmpty = false,
    )
    val restoring = RestoreUiState.Restoring(fileName, defaultInspection)
    val done = RestoreUiState.Done(
        fileName = fileName,
        inspection = defaultInspection,
        counts = RestoredCounts(stays = 12, crossings = 17, documents = 2, trips = 1),
    )
    val doneOldSettings = done.copy(inspection = oldInspection)

    private fun failure(
        kind: RestoreFailureKind,
        technicalDetails: String?,
        backupFormatVersion: Int? = null,
        databaseNotEmpty: Boolean = false,
    ) = RestoreUiState.Failed(
        fileName = fileName,
        failure = RestoreFailure(
            kind = kind,
            technicalDetails = technicalDetails,
            backupFormatVersion = backupFormatVersion,
        ),
        databaseNotEmpty = databaseNotEmpty,
    )

    val storageFailure = failure(
        RestoreFailureKind.STORAGE,
        "java.io.IOException: No space left on device (ENOSPC)",
    )
    val accessFailure = failure(
        RestoreFailureKind.ACCESS,
        "java.io.FileNotFoundException: content://…/nomadtrack-backup-2026-12-15.zip: open failed: ENOENT",
    )
    val invalidFailure = failure(
        RestoreFailureKind.INVALID,
        "java.util.zip.ZipException: zip END header not found",
    )
    val emptyFileFailure = failure(
        RestoreFailureKind.EMPTY_FILE,
        "java.util.zip.ZipException: zip file is empty",
    )
    val newerFailure = failure(
        RestoreFailureKind.NEWER_FORMAT,
        "Format v99 is newer than this app understands (up to v9)",
        backupFormatVersion = 99,
    )
    val noDataFailure = failure(RestoreFailureKind.NO_DATA, technicalDetails = null)
    val unknownFailure = failure(
        RestoreFailureKind.UNKNOWN,
        "java.lang.IllegalStateException: stay 14 references unknown crossing 31",
    )

    val failureStates: List<Pair<String, RestoreUiState.Failed>> = listOf(
        "storage" to storageFailure,
        "access" to accessFailure,
        "invalid" to invalidFailure,
        "empty_file" to emptyFileFailure,
        "newer" to newerFailure,
        "no_data" to noDataFailure,
        "unknown" to unknownFailure,
    )
}
