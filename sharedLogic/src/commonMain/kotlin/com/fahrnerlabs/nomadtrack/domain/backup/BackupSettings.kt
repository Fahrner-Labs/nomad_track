package com.fahrnerlabs.nomadtrack.domain.backup

import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.domain.usecase.WarningLeadKind
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

internal const val BACKUP_SETTINGS_FORMAT_VERSION = 9

private val AUTO_BACKUP_INTERVAL_DAYS_RANGE = 1..90
private val SUPPORTED_APP_LANGUAGES = PdfExportLanguage.entries.map { it.languageTag }.toSet()

/**
 * Portable user settings carried in a format-9 backup. Device-bound state
 * (auto-backup folder URI, app lock, notification channels, permissions and
 * onboarding completion) is deliberately absent.
 */
@Serializable(with = BackupSettingsSerializer::class)
data class BackupSettings(
    val appLanguage: String? = null,
    val pdfExportLanguage: String? = null,
    val warningSchengenDays: Int? = null,
    val warningTaxDays: Int? = null,
    val warningStayPermissionPercent: Int? = null,
    val warningPassportDays: Int? = null,
    val warningResidencePermitDays: Int? = null,
    val warningOtherDocumentDays: Int? = null,
    val documentRemindersEnabled: Boolean? = null,
    val visaRemindersEnabled: Boolean? = null,
    val tripVisaRemindersEnabled: Boolean? = null,
    val limitRemindersEnabled: Boolean? = null,
    val autoBackupEnabled: Boolean? = null,
    val autoBackupIntervalDays: Int? = null,
    val trackingEnabled: Boolean? = null,
)

interface BackupSettingsTarget {
    fun setAppLanguage(languageTag: String)
    fun setPdfExportLanguage(language: PdfExportLanguage)
    fun setWarningLead(kind: WarningLeadKind, value: Int)
    fun setDocumentRemindersEnabled(enabled: Boolean)
    fun setVisaRemindersEnabled(enabled: Boolean)
    fun setTripVisaRemindersEnabled(enabled: Boolean)
    fun setLimitRemindersEnabled(enabled: Boolean)
    fun setAutoBackupEnabled(enabled: Boolean)
    fun setAutoBackupIntervalDays(days: Int)
    fun setTrackingEnabled(enabled: Boolean)
}

interface BackupSettingsStore : BackupSettingsTarget {
    fun snapshot(): BackupSettings
}

fun BackupManifest.applySettingsTo(target: BackupSettingsTarget?) {
    if (formatVersion >= BACKUP_SETTINGS_FORMAT_VERSION) {
        settings?.applyTo(target)
    }
}

fun BackupSettings.applyTo(target: BackupSettingsTarget?) {
    if (target == null) return
    appLanguage?.let { tag ->
        if (tag.substringBefore('-').lowercase() in SUPPORTED_APP_LANGUAGES) {
            target.setAppLanguage(tag)
        }
    }
    pdfExportLanguage?.let { tag ->
        PdfExportLanguage.entries.firstOrNull { it.languageTag == tag }?.let(target::setPdfExportLanguage)
    }
    warningSchengenDays?.let { applyWarningLead(target, WarningLeadKind.SCHENGEN, it) }
    warningTaxDays?.let { applyWarningLead(target, WarningLeadKind.TAX, it) }
    warningStayPermissionPercent?.let { applyWarningLead(target, WarningLeadKind.STAY_PERMISSION, it) }
    warningPassportDays?.let { applyWarningLead(target, WarningLeadKind.PASSPORT, it) }
    warningResidencePermitDays?.let { applyWarningLead(target, WarningLeadKind.RESIDENCE_PERMIT, it) }
    warningOtherDocumentDays?.let { applyWarningLead(target, WarningLeadKind.OTHER_DOCUMENT, it) }
    documentRemindersEnabled?.let(target::setDocumentRemindersEnabled)
    visaRemindersEnabled?.let(target::setVisaRemindersEnabled)
    tripVisaRemindersEnabled?.let(target::setTripVisaRemindersEnabled)
    limitRemindersEnabled?.let(target::setLimitRemindersEnabled)
    autoBackupEnabled?.let(target::setAutoBackupEnabled)
    autoBackupIntervalDays?.let { days ->
        if (days in AUTO_BACKUP_INTERVAL_DAYS_RANGE) target.setAutoBackupIntervalDays(days)
    }
    trackingEnabled?.let(target::setTrackingEnabled)
}

private fun applyWarningLead(target: BackupSettingsTarget, kind: WarningLeadKind, value: Int) {
    if (value in kind.range) target.setWarningLead(kind, value)
}

object BackupSettingsSerializer : KSerializer<BackupSettings> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("BackupSettings")

    override fun serialize(encoder: Encoder, value: BackupSettings) {
        val jsonEncoder = encoder as? JsonEncoder
            ?: error("BackupSettings is only serialized as JSON")
        val obj = buildJsonObject {
            value.appLanguage?.let { put("app_language", JsonPrimitive(it)) }
            value.pdfExportLanguage?.let { put("pdf_export_language", JsonPrimitive(it)) }
            value.warningSchengenDays?.let { put("warning_schengen_days", JsonPrimitive(it)) }
            value.warningTaxDays?.let { put("warning_tax_days", JsonPrimitive(it)) }
            value.warningStayPermissionPercent?.let { put("warning_stay_permission_percent", JsonPrimitive(it)) }
            value.warningPassportDays?.let { put("warning_passport_days", JsonPrimitive(it)) }
            value.warningResidencePermitDays?.let { put("warning_residence_permit_days", JsonPrimitive(it)) }
            value.warningOtherDocumentDays?.let { put("warning_other_document_days", JsonPrimitive(it)) }
            value.documentRemindersEnabled?.let { put("document_reminders_enabled", JsonPrimitive(it)) }
            value.visaRemindersEnabled?.let { put("visa_reminders_enabled", JsonPrimitive(it)) }
            value.tripVisaRemindersEnabled?.let { put("trip_visa_reminders_enabled", JsonPrimitive(it)) }
            value.limitRemindersEnabled?.let { put("limit_reminders_enabled", JsonPrimitive(it)) }
            value.autoBackupEnabled?.let { put("auto_backup_enabled", JsonPrimitive(it)) }
            value.autoBackupIntervalDays?.let { put("auto_backup_interval_days", JsonPrimitive(it)) }
            value.trackingEnabled?.let { put("tracking_enabled", JsonPrimitive(it)) }
        }
        jsonEncoder.encodeJsonElement(obj)
    }

    override fun deserialize(decoder: Decoder): BackupSettings {
        val jsonDecoder = decoder as? JsonDecoder
            ?: error("BackupSettings is only deserialized from JSON")
        val obj = jsonDecoder.decodeJsonElement() as? JsonObject ?: return BackupSettings()
        return BackupSettings(
            appLanguage = obj.stringOrNull("app_language"),
            pdfExportLanguage = obj.stringOrNull("pdf_export_language"),
            warningSchengenDays = obj.intOrNull("warning_schengen_days"),
            warningTaxDays = obj.intOrNull("warning_tax_days"),
            warningStayPermissionPercent = obj.intOrNull("warning_stay_permission_percent"),
            warningPassportDays = obj.intOrNull("warning_passport_days"),
            warningResidencePermitDays = obj.intOrNull("warning_residence_permit_days"),
            warningOtherDocumentDays = obj.intOrNull("warning_other_document_days"),
            documentRemindersEnabled = obj.booleanOrNull("document_reminders_enabled"),
            visaRemindersEnabled = obj.booleanOrNull("visa_reminders_enabled"),
            tripVisaRemindersEnabled = obj.booleanOrNull("trip_visa_reminders_enabled"),
            limitRemindersEnabled = obj.booleanOrNull("limit_reminders_enabled"),
            autoBackupEnabled = obj.booleanOrNull("auto_backup_enabled"),
            autoBackupIntervalDays = obj.intOrNull("auto_backup_interval_days"),
            trackingEnabled = obj.booleanOrNull("tracking_enabled"),
        )
    }
}

private fun JsonObject.stringOrNull(key: String): String? {
    val primitive = this[key] as? JsonPrimitive ?: return null
    if (primitive is JsonNull || !primitive.isString) return null
    return primitive.content
}

private fun JsonObject.intOrNull(key: String): Int? {
    val primitive = this[key] as? JsonPrimitive ?: return null
    if (primitive is JsonNull || primitive.isString) return null
    return primitive.content.toIntOrNull()
}

private fun JsonObject.booleanOrNull(key: String): Boolean? {
    val primitive = this[key] as? JsonPrimitive ?: return null
    if (primitive is JsonNull || primitive.isString) return null
    return when (primitive.content) {
        "true" -> true
        "false" -> false
        else -> null
    }
}
