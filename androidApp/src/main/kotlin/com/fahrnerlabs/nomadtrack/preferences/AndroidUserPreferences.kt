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

    override fun setHomeCountryCode(code: String?) {
        prefs.edit().apply {
            if (code.isNullOrBlank()) remove(KEY_HOME_COUNTRY) else putString(KEY_HOME_COUNTRY, code)
        }.apply()
        _homeCountryCode.value = code?.takeUnless { it.isBlank() }
    }

    private companion object {
        const val PREFS_NAME = "nomadtrack_user"
        const val KEY_HOME_COUNTRY = "home_country_code"
    }
}
