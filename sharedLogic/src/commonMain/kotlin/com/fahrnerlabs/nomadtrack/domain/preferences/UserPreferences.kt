package com.fahrnerlabs.nomadtrack.domain.preferences

import kotlinx.coroutines.flow.StateFlow

interface UserPreferences {
    val homeCountryCode: StateFlow<String?>

    /**
     * Month of the year (1..12) the user's tax year starts in. Default 1 (Jan)
     * matches a calendar year. Common alternatives: UK = 4 (Apr), India = 4,
     * Australia = 7, Japan/Hong Kong = 4.
     */
    val taxYearStartMonth: StateFlow<Int>

    fun setHomeCountryCode(code: String?)
    fun setTaxYearStartMonth(month: Int)
}
