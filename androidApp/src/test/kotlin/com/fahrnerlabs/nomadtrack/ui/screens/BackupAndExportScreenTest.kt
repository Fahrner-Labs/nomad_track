package com.fahrnerlabs.nomadtrack.ui.screens

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class BackupAndExportScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val ui = BackupAndExportUi(
        autoBackupEnabled = true,
        autoBackupIntervalDays = 7,
        autoBackupFolderLabel = "Documents/NomadTrack",
        exportInProgress = false,
        exportMessage = null,
        backupInProgress = false,
        backupMessage = null,
    )

    private fun setContent(
        onCsv: () -> Unit = {},
        onPdf: (PdfExportLanguage) -> Unit = {},
        onBackup: () -> Unit = {},
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                BackupAndExportScreen(
                    ui = ui,
                    actions = BackupAndExportActions(
                        onAutoBackupEnabledChange = {},
                        onAutoBackupIntervalChange = {},
                        onAutoBackupFolderClick = {},
                        onExportCsvClick = onCsv,
                        onExportPdfClick = onPdf,
                        onBackupClick = onBackup,
                        onRestoreClick = {},
                        onCheckBackupClick = {},
                        onBack = {},
                    ),
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `export rows raise the handoff actions and PDF asks for its language first`() {
        var csv = 0
        var backup = 0
        var language: PdfExportLanguage? = null
        setContent(onCsv = { csv++ }, onPdf = { language = it }, onBackup = { backup++ })

        composeRule.onNodeWithText("Backup and export").assertIsDisplayed()
        composeRule.onNodeWithTag("backup_export_csv").performScrollTo().performClick()
        composeRule.onNodeWithTag("backup_zip").performScrollTo().performClick()
        composeRule.onNodeWithTag("backup_export_pdf").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("PDF language").assertIsDisplayed()
        composeRule.onNodeWithText("Deutsch").performClick()
        composeRule.runOnIdle {
            assertEquals(1, csv)
            assertEquals(1, backup)
            assertEquals(PdfExportLanguage.GERMAN, language)
        }
    }
}
