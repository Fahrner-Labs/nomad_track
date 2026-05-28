package com.fahrnerlabs.nomadtrack.domain.preferences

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

    /**
     * When the user last successfully exported a backup. Null = never. Used to
     * surface a "back up your data" nudge on the Overview screen with intensity
     * scaling by staleness.
     */
    val lastBackupAt: StateFlow<Instant?>

    fun setHomeCountryCode(code: String?)
    fun setTaxYearStartMonth(month: Int)
    fun setUseSimplifiedProjection(enabled: Boolean)
    fun setLastBackupAt(instant: Instant?)
}
