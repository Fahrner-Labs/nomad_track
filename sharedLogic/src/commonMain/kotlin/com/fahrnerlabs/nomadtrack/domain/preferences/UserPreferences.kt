package com.fahrnerlabs.nomadtrack.domain.preferences

import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.WarningLeadKind
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Instant

interface UserPreferences {
    val homeCountryCode: StateFlow<String?>

    /**
     * Month of the year (1..12) the user's tax year starts in. Default 1 (Jan)
     * matches a calendar year. Common alternatives: UK = 4 (Apr), India = 4,
     * Australia = 7, Japan/Hong Kong = 4.
     */
    val taxYearStartMonth: StateFlow<Int>

    /**
     * When true (default), the residency projection assumes 100% future presence in
     * every country (cadence = 1.0). The card then reads as "if you stayed here
     * continuously, you'd cross 183 d on …" — easier to interpret than a
     * cadence-based estimate while the user develops their intuition.
     *
     * When false, projections use the last-90-day cadence (with cadence = 1.0 only
     * for countries with an active open stay).
     */
    val useSimplifiedProjection: StateFlow<Boolean>

    /** Whether the 183-day estimate is shown on Today. */
    val show183DayOnToday: StateFlow<Boolean>

    /** Whether the Schengen 90/180 limit is shown on Today. */
    val showSchengenOnToday: StateFlow<Boolean>

    /**
     * When the user last successfully exported a backup. Null = never. Used to
     * surface a "back up your data" nudge on the Overview screen with intensity
     * scaling by staleness.
     */
    val lastBackupAt: StateFlow<Instant?>

    /** Whether the periodic auto-backup worker is enabled. */
    val autoBackupEnabled: StateFlow<Boolean>

    /** Auto-backup interval in days. 1 = daily, 7 = weekly, 30 = monthly. */
    val autoBackupIntervalDays: StateFlow<Int>

    /**
     * SAF document-tree URI the auto-backup worker writes into, or null when
     * the user hasn't picked one yet. Persisted as a string because Uri is
     * Android-specific.
     */
    val autoBackupFolderUri: StateFlow<String?>

    /**
     * Whether the user has finished the first-launch onboarding flow
     * (permissions + baseline crossing). Used by the app shell to redirect
     * fresh installs straight to onboarding instead of dumping them on an
     * empty Today screen. Persists across reinstalls only if the user keeps
     * app data; otherwise resets to false (correct behaviour — they need
     * the baseline crossing seeded again).
     */
    val onboardingCompleted: StateFlow<Boolean>

    /**
     * When true, on-device logging drops to verbose so the user-shared
     * diagnostic log carries full breadcrumbs (support flow: enable, reproduce,
     * share). Off by default; release logging otherwise keeps only Warn+.
     * Safe to expose because log call sites carry no raw coordinates/PII.
     */
    val verboseLogging: StateFlow<Boolean>

    /** User-chosen warning leads; absent fields fall back to status-level defaults. */
    val warningLeads: StateFlow<StatusThresholds>

    val documentRemindersEnabled: StateFlow<Boolean>
    val visaRemindersEnabled: StateFlow<Boolean>
    val tripVisaRemindersEnabled: StateFlow<Boolean>
    val limitRemindersEnabled: StateFlow<Boolean>

    /** Language last chosen for PDF exports; restored from a format-9 backup. */
    val pdfExportLanguage: StateFlow<PdfExportLanguage>

    fun setHomeCountryCode(code: String?)
    fun setTaxYearStartMonth(month: Int)
    fun setUseSimplifiedProjection(enabled: Boolean)
    fun setShow183DayOnToday(enabled: Boolean)
    fun setShowSchengenOnToday(enabled: Boolean)
    fun setLastBackupAt(instant: Instant?)
    fun setAutoBackupEnabled(enabled: Boolean)
    fun setAutoBackupIntervalDays(days: Int)
    fun setAutoBackupFolderUri(uri: String?)
    fun setOnboardingCompleted(value: Boolean)
    fun setVerboseLogging(enabled: Boolean)
    fun setWarningLead(kind: WarningLeadKind, value: Int)
    fun resetWarningLeads()
    fun setDocumentRemindersEnabled(enabled: Boolean)
    fun setVisaRemindersEnabled(enabled: Boolean)
    fun setTripVisaRemindersEnabled(enabled: Boolean)
    fun setLimitRemindersEnabled(enabled: Boolean)
    fun setPdfExportLanguage(language: PdfExportLanguage)
}
