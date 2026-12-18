package com.fahrnerlabs.nomadtrack.visa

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
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class VisaDetailTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val now = Instant.parse("2026-12-14T12:00:00Z")
    private val fileStore by lazy { EvidenceFileStore(RuntimeEnvironment.getApplication()) }

    private fun sampleVisa(
        validUntil: Instant = Instant.parse("2027-01-05T00:00:00Z"),
    ): Visa = Visa(
        id = 1,
        countryCode = "TH",
        type = VisaType.TOURIST,
        scope = VisaScope.SINGLE,
        documentNumber = "V1234567",
        issuedAt = Instant.parse("2026-02-20T00:00:00Z"),
        validFrom = Instant.parse("2026-03-03T00:00:00Z"),
        validUntil = validUntil,
        maxStayDays = 60,
        multiEntry = false,
        notes = "Extension possible once.",
        createdAt = now,
    )

    @Test
    fun `detail has edit in the header and delete at the end, with one attachment button`() {
        var deleted = false
        var kind: VisaEvidenceType? = null
        setContent(
            state = VisaDetailState(visa = sampleVisa(), fileStore = fileStore, now = now),
            actions = VisaDetailActions(
                tryDelete = { deleted = true },
                onAddAttachment = { kind = it },
            ),
        )

        composeRule.onNodeWithText("Visa").assertIsDisplayed()
        composeRule.onNodeWithText("Thailand · Tourist").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Edit").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithContentDescription("Delete").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithText("DETAILS").assertIsDisplayed()
        composeRule.onNodeWithText("Thailand").assertIsDisplayed()
        composeRule.onNodeWithText("Single-entry").assertIsDisplayed()
        composeRule.onNodeWithText("No attachments yet").assertIsDisplayed()

        composeRule.onNodeWithTag("detail_add_attachment").performScrollTo().performClick()
        composeRule.onNodeWithText("What kind of attachment?").assertIsDisplayed()
        composeRule.onNodeWithText("e-Visa").performClick()
        assertEquals(VisaEvidenceType.E_VISA, kind)

        composeRule.onNodeWithTag("detail_delete_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Delete visa?").assertIsDisplayed()
        composeRule.onNodeWithText("Delete").performClick()
        assertTrue(deleted)
    }

    @Test
    fun `country fact shows a flag beside the country name`() {
        setContent(
            state = VisaDetailState(visa = sampleVisa(), fileStore = fileStore, now = now),
            actions = VisaDetailActions(),
        )

        composeRule.onNodeWithText("Country").assertIsDisplayed()
        composeRule.onNodeWithText("Thailand").assertIsDisplayed()
        assertEquals(
            1,
            composeRule.onAllNodesWithTag("detail_fact_flag").fetchSemanticsNodes().size,
        )
    }

    @Test
    fun `a danger visa reads its expired days and supporting sentence`() {
        setContent(
            state = VisaDetailState(
                visa = sampleVisa(validUntil = Instant.parse("2026-12-09T00:00:00Z")),
                fileStore = fileStore,
                now = now,
            ),
            actions = VisaDetailActions(),
        )

        composeRule.onNodeWithText("Expired 5 days ago").assertIsDisplayed()
        composeRule.onNodeWithText("Expired 09 Dec 2026.").assertIsDisplayed()
    }

    @Test
    fun `not found state names the missing visa and offers the way back`() {
        var back = false
        setContent(
            state = VisaDetailState(visa = null, isLoading = false, fileStore = fileStore, now = now),
            actions = VisaDetailActions(onBack = { back = true }),
        )

        composeRule.onNodeWithText("This visa no longer exists").assertIsDisplayed()
        composeRule.onNodeWithText("Back to Visas").performClick()
        assertTrue(back)
    }

    @Test
    fun `loading state marks the detail busy and shows no delete action`() {
        setContent(
            state = VisaDetailState(visa = null, isLoading = true, fileStore = fileStore, now = now),
            actions = VisaDetailActions(),
        )

        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
        composeRule.onNodeWithTag("visa_detail_loading").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("detail_delete_button").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `delete confirm dismissal does not delete`() {
        var deleted: Boolean? = null
        setContent(
            state = VisaDetailState(visa = sampleVisa(), fileStore = fileStore, now = now),
            actions = VisaDetailActions(tryDelete = { deleted = true }),
        )

        composeRule.onNodeWithTag("detail_delete_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onAllNodesWithText("Delete visa?").fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }
        assertNull(deleted)
    }

    private fun setContent(
        state: VisaDetailState,
        actions: VisaDetailActions,
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                VisaDetailContent(state = state, actions = actions)
            }
        }
    }
}
