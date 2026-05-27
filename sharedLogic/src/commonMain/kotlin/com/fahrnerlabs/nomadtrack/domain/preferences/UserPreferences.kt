package com.fahrnerlabs.nomadtrack.domain.preferences

import kotlinx.coroutines.flow.StateFlow

interface UserPreferences {
    val homeCountryCode: StateFlow<String?>
    fun setHomeCountryCode(code: String?)
}
