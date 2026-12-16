package com.fahrnerlabs.nomadtrack.ui.components

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.backup.BackupFailure
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "de-rDE", application = Application::class)
class BackupFailureMessageTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun assertGerman(failure: BackupFailure, expected: String) {
        composeRule.setContent {
            NomadTrackTheme { BackupFailureMessage(failure) }
        }
        composeRule.onNodeWithText(expected).assertIsDisplayed()
    }

    @Test
    fun unreadableFileIsPlainGerman() {
        assertGerman(
            BackupFailure.UnreadableFile("Could not open input stream"),
            "Die Datei kann nicht geöffnet werden. Sie wurde möglicherweise verschoben oder gelöscht, " +
                "oder NomadTrack darf sie nicht mehr lesen.",
        )
    }

    @Test
    fun emptyFileIsPlainGerman() {
        assertGerman(
            BackupFailure.EmptyFile("zip file is empty"),
            "Die Datei ist leer. Sie enthält nichts.",
        )
    }

    @Test
    fun notAnArchiveIsPlainGerman() {
        assertGerman(
            BackupFailure.NotAnArchive("zip END header not found"),
            "Diese Datei ist kein gültiges Backup-Archiv. Sie ist möglicherweise beschädigt oder eine andere Art von Datei.",
        )
    }

    @Test
    fun missingManifestIsPlainGerman() {
        assertGerman(
            BackupFailure.MissingManifest("manifest.json missing"),
            "Diese Datei ist kein NomadTrack-Backup.",
        )
    }

    @Test
    fun invalidManifestIsPlainGerman() {
        assertGerman(
            BackupFailure.InvalidManifest("Unexpected JSON token"),
            "Die Backup-Datei ist beschädigt und kann nicht gelesen werden.",
        )
    }

    @Test
    fun unsupportedFormatIsPlainGerman() {
        assertGerman(
            BackupFailure.UnsupportedFormat(
                version = 99,
                supportedVersion = 9,
                technicalDetail = "Format v99 is newer than this app understands",
            ),
            "Dieses Backup nutzt Format v99, das diese App nicht unterstützt (bis v9). " +
                "Aktualisiere die App vor der Wiederherstellung.",
        )
    }

    @Test
    fun restoreFailedIsPlainGerman() {
        assertGerman(
            BackupFailure.RestoreFailed("UNIQUE constraint failed"),
            "Das Backup konnte nicht wiederhergestellt werden. Es ist möglicherweise beschädigt oder nicht kompatibel.",
        )
    }

    @Test
    fun unknownFailureIsPlainGerman() {
        assertGerman(
            BackupFailure.Unknown("unexpected"),
            "Das Backup konnte nicht geprüft werden.",
        )
    }

    @Test
    fun rawTextIsKeptAsFoldedTechnicalDetail() {
        composeRule.setContent {
            NomadTrackTheme {
                BackupFailureMessage(BackupFailure.EmptyFile("zip file is empty"))
            }
        }

        composeRule.onNodeWithText("zip file is empty").assertDoesNotExist()
        composeRule.onNodeWithText("Technische Details").performClick()
        composeRule.onNodeWithText("zip file is empty").assertIsDisplayed()
    }
}
