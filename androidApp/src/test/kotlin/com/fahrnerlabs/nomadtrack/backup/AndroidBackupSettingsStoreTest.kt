package com.fahrnerlabs.nomadtrack.backup

import android.app.Application
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.backup.BackupSettings
import com.fahrnerlabs.nomadtrack.domain.backup.applyTo
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.domain.tracking.TrackingController
import com.fahrnerlabs.nomadtrack.domain.usecase.WarningLeadKind
import com.fahrnerlabs.nomadtrack.preferences.AndroidUserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class AndroidBackupSettingsStoreTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("nomadtrack_user", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("nomadtrack_user", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun `snapshot reads only the portable settings`() {
        val preferences = AndroidUserPreferences(context)
        preferences.setWarningLead(WarningLeadKind.SCHENGEN, 25)
        preferences.setWarningLead(WarningLeadKind.PASSPORT, 120)
        preferences.setDocumentRemindersEnabled(false)
        preferences.setLimitRemindersEnabled(true)
        preferences.setAutoBackupEnabled(true)
        preferences.setAutoBackupIntervalDays(14)
        preferences.setAutoBackupFolderUri("content://device-bound-folder")
        preferences.setPdfExportLanguage(PdfExportLanguage.GERMAN)
        preferences.setHomeCountryCode("DE")
        preferences.setTaxYearStartMonth(4)
        preferences.setUseSimplifiedProjection(false)
        preferences.setShow183DayOnToday(false)
        preferences.setShowSchengenOnToday(false)
        preferences.setOnboardingCompleted(true)
        val tracking = FakeTracking(enabled = true)
        val appLanguage = FakeAppLanguage("de")
        val store = AndroidBackupSettingsStore(preferences, tracking, appLanguage)

        assertEquals(
            BackupSettings(
                appLanguage = "de",
                pdfExportLanguage = "de",
                warningSchengenDays = 25,
                warningTaxDays = WarningLeadKind.TAX.defaultValue,
                warningStayPermissionPercent = WarningLeadKind.STAY_PERMISSION.defaultValue,
                warningPassportDays = 120,
                warningResidencePermitDays = WarningLeadKind.RESIDENCE_PERMIT.defaultValue,
                warningOtherDocumentDays = WarningLeadKind.OTHER_DOCUMENT.defaultValue,
                documentRemindersEnabled = false,
                visaRemindersEnabled = true,
                tripVisaRemindersEnabled = true,
                limitRemindersEnabled = true,
                autoBackupEnabled = true,
                autoBackupIntervalDays = 14,
                trackingEnabled = true,
                homeCountryCode = "DE",
                homeCountryCodePresent = true,
                taxYearStartMonth = 4,
                useSimplifiedProjection = false,
                show183DayOnToday = false,
                showSchengenOnToday = false,
            ),
            store.snapshot(),
        )
    }

    @Test
    fun `apply writes valid settings and ignores invalid keys`() {
        val preferences = AndroidUserPreferences(context)
        val tracking = FakeTracking(enabled = false)
        val appLanguage = FakeAppLanguage(null)
        val store = AndroidBackupSettingsStore(preferences, tracking, appLanguage)

        BackupSettings(
            appLanguage = "fr",
            pdfExportLanguage = "fr",
            warningSchengenDays = 99,
            warningTaxDays = 20,
            documentRemindersEnabled = false,
            autoBackupEnabled = true,
            autoBackupIntervalDays = 91,
            trackingEnabled = true,
            homeCountryCode = "DE",
            homeCountryCodePresent = true,
            taxYearStartMonth = 4,
            useSimplifiedProjection = false,
            show183DayOnToday = false,
            showSchengenOnToday = false,
        ).applyTo(store)

        assertNull(appLanguage.tag)
        assertEquals(PdfExportLanguage.ENGLISH, preferences.pdfExportLanguage.value)
        assertEquals(WarningLeadKind.SCHENGEN.defaultValue, preferences.warningLeads.value.warningLead(WarningLeadKind.SCHENGEN))
        assertEquals(20, preferences.warningLeads.value.warningLead(WarningLeadKind.TAX))
        assertFalse(preferences.documentRemindersEnabled.value)
        assertTrue(preferences.autoBackupEnabled.value)
        assertEquals(7, preferences.autoBackupIntervalDays.value)
        assertFalse(tracking.isTracking.value)
        assertEquals(0, tracking.starts)
        assertEquals(0, tracking.stops)
        assertEquals("DE", preferences.homeCountryCode.value)
        assertEquals(4, preferences.taxYearStartMonth.value)
        assertFalse(preferences.useSimplifiedProjection.value)
        assertFalse(preferences.show183DayOnToday.value)
        assertFalse(preferences.showSchengenOnToday.value)

        BackupSettings(
            appLanguage = "en",
            pdfExportLanguage = "de",
            documentRemindersEnabled = true,
            autoBackupIntervalDays = 90,
            trackingEnabled = false,
            homeCountryCode = "ZZ",
            homeCountryCodePresent = true,
            taxYearStartMonth = 13,
            useSimplifiedProjection = true,
            show183DayOnToday = true,
            showSchengenOnToday = true,
        ).applyTo(store)

        assertEquals("en", appLanguage.tag)
        assertEquals(PdfExportLanguage.GERMAN, preferences.pdfExportLanguage.value)
        assertTrue(preferences.documentRemindersEnabled.value)
        assertEquals(90, preferences.autoBackupIntervalDays.value)
        assertFalse(tracking.isTracking.value)
        assertEquals(0, tracking.starts)
        assertEquals(1, tracking.stops)
        assertEquals("DE", preferences.homeCountryCode.value)
        assertEquals(4, preferences.taxYearStartMonth.value)
        assertTrue(preferences.useSimplifiedProjection.value)
        assertTrue(preferences.show183DayOnToday.value)
        assertTrue(preferences.showSchengenOnToday.value)

        BackupSettings(
            homeCountryCode = null,
            homeCountryCodePresent = true,
        ).applyTo(store)
        assertNull(preferences.homeCountryCode.value)
    }

    private class FakeTracking(enabled: Boolean) : TrackingController {
        private val _isTracking = MutableStateFlow(enabled)
        override val isTracking: StateFlow<Boolean> = _isTracking
        var starts = 0
        var stops = 0
        override fun start() {
            starts++
            _isTracking.value = true
        }
        override fun stop() {
            stops++
            _isTracking.value = false
        }
    }

    private class FakeAppLanguage(var tag: String?) : AppLanguagePreference {
        override fun current(): String? = tag
        override fun setLanguageTag(languageTag: String) {
            tag = languageTag
        }
    }
}
