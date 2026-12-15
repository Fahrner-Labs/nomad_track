package com.fahrnerlabs.nomadtrack.domain.backup

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// v4: border_crossings — the source-of-truth table stays derive from — are now
// serialized and restored directly; the stays section is still written for
// readability but ignored on restore of v4+ manifests. Crossing-attached
// evidence keeps its anchor through an id remap. Also fixes stay notes, which
// live on entry crossings and were silently dropped by the rebuild path.
// v5: pings and crossings carry the capture-time IANA zone id (review §1.10).
// v6: the ping integrity chain (plan 8) travels with the data it seals.
// v7: planned (future) trips + their evidence (plan 9). Forward-looking only —
// they never affect the historical counters; they ride along so a plan survives
// a device move.
// v8: crossings carry the previous entry/exit instants of an edited stay.
// v9: portable user settings (warning leads, reminder switches, auto-backup
// schedule, languages, tracking choice) travel in an optional settings block.
// Device-bound state (auto-backup folder, app lock, notification channels,
// permissions, onboarding completion) is deliberately left out.
const val BACKUP_FORMAT_VERSION = 9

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
    @SerialName("border_crossings")
    val crossings: List<BackupCrossing> = emptyList(),
    @SerialName("ping_chain")
    val pingChain: List<BackupSealedDay> = emptyList(),
    @SerialName("planned_trips")
    val plannedTrips: List<BackupPlannedTrip> = emptyList(),
    @SerialName("planned_trip_evidence")
    val plannedTripEvidence: List<BackupPlannedTripEvidence> = emptyList(),
    val settings: BackupSettings? = null,
)

@Serializable
data class BackupPlannedTrip(
    val id: Long,
    @SerialName("country_code") val countryCode: String,
    @SerialName("start_date_epoch_days") val startDateEpochDays: Long,
    @SerialName("end_date_epoch_days") val endDateEpochDays: Long,
    val status: String,
    val notes: String?,
    @SerialName("created_at") val createdAtEpochMs: Long,
)

@Serializable
data class BackupPlannedTripEvidence(
    val id: Long,
    @SerialName("planned_trip_id") val plannedTripId: Long,
    val type: String,
    @SerialName("file_path") val filePath: String,
    @SerialName("created_at") val createdAtEpochMs: Long,
)

@Serializable
data class BackupSealedDay(
    @SerialName("day_epoch") val dayEpoch: Long,
    val digest: String,
    @SerialName("prev_hash") val prevHash: String,
    @SerialName("chain_hash") val chainHash: String,
    @SerialName("ping_count") val pingCount: Int,
    @SerialName("sealed_at") val sealedAtEpochMs: Long,
)

@Serializable
data class BackupCrossing(
    val id: Long,
    @SerialName("departure_at") val departureAtEpochMs: Long,
    @SerialName("arrival_at") val arrivalAtEpochMs: Long,
    @SerialName("from_country_code") val fromCountryCode: String?,
    @SerialName("to_country_code") val toCountryCode: String?,
    val notes: String?,
    val source: String,
    @SerialName("created_at") val createdAtEpochMs: Long,
    val tz: String? = null,
    @SerialName("previous_entry_at") val previousEntryAtEpochMs: Long? = null,
    @SerialName("previous_exit_at") val previousExitAtEpochMs: Long? = null,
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
    val tz: String? = null,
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
