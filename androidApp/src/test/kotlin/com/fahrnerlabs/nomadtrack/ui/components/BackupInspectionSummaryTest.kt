package com.fahrnerlabs.nomadtrack.ui.components

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.backup.BackupFailure
import com.fahrnerlabs.nomadtrack.domain.backup.BackupInspection
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainBreakReason
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainSegment
import com.fahrnerlabs.nomadtrack.domain.integrity.ChainVerification
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS", application = Application::class)
class BackupInspectionSummaryTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val oct14 = LocalDate(2026, 10, 14)
    private val oct15 = LocalDate(2026, 10, 15)
    private val oct16 = LocalDate(2026, 10, 16)

    private val brokenThenVerified = ChainVerification.Segments(
        listOf(
            ChainSegment.Broken(oct14, oct14, ChainBreakReason.DATA),
            ChainSegment.Verified(oct15, oct16, sealedDays = 2, headHash = "abcdef1234567890"),
        ),
    )

    private fun inspection(chain: ChainVerification) = BackupInspection(
        formatVersion = 9,
        supported = true,
        exportedAt = Instant.fromEpochMilliseconds(0),
        crossings = 0,
        staysDerived = 0,
        pings = 1,
        evidenceRows = 0,
        evidenceFilesPresent = 0,
        evidenceFilesMissing = 0,
        visas = 0,
        personalDocuments = 0,
        plannedTrips = 0,
        chainDays = 3,
        settingsIncluded = false,
        chain = chain,
        firstCrossingAt = null,
        lastCrossingAt = null,
    )

    @Test
    fun brokenDayAndVerifiedRangeAreListedPerRangeInEnglish() {
        composeRule.setContent {
            NomadTrackTheme { BackupInspectionSummary(inspection(brokenThenVerified)) }
        }

        composeRule.onNodeWithText("Pings on 14 Oct 2026 could not be verified (DATA).").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Pings from 15 Oct 2026 to 16 Oct 2026 are unchanged since sealing · head abcdef123456…",
        ).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "de-rDE", application = Application::class)
    fun brokenDayAndVerifiedRangeAreListedPerRangeInGerman() {
        composeRule.setContent {
            NomadTrackTheme { BackupInspectionSummary(inspection(brokenThenVerified)) }
        }

        composeRule.onNodeWithText("konnten nicht verifiziert werden (DATA)", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("sind seit der Versiegelung unverändert", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Head abcdef123456…", substring = true).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "de-rDE", application = Application::class)
    fun newerFormatShowsPlainGermanAndKeepsRawTextFolded() {
        val failure = BackupFailure.UnsupportedFormat(
            version = 99,
            supportedVersion = 9,
            technicalDetail = "Format v99 is newer than this app understands (up to v9) — update the app before restoring.",
        )
        val inspection = inspection(brokenThenVerified).copy(supported = false, failure = failure)
        composeRule.setContent {
            NomadTrackTheme { BackupInspectionSummary(inspection) }
        }

        composeRule.onNodeWithText(
            "Dieses Backup nutzt Format v99, das diese App nicht unterstützt (bis v9). " +
                "Aktualisiere die App vor der Wiederherstellung.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Format v99 is newer", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Technische Details").performClick()
        composeRule.onNodeWithText("Format v99 is newer", substring = true).assertIsDisplayed()
    }
}
