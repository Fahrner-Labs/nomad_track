package com.fahrnerlabs.nomadtrack.preferences

import android.app.Application
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusThresholds
import com.fahrnerlabs.nomadtrack.domain.usecase.WarningLeadKind
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class AndroidUserPreferencesTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        prefs().edit().clear().commit()
    }

    @After
    fun tearDown() {
        prefs().edit().clear().commit()
    }

    private fun prefs() = context.getSharedPreferences("nomadtrack_user", Context.MODE_PRIVATE)

    @Test
    fun `pdf export language defaults English and persists changes`() {
        val preferences = AndroidUserPreferences(context)
        assertEquals(PdfExportLanguage.ENGLISH, preferences.pdfExportLanguage.value)
        preferences.setPdfExportLanguage(PdfExportLanguage.GERMAN)
        assertEquals(PdfExportLanguage.GERMAN, preferences.pdfExportLanguage.value)
        val reread = AndroidUserPreferences(context)
        assertEquals(PdfExportLanguage.GERMAN, reread.pdfExportLanguage.value)
    }

    @Test
    fun `warning leads and reminder switches default without stored values`() {
        val preferences = AndroidUserPreferences(context)
        assertEquals(StatusThresholds.Default, preferences.warningLeads.value)
        WarningLeadKind.entries.forEach { kind ->
            assertEquals(kind.defaultValue, preferences.warningLeads.value.warningLead(kind))
        }
        assertTrue(preferences.documentRemindersEnabled.value)
        assertTrue(preferences.visaRemindersEnabled.value)
        assertTrue(preferences.tripVisaRemindersEnabled.value)
        assertFalse(preferences.limitRemindersEnabled.value)
    }

    @Test
    fun `warning lead changes are clamped and persist across instances`() {
        val preferences = AndroidUserPreferences(context)
        preferences.setWarningLead(WarningLeadKind.SCHENGEN, 30)
        preferences.setWarningLead(WarningLeadKind.PASSPORT, 1)
        assertEquals(30, preferences.warningLeads.value.warningLead(WarningLeadKind.SCHENGEN))
        assertEquals(
            WarningLeadKind.PASSPORT.range.first,
            preferences.warningLeads.value.warningLead(WarningLeadKind.PASSPORT),
        )

        val reread = AndroidUserPreferences(context)
        assertEquals(30, reread.warningLeads.value.warningLead(WarningLeadKind.SCHENGEN))
        assertEquals(
            WarningLeadKind.PASSPORT.range.first,
            reread.warningLeads.value.warningLead(WarningLeadKind.PASSPORT),
        )
    }

    @Test
    fun `reset to defaults clears custom warning leads`() {
        val preferences = AndroidUserPreferences(context)
        preferences.setWarningLead(WarningLeadKind.TAX, 20)
        preferences.setWarningLead(WarningLeadKind.STAY_PERMISSION, 40)
        preferences.resetWarningLeads()
        assertEquals(StatusThresholds.Default, preferences.warningLeads.value)
        val reread = AndroidUserPreferences(context)
        assertEquals(StatusThresholds.Default, reread.warningLeads.value)
    }

    @Test
    fun `reminder switches persist changes`() {
        val preferences = AndroidUserPreferences(context)
        preferences.setDocumentRemindersEnabled(false)
        preferences.setTripVisaRemindersEnabled(false)
        preferences.setLimitRemindersEnabled(true)
        assertFalse(preferences.documentRemindersEnabled.value)
        assertFalse(preferences.tripVisaRemindersEnabled.value)
        assertTrue(preferences.visaRemindersEnabled.value)
        assertTrue(preferences.limitRemindersEnabled.value)

        val reread = AndroidUserPreferences(context)
        assertFalse(reread.documentRemindersEnabled.value)
        assertFalse(reread.tripVisaRemindersEnabled.value)
        assertTrue(reread.visaRemindersEnabled.value)
        assertTrue(reread.limitRemindersEnabled.value)
    }

    @Test
    fun `show on Today switches default on and persist changes`() {
        val preferences = AndroidUserPreferences(context)
        assertTrue(preferences.show183DayOnToday.value)
        assertTrue(preferences.showSchengenOnToday.value)
        preferences.setShow183DayOnToday(false)
        preferences.setShowSchengenOnToday(false)
        assertFalse(preferences.show183DayOnToday.value)
        assertFalse(preferences.showSchengenOnToday.value)
        val reread = AndroidUserPreferences(context)
        assertFalse(reread.show183DayOnToday.value)
        assertFalse(reread.showSchengenOnToday.value)
    }
}
