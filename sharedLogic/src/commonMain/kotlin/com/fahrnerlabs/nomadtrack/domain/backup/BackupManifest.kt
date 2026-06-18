package com.fahrnerlabs.nomadtrack.domain.backup

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val BACKUP_FORMAT_VERSION = 3

@Serializable
data class BackupManifest(
    @SerialName("format_version") val formatVersion: Int = BACKUP_FORMAT_VERSION,
    @SerialName("exported_at") val exportedAtEpochMs: Long,
    val stays: List<BackupStay>,
    val evidence: List<BackupEvidence>,
    val pings: List<BackupPing>,
    val visas: List<BackupVisa> = emptyList(),
    @SerialName("visa_evidence") val visaEvidence: List<BackupVisaEvidence> = emptyList(),
    @SerialName("personal_documents")
    val personalDocuments: List<BackupPersonalDocument> = emptyList(),
    @SerialName("personal_document_evidence")
    val personalDocumentEvidence: List<BackupPersonalDocumentEvidence> = emptyList(),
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
    val source: String = "auto",
)

@Serializable
data class BackupEvidence(
    val id: Long,
    @SerialName("stay_id") val stayId: Long? = null,  // legacy field, restored as countryCode fallback
    val type: String,
    @SerialName("file_path") val filePath: String,
    @SerialName("created_at") val createdAtEpochMs: Long,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("geotag_country_code") val geotagCountryCode: String? = null,
    @SerialName("start_date_epoch_days") val startDateEpochDays: Long? = null,
    @SerialName("end_date_epoch_days") val endDateEpochDays: Long? = null,
    @SerialName("country_code") val countryCode: String? = null,
    @SerialName("crossing_id") val crossingId: Long? = null,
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
    @SerialName("is_mock") val isMock: Boolean = false,
)

@Serializable
data class BackupVisa(
    val id: Long,
    @SerialName("country_code") val countryCode: String,
    val type: String,
    val scope: String,
    @SerialName("document_number") val documentNumber: String?,
    @SerialName("issued_at") val issuedAtEpochMs: Long?,
    @SerialName("valid_from") val validFromEpochMs: Long,
    @SerialName("valid_until") val validUntilEpochMs: Long,
    @SerialName("max_stay_days") val maxStayDays: Int?,
    @SerialName("multi_entry") val multiEntry: Boolean,
    val notes: String?,
    @SerialName("created_at") val createdAtEpochMs: Long,
)

@Serializable
data class BackupVisaEvidence(
    val id: Long,
    @SerialName("visa_id") val visaId: Long,
    val type: String,
    @SerialName("file_path") val filePath: String,
    @SerialName("created_at") val createdAtEpochMs: Long,
)

@Serializable
data class BackupPersonalDocument(
    val id: Long,
    val type: String,
    @SerialName("country_code") val countryCode: String,
    @SerialName("document_number") val documentNumber: String?,
    @SerialName("full_name") val fullName: String?,
    val nationality: String?,
    @SerialName("issued_at") val issuedAtEpochMs: Long?,
    @SerialName("valid_until") val validUntilEpochMs: Long?,
    val notes: String?,
    @SerialName("created_at") val createdAtEpochMs: Long,
)

@Serializable
data class BackupPersonalDocumentEvidence(
    val id: Long,
    @SerialName("document_id") val documentId: Long,
    val type: String,
    @SerialName("file_path") val filePath: String,
    @SerialName("created_at") val createdAtEpochMs: Long,
)
