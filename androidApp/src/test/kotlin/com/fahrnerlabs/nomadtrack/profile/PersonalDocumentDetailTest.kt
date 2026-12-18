package com.fahrnerlabs.nomadtrack.profile

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class PersonalDocumentDetailTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val now = Instant.parse("2026-12-14T12:00:00Z")
    private val fileStore by lazy { EvidenceFileStore(RuntimeEnvironment.getApplication()) }

    private fun sampleDocument(): PersonalDocument = PersonalDocument(
        id = 1,
        type = PersonalDocumentType.PASSPORT,
        countryCode = "DE",
        documentNumber = "P1234567",
        fullName = "Sample Holder",
        nationality = "DE",
        issuedAt = Instant.parse("2026-06-01T00:00:00Z"),
        validUntil = Instant.parse("2029-06-01T00:00:00Z"),
        notes = "Renewed at consulate.",
        createdAt = now,
    )

    @Test
    fun `detail keeps edit in the header, delete at the end and copy on the number`() {
        var copied: String? = null
        var deleted = false
        var kind: PersonalDocumentEvidenceType? = null
        setContent(
            state = PersonalDocumentDetailState(
                document = sampleDocument(),
                fileStore = fileStore,
                now = now,
            ),
            actions = PersonalDocumentDetailActions(
                onCopyDocumentNumber = { copied = it },
                tryDelete = { deleted = true },
                onAddAttachment = { kind = it },
            ),
        )

        composeRule.onNodeWithText("Document").assertIsDisplayed()
        composeRule.onNodeWithText("Passport · Germany").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Edit").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithContentDescription("Delete").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithText("DETAILS").assertIsDisplayed()
        composeRule.onNodeWithText("P1234567").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Copy").performScrollTo().performClick()
        assertEquals("P1234567", copied)
        composeRule.onNodeWithText("Sample Holder").assertIsDisplayed()

        composeRule.onNodeWithTag("detail_add_attachment").performScrollTo().performClick()
        composeRule.onNodeWithText("What kind of attachment?").assertIsDisplayed()
        composeRule.onNodeWithText("E-document").performClick()
        assertEquals(PersonalDocumentEvidenceType.E_DOCUMENT, kind)

        composeRule.onNodeWithTag("detail_delete_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Delete document?").assertIsDisplayed()
        composeRule.onNodeWithText("Delete").performClick()
        assertTrue(deleted)
    }

    @Test
    fun `issuing country and nationality facts show flags beside the country names`() {
        setContent(
            state = PersonalDocumentDetailState(
                document = sampleDocument(),
                fileStore = fileStore,
                now = now,
            ),
            actions = PersonalDocumentDetailActions(),
        )

        composeRule.onNodeWithText("Issuing country").assertIsDisplayed()
        composeRule.onNodeWithText("Nationality").performScrollTo().assertIsDisplayed()
        assertEquals(
            2,
            composeRule.onAllNodesWithTag("detail_fact_flag").fetchSemanticsNodes().size,
        )
    }

    @Test
    fun `not found state names the missing document and goes back`() {
        var back = false
        setContent(
            state = PersonalDocumentDetailState(
                document = null,
                isLoading = false,
                fileStore = fileStore,
                now = now,
            ),
            actions = PersonalDocumentDetailActions(onBack = { back = true }),
        )

        composeRule.onNodeWithText("This document no longer exists").assertIsDisplayed()
        composeRule.onNodeWithText("Back to Profile").performClick()
        assertTrue(back)
    }

    @Test
    fun `loading state marks the detail busy`() {
        setContent(
            state = PersonalDocumentDetailState(
                document = null,
                isLoading = true,
                fileStore = fileStore,
                now = now,
            ),
            actions = PersonalDocumentDetailActions(),
        )

        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("detail_delete_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Details").fetchSemanticsNodes().isEmpty())
    }

    private fun setContent(
        state: PersonalDocumentDetailState,
        actions: PersonalDocumentDetailActions,
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                PersonalDocumentDetailContent(state = state, actions = actions)
            }
        }
    }
}
