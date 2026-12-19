package com.fahrnerlabs.nomadtrack.preferences

import android.content.Context
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.WarningLeadKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Instant

class AndroidUserPreferences(context: Context) : UserPreferences {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _homeCountryCode = MutableStateFlow(prefs.getString(KEY_HOME_COUNTRY, null))
    override val homeCountryCode: StateFlow<String?> = _homeCountryCode.asStateFlow()

    private val _taxYearStartMonth = MutableStateFlow(
        prefs.getInt(KEY_TAX_YEAR_START_MONTH, DEFAULT_TAX_YEAR_START_MONTH)
            .coerceIn(1, 12),
    )
    override val taxYearStartMonth: StateFlow<Int> = _taxYearStartMonth.asStateFlow()

    private val _useSimplifiedProjection = MutableStateFlow(
        prefs.getBoolean(KEY_SIMPLIFIED_PROJECTION, DEFAULT_USE_SIMPLIFIED),
    )
    override val useSimplifiedProjection: StateFlow<Boolean> = _useSimplifiedProjection.asStateFlow()

    private val _show183DayOnToday = MutableStateFlow(
        prefs.getBoolean(KEY_SHOW_183_ON_TODAY, true),
    )
    override val show183DayOnToday: StateFlow<Boolean> = _show183DayOnToday.asStateFlow()

    private val _showSchengenOnToday = MutableStateFlow(
        prefs.getBoolean(KEY_SHOW_SCHENGEN_ON_TODAY, true),
    )
    override val showSchengenOnToday: StateFlow<Boolean> = _showSchengenOnToday.asStateFlow()

    private val _lastBackupAt = MutableStateFlow(
        prefs.getLong(KEY_LAST_BACKUP_AT, 0L)
            .takeIf { it > 0L }
            ?.let(Instant::fromEpochMilliseconds),
    )
    override val lastBackupAt: StateFlow<Instant?> = _lastBackupAt.asStateFlow()

    private val _autoBackupEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, false),
    )
    override val autoBackupEnabled: StateFlow<Boolean> = _autoBackupEnabled.asStateFlow()

    private val _autoBackupIntervalDays = MutableStateFlow(
        prefs.getInt(KEY_AUTO_BACKUP_INTERVAL_DAYS, DEFAULT_AUTO_BACKUP_INTERVAL_DAYS)
            .coerceIn(1, 90),
    )
    override val autoBackupIntervalDays: StateFlow<Int> = _autoBackupIntervalDays.asStateFlow()

    private val _autoBackupFolderUri = MutableStateFlow(
        prefs.getString(KEY_AUTO_BACKUP_FOLDER_URI, null),
    )
    override val autoBackupFolderUri: StateFlow<String?> = _autoBackupFolderUri.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(
        prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false),
    )
    override val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    private val _verboseLogging = MutableStateFlow(
        prefs.getBoolean(KEY_VERBOSE_LOGGING, false),
    )
    override val verboseLogging: StateFlow<Boolean> = _verboseLogging.asStateFlow()

    private val _warningLeads = MutableStateFlow(
        StatusThresholds(
            schengenWarningDays = readWarningLead(KEY_WARNING_SCHENGEN_DAYS, WarningLeadKind.SCHENGEN),
            taxWarningDays = readWarningLead(KEY_WARNING_TAX_DAYS, WarningLeadKind.TAX),
            stayPermissionWarningPercent = readWarningLead(
                KEY_WARNING_STAY_PERMISSION_PERCENT,
                WarningLeadKind.STAY_PERMISSION,
            ),
            passportWarningDays = readWarningLead(KEY_WARNING_PASSPORT_DAYS, WarningLeadKind.PASSPORT),
            residencePermitWarningDays = readWarningLead(
                KEY_WARNING_RESIDENCE_PERMIT_DAYS,
                WarningLeadKind.RESIDENCE_PERMIT,
            ),
            otherDocumentWarningDays = readWarningLead(
                KEY_WARNING_OTHER_DOCUMENT_DAYS,
                WarningLeadKind.OTHER_DOCUMENT,
            ),
        ),
    )
    override val warningLeads: StateFlow<StatusThresholds> = _warningLeads.asStateFlow()

    private val _documentRemindersEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_DOCUMENT_REMINDERS_ENABLED, true),
    )
    override val documentRemindersEnabled: StateFlow<Boolean> = _documentRemindersEnabled.asStateFlow()

    private val _visaRemindersEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_VISA_REMINDERS_ENABLED, true),
    )
    override val visaRemindersEnabled: StateFlow<Boolean> = _visaRemindersEnabled.asStateFlow()

    private val _tripVisaRemindersEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_TRIP_VISA_REMINDERS_ENABLED, true),
    )
    override val tripVisaRemindersEnabled: StateFlow<Boolean> = _tripVisaRemindersEnabled.asStateFlow()

    private val _limitRemindersEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_LIMIT_REMINDERS_ENABLED, false),
    )
    override val limitRemindersEnabled: StateFlow<Boolean> = _limitRemindersEnabled.asStateFlow()

    private val _pdfExportLanguage = MutableStateFlow(
        PdfExportLanguage.entries.firstOrNull {
            it.languageTag == prefs.getString(KEY_PDF_EXPORT_LANGUAGE, null)
        } ?: PdfExportLanguage.ENGLISH,
    )
    override val pdfExportLanguage: StateFlow<PdfExportLanguage> = _pdfExportLanguage.asStateFlow()

    override fun setHomeCountryCode(code: String?) {
        prefs.edit().apply {
            if (code.isNullOrBlank()) remove(KEY_HOME_COUNTRY) else putString(KEY_HOME_COUNTRY, code)
        }.apply()
        _homeCountryCode.value = code?.takeUnless { it.isBlank() }
    }

    override fun setTaxYearStartMonth(month: Int) {
        val clamped = month.coerceIn(1, 12)
        prefs.edit().putInt(KEY_TAX_YEAR_START_MONTH, clamped).apply()
        _taxYearStartMonth.value = clamped
    }

    override fun setUseSimplifiedProjection(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SIMPLIFIED_PROJECTION, enabled).apply()
        _useSimplifiedProjection.value = enabled
    }

    override fun setShow183DayOnToday(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_183_ON_TODAY, enabled).apply()
        _show183DayOnToday.value = enabled
    }

    override fun setShowSchengenOnToday(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_SCHENGEN_ON_TODAY, enabled).apply()
        _showSchengenOnToday.value = enabled
    }

    override fun setLastBackupAt(instant: Instant?) {
        val ms = instant?.toEpochMilliseconds() ?: 0L
        prefs.edit().apply {
            if (ms <= 0L) remove(KEY_LAST_BACKUP_AT) else putLong(KEY_LAST_BACKUP_AT, ms)
        }.apply()
        _lastBackupAt.value = instant
    }

    override fun setAutoBackupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_BACKUP_ENABLED, enabled).apply()
        _autoBackupEnabled.value = enabled
    }

    override fun setAutoBackupIntervalDays(days: Int) {
        val clamped = days.coerceIn(1, 90)
        prefs.edit().putInt(KEY_AUTO_BACKUP_INTERVAL_DAYS, clamped).apply()
        _autoBackupIntervalDays.value = clamped
    }

    override fun setAutoBackupFolderUri(uri: String?) {
        prefs.edit().apply {
            if (uri.isNullOrBlank()) remove(KEY_AUTO_BACKUP_FOLDER_URI) else putString(KEY_AUTO_BACKUP_FOLDER_URI, uri)
        }.apply()
        _autoBackupFolderUri.value = uri?.takeUnless { it.isBlank() }
    }

    override fun setOnboardingCompleted(value: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, value).apply()
        _onboardingCompleted.value = value
    }

    override fun setVerboseLogging(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VERBOSE_LOGGING, enabled).apply()
        _verboseLogging.value = enabled
    }

    override fun setWarningLead(kind: WarningLeadKind, value: Int) {
        val updated = _warningLeads.value.withWarningLead(kind, value)
        prefs.edit().putInt(warningLeadKey(kind), updated.warningLead(kind)).apply()
        _warningLeads.value = updated
    }

    override fun resetWarningLeads() {
        prefs.edit().apply {
            WarningLeadKind.entries.forEach { remove(warningLeadKey(it)) }
        }.apply()
        _warningLeads.value = StatusThresholds.Default
    }

    override fun setDocumentRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DOCUMENT_REMINDERS_ENABLED, enabled).apply()
        _documentRemindersEnabled.value = enabled
    }

    override fun setVisaRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VISA_REMINDERS_ENABLED, enabled).apply()
        _visaRemindersEnabled.value = enabled
    }

    override fun setTripVisaRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TRIP_VISA_REMINDERS_ENABLED, enabled).apply()
        _tripVisaRemindersEnabled.value = enabled
    }

    override fun setLimitRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIMIT_REMINDERS_ENABLED, enabled).apply()
        _limitRemindersEnabled.value = enabled
    }

    override fun setPdfExportLanguage(language: PdfExportLanguage) {
        prefs.edit().putString(KEY_PDF_EXPORT_LANGUAGE, language.languageTag).apply()
        _pdfExportLanguage.value = language
    }

    private fun readWarningLead(key: String, kind: WarningLeadKind): Int? =
        if (prefs.contains(key)) prefs.getInt(key, kind.defaultValue).coerceIn(kind.range) else null

    private fun warningLeadKey(kind: WarningLeadKind): String = when (kind) {
        WarningLeadKind.SCHENGEN -> KEY_WARNING_SCHENGEN_DAYS
        WarningLeadKind.TAX -> KEY_WARNING_TAX_DAYS
        WarningLeadKind.STAY_PERMISSION -> KEY_WARNING_STAY_PERMISSION_PERCENT
        WarningLeadKind.PASSPORT -> KEY_WARNING_PASSPORT_DAYS
        WarningLeadKind.RESIDENCE_PERMIT -> KEY_WARNING_RESIDENCE_PERMIT_DAYS
        WarningLeadKind.OTHER_DOCUMENT -> KEY_WARNING_OTHER_DOCUMENT_DAYS
    }

    private companion object {
        const val PREFS_NAME = "nomadtrack_user"
        const val KEY_HOME_COUNTRY = "home_country_code"
        const val KEY_TAX_YEAR_START_MONTH = "tax_year_start_month"
        const val KEY_SIMPLIFIED_PROJECTION = "use_simplified_projection"
        const val KEY_SHOW_183_ON_TODAY = "show_183_day_on_today"
        const val KEY_SHOW_SCHENGEN_ON_TODAY = "show_schengen_on_today"
        const val KEY_LAST_BACKUP_AT = "last_backup_at_ms"
        const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
        const val KEY_AUTO_BACKUP_INTERVAL_DAYS = "auto_backup_interval_days"
        const val KEY_AUTO_BACKUP_FOLDER_URI = "auto_backup_folder_uri"
        const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        const val KEY_VERBOSE_LOGGING = "verbose_logging"
        const val KEY_WARNING_SCHENGEN_DAYS = "warning_schengen_days"
        const val KEY_WARNING_TAX_DAYS = "warning_tax_days"
        const val KEY_WARNING_STAY_PERMISSION_PERCENT = "warning_stay_permission_percent"
        const val KEY_WARNING_PASSPORT_DAYS = "warning_passport_days"
        const val KEY_WARNING_RESIDENCE_PERMIT_DAYS = "warning_residence_permit_days"
        const val KEY_WARNING_OTHER_DOCUMENT_DAYS = "warning_other_document_days"
        const val KEY_DOCUMENT_REMINDERS_ENABLED = "document_reminders_enabled"
        const val KEY_VISA_REMINDERS_ENABLED = "visa_reminders_enabled"
        const val KEY_TRIP_VISA_REMINDERS_ENABLED = "trip_visa_reminders_enabled"
        const val KEY_LIMIT_REMINDERS_ENABLED = "limit_reminders_enabled"
        const val KEY_PDF_EXPORT_LANGUAGE = "pdf_export_language"
        const val DEFAULT_TAX_YEAR_START_MONTH = 1
        const val DEFAULT_USE_SIMPLIFIED = true
        const val DEFAULT_AUTO_BACKUP_INTERVAL_DAYS = 7
    }
}
