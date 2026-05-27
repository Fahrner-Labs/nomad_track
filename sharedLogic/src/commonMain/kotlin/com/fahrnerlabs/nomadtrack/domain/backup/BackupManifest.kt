package com.fahrnerlabs.nomadtrack.domain.backup

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val BACKUP_FORMAT_VERSION = 1

@Serializable
data class BackupManifest(
    @SerialName("format_version") val formatVersion: Int = BACKUP_FORMAT_VERSION,
    @SerialName("exported_at") val exportedAtEpochMs: Long,
    val stays: List<BackupStay>,
    val evidence: List<BackupEvidence>,
    val pings: List<BackupPing>,
)

@Serializable
data class BackupStay(
    val id: Long,
    @SerialName("country_code") val countryCode: String,
    @SerialName("entry_at") val entryAtEpochMs: Long,
    @SerialName("exit_at") val exitAtEpochMs: Long?,
    @SerialName("entry_lat") val entryLat: Double?,
    @SerialName("entry_lng") val entryLng: Double?,
    @SerialName("exit_lat") val exitLat: Double?,
    @SerialName("exit_lng") val exitLng: Double?,
    val confidence: String,
    val notes: String?,
)

@Serializable
data class BackupEvidence(
    val id: Long,
    @SerialName("stay_id") val stayId: Long,
    val type: String,
    @SerialName("file_path") val filePath: String,
    @SerialName("created_at") val createdAtEpochMs: Long,
)

@Serializable
data class BackupPing(
    val id: Long,
    @SerialName("timestamp") val timestampEpochMs: Long,
    val latitude: Double,
    val longitude: Double,
    @SerialName("accuracy_meters") val accuracyMeters: Double?,
    @SerialName("country_code") val countryCode: String?,
    val source: String,
)
