package com.fahrnerlabs.nomadtrack.preferences

import android.content.Context
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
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

    private companion object {
        const val PREFS_NAME = "nomadtrack_user"
        const val KEY_HOME_COUNTRY = "home_country_code"
        const val KEY_TAX_YEAR_START_MONTH = "tax_year_start_month"
        const val KEY_SIMPLIFIED_PROJECTION = "use_simplified_projection"
        const val KEY_LAST_BACKUP_AT = "last_backup_at_ms"
        const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
        const val KEY_AUTO_BACKUP_INTERVAL_DAYS = "auto_backup_interval_days"
        const val KEY_AUTO_BACKUP_FOLDER_URI = "auto_backup_folder_uri"
        const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        const val KEY_VERBOSE_LOGGING = "verbose_logging"
        const val DEFAULT_TAX_YEAR_START_MONTH = 1
        const val DEFAULT_USE_SIMPLIFIED = true
        const val DEFAULT_AUTO_BACKUP_INTERVAL_DAYS = 7
    }
}
