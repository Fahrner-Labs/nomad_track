package com.fahrnerlabs.nomadtrack.backup

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import com.fahrnerlabs.nomadtrack.domain.backup.BackupSettings
import com.fahrnerlabs.nomadtrack.domain.backup.BackupSettingsStore
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.tracking.TrackingController
import com.fahrnerlabs.nomadtrack.domain.usecase.WarningLeadKind

interface AppLanguagePreference {
    fun current(): String?
    fun setLanguageTag(languageTag: String)
}

class AndroidLocaleManagerAppLanguage(private val context: Context) : AppLanguagePreference {
    override fun current(): String? {
        val manager = context.getSystemService(LocaleManager::class.java) ?: return null
        val locales = manager.applicationLocales
        return if (locales.isEmpty) null else locales[0].toLanguageTag()
    }

    override fun setLanguageTag(languageTag: String) {
        val manager = context.getSystemService(LocaleManager::class.java) ?: return
        manager.applicationLocales = LocaleList.forLanguageTags(languageTag)
    }
}

class AndroidBackupSettingsStore(
    private val userPreferences: UserPreferences,
    private val trackingController: TrackingController,
    private val appLanguage: AppLanguagePreference,
) : BackupSettingsStore {
    override fun snapshot(): BackupSettings {
        val leads = userPreferences.warningLeads.value
        return BackupSettings(
            appLanguage = appLanguage.current(),
            pdfExportLanguage = userPreferences.pdfExportLanguage.value.languageTag,
            warningSchengenDays = leads.warningLead(WarningLeadKind.SCHENGEN),
            warningTaxDays = leads.warningLead(WarningLeadKind.TAX),
            warningStayPermissionPercent = leads.warningLead(WarningLeadKind.STAY_PERMISSION),
            warningPassportDays = leads.warningLead(WarningLeadKind.PASSPORT),
            warningResidencePermitDays = leads.warningLead(WarningLeadKind.RESIDENCE_PERMIT),
            warningOtherDocumentDays = leads.warningLead(WarningLeadKind.OTHER_DOCUMENT),
            documentRemindersEnabled = userPreferences.documentRemindersEnabled.value,
            visaRemindersEnabled = userPreferences.visaRemindersEnabled.value,
            tripVisaRemindersEnabled = userPreferences.tripVisaRemindersEnabled.value,
            limitRemindersEnabled = userPreferences.limitRemindersEnabled.value,
            autoBackupEnabled = userPreferences.autoBackupEnabled.value,
            autoBackupIntervalDays = userPreferences.autoBackupIntervalDays.value,
            trackingEnabled = trackingController.isTracking.value,
            homeCountryCode = userPreferences.homeCountryCode.value,
            homeCountryCodePresent = true,
            taxYearStartMonth = userPreferences.taxYearStartMonth.value,
            useSimplifiedProjection = userPreferences.useSimplifiedProjection.value,
            show183DayOnToday = userPreferences.show183DayOnToday.value,
            showSchengenOnToday = userPreferences.showSchengenOnToday.value,
        )
    }

    override fun setAppLanguage(languageTag: String) {
        appLanguage.setLanguageTag(languageTag)
    }

    override fun setPdfExportLanguage(language: PdfExportLanguage) {
        userPreferences.setPdfExportLanguage(language)
    }

    override fun setWarningLead(kind: WarningLeadKind, value: Int) {
        userPreferences.setWarningLead(kind, value)
    }

    override fun setDocumentRemindersEnabled(enabled: Boolean) {
        userPreferences.setDocumentRemindersEnabled(enabled)
    }

    override fun setVisaRemindersEnabled(enabled: Boolean) {
        userPreferences.setVisaRemindersEnabled(enabled)
    }

    override fun setTripVisaRemindersEnabled(enabled: Boolean) {
        userPreferences.setTripVisaRemindersEnabled(enabled)
    }

    override fun setLimitRemindersEnabled(enabled: Boolean) {
        userPreferences.setLimitRemindersEnabled(enabled)
    }

    override fun setAutoBackupEnabled(enabled: Boolean) {
        userPreferences.setAutoBackupEnabled(enabled)
    }

    override fun setAutoBackupIntervalDays(days: Int) {
        userPreferences.setAutoBackupIntervalDays(days)
    }

    override fun setTrackingEnabled(enabled: Boolean) {
        // Restoring settings never starts tracking: turning tracking on needs the
        // guided permission setup and an explicit user action. A restored "off"
        // still stops an already-running service so the restored choice holds.
        if (!enabled) trackingController.stop()
    }

    override fun setHomeCountryCode(code: String?) {
        userPreferences.setHomeCountryCode(code)
    }

    override fun setTaxYearStartMonth(month: Int) {
        userPreferences.setTaxYearStartMonth(month)
    }

    override fun setUseSimplifiedProjection(enabled: Boolean) {
        userPreferences.setUseSimplifiedProjection(enabled)
    }

    override fun setShow183DayOnToday(enabled: Boolean) {
        userPreferences.setShow183DayOnToday(enabled)
    }

    override fun setShowSchengenOnToday(enabled: Boolean) {
        userPreferences.setShowSchengenOnToday(enabled)
    }
}
