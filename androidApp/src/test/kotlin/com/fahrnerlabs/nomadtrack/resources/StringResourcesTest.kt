package com.fahrnerlabs.nomadtrack.resources

import android.app.Application
import android.content.res.Configuration
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.R
import java.util.Locale
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * `settings_simplified_projection_on` is read without format arguments, so a literal `%` must stay a
 * single `%`. It is declared `formatted="false"` because a bare `%` would otherwise trip the lint
 * `StringFormatInvalid` check; this test pins the rendered text in both locales so a future
 * `%%` escape cannot silently reach the screen again (FAH-639).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class StringResourcesTest {

    private fun text(locale: Locale): String {
        val base = RuntimeEnvironment.getApplication()
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config)
            .getString(R.string.settings_simplified_projection_on)
    }

    @Test
    fun simplifiedProjectionOnRendersSinglePercentInEnglish() {
        assertSinglePercent(text(Locale.ENGLISH), languageMarker = "Assumes")
    }

    @Test
    fun simplifiedProjectionOnRendersSinglePercentInGerman() {
        assertSinglePercent(text(Locale.GERMAN), languageMarker = "Nimmt")
    }

    private fun assertSinglePercent(value: String, languageMarker: String) {
        assertTrue("expected the $languageMarker resource, got: $value", value.contains(languageMarker))
        assertTrue("expected a single percent sign in: $value", value.contains("100%"))
        assertFalse("percent must not be doubled in: $value", value.contains("100%%"))
    }
}
