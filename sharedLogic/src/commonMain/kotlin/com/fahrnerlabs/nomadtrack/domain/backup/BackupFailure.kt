package com.fahrnerlabs.nomadtrack.domain.backup

sealed interface BackupFailure {
    val technicalDetail: String?

    data class UnreadableFile(override val technicalDetail: String? = null) : BackupFailure
    data class EmptyFile(override val technicalDetail: String? = null) : BackupFailure
    data class NotAnArchive(override val technicalDetail: String? = null) : BackupFailure
    data class MissingManifest(override val technicalDetail: String? = null) : BackupFailure
    data class InvalidManifest(override val technicalDetail: String? = null) : BackupFailure
    data class UnsupportedFormat(
        val version: Int,
        val supportedVersion: Int,
        override val technicalDetail: String? = null,
    ) : BackupFailure
    data class RestoreFailed(override val technicalDetail: String? = null) : BackupFailure
    data class Unknown(override val technicalDetail: String? = null) : BackupFailure
}
