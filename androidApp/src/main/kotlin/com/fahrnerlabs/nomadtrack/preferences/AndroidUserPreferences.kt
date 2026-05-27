package com.fahrnerlabs.nomadtrack.preferences

import android.content.Context
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AndroidUserPreferences(context: Context) : UserPreferences {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _homeCountryCode = MutableStateFlow(prefs.getString(KEY_HOME_COUNTRY, null))
    override val homeCountryCode: StateFlow<String?> = _homeCountryCode.asStateFlow()

    private val _taxYearStartMonth = MutableStateFlow(
        prefs.getInt(KEY_TAX_YEAR_START_MONTH, DEFAULT_TAX_YEAR_START_MONTH)
            .coerceIn(1, 12),
    )
    override val taxYearStartMonth: StateFlow<Int> = _taxYearStartMonth.asStateFlow()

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

    private companion object {
        const val PREFS_NAME = "nomadtrack_user"
        const val KEY_HOME_COUNTRY = "home_country_code"
        const val KEY_TAX_YEAR_START_MONTH = "tax_year_start_month"
        const val DEFAULT_TAX_YEAR_START_MONTH = 1
    }
}
