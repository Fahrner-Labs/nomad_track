package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.profile.PersonalDocumentDetailActions
import com.fahrnerlabs.nomadtrack.profile.PersonalDocumentDetailContent
import com.fahrnerlabs.nomadtrack.profile.PersonalDocumentDetailState
import com.fahrnerlabs.nomadtrack.profile.PersonalDocumentEditorContent
import com.fahrnerlabs.nomadtrack.ui.screens.ProfileScreen
import java.util.Locale
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private fun documentProfileContent(
    stateName: String,
    fileStore: EvidenceFileStore,
): @Composable () -> Unit = {
    when (stateName) {
        "document_detail_default" -> PersonalDocumentDetailContent(
            state = PersonalDocumentDetailState(
                document = RecordSampleData.document(),
                evidence = RecordSampleData.documentEvidence(),
                fileStore = fileStore,
                now = RecordSampleData.now,
            ),
            actions = PersonalDocumentDetailActions(),
        )
        "document_detail_warning" -> PersonalDocumentDetailContent(
            state = PersonalDocumentDetailState(
                document = RecordSampleData.document(validDays = 120),
                evidence = emptyList(),
                fileStore = fileStore,
                now = RecordSampleData.now,
            ),
            actions = PersonalDocumentDetailActions(),
        )
        "document_detail_danger" -> PersonalDocumentDetailContent(
            state = PersonalDocumentDetailState(
                document = RecordSampleData.document(validDays = 60),
                evidence = emptyList(),
                fileStore = fileStore,
                now = RecordSampleData.now,
            ),
            actions = PersonalDocumentDetailActions(),
        )
        "document_detail_loading" -> PersonalDocumentDetailContent(
            state = PersonalDocumentDetailState(
                document = null,
                isLoading = true,
                fileStore = fileStore,
                now = RecordSampleData.now,
            ),
            actions = PersonalDocumentDetailActions(),
        )
        "document_detail_not_found" -> PersonalDocumentDetailContent(
            state = PersonalDocumentDetailState(
                document = null,
                isLoading = false,
                fileStore = fileStore,
                now = RecordSampleData.now,
            ),
            actions = PersonalDocumentDetailActions(),
        )
        "document_detail_no_attachments" -> PersonalDocumentDetailContent(
            state = PersonalDocumentDetailState(
                document = RecordSampleData.document(),
                evidence = emptyList(),
                fileStore = fileStore,
                now = RecordSampleData.now,
            ),
            actions = PersonalDocumentDetailActions(),
        )
        "document_editor_add" -> PersonalDocumentEditorContent(
            initial = RecordSampleData.documentAddFields,
            isEditing = false,
            saving = false,
            errorMessage = null,
            onBack = {},
            onSave = {},
        )
        "document_editor_edit" -> PersonalDocumentEditorContent(
            initial = RecordSampleData.documentEditFields,
            isEditing = true,
            saving = false,
            errorMessage = null,
            onBack = {},
            onSave = {},
        )
        "document_editor_errors" -> PersonalDocumentEditorContent(
            initial = RecordSampleData.documentAddFields,
            isEditing = false,
            saving = false,
            errorMessage = null,
            onBack = {},
            onSave = {},
        )
        "profile_default" -> ProfileScreen(
            state = ScreenshotSampleData.profileState,
            actions = RecordSampleData.profileActions,
        )
        "profile_empty" -> ProfileScreen(
            state = ScreenshotSampleData.profileEmptyState,
            actions = RecordSampleData.profileActions,
        )
        "profile_loading" -> ProfileScreen(
            state = ScreenshotSampleData.profileLoadingState,
            actions = RecordSampleData.profileActions,
        )
        else -> error("unknown document/profile state $stateName")
    }
}

private fun fileStore(): EvidenceFileStore =
    EvidenceFileStore(RuntimeEnvironment.getApplication()).also {
        RecordSampleData.seedEvidenceFiles(it)
    }

private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.clickDocumentSave(stateName: String) {
    if (stateName == "document_editor_errors") onNodeWithTag("document_save_button").performClick()
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class Rc3DocumentProfileEnScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()
    private lateinit var previous: Pair<java.util.TimeZone, Locale>
    private val store by lazy { fileStore() }

    @Before
    fun pin() {
        previous = pinGoldenLocale(Locale.US)
    }

    @After
    fun restore() {
        restoreGoldenLocale(previous)
    }

    private fun capture(fileName: String, dark: Boolean, scale: Float, stateName: String) {
        composeRule.captureFah722Golden(
            fileName = fileName,
            darkTheme = dark,
            fontScale = scale,
            beforeCapture = { composeRule.clickDocumentSave(stateName) },
        ) {
            documentProfileContent(stateName, store)()
        }
    }

    @Test
    fun DocumentDetailDefault_En_Default_Light() = capture(
        "document_detail_default_en_default_light",
        false,
        1f,
        "document_detail_default",
    )

    @Test
    fun DocumentDetailDefault_En_Default_Dark() = capture(
        "document_detail_default_en_default_dark",
        true,
        1f,
        "document_detail_default",
    )

    @Test
    fun DocumentDetailDefault_En_Large_Light() = capture(
        "document_detail_default_en_large_light",
        false,
        2f,
        "document_detail_default",
    )

    @Test
    fun DocumentDetailDefault_En_Large_Dark() = capture(
        "document_detail_default_en_large_dark",
        true,
        2f,
        "document_detail_default",
    )

    @Test
    fun DocumentDetailWarning_En_Default_Light() = capture(
        "document_detail_warning_en_default_light",
        false,
        1f,
        "document_detail_warning",
    )

    @Test
    fun DocumentDetailWarning_En_Default_Dark() = capture(
        "document_detail_warning_en_default_dark",
        true,
        1f,
        "document_detail_warning",
    )

    @Test
    fun DocumentDetailWarning_En_Large_Light() = capture(
        "document_detail_warning_en_large_light",
        false,
        2f,
        "document_detail_warning",
    )

    @Test
    fun DocumentDetailWarning_En_Large_Dark() = capture(
        "document_detail_warning_en_large_dark",
        true,
        2f,
        "document_detail_warning",
    )

    @Test
    fun DocumentDetailDanger_En_Default_Light() = capture(
        "document_detail_danger_en_default_light",
        false,
        1f,
        "document_detail_danger",
    )

    @Test
    fun DocumentDetailDanger_En_Default_Dark() = capture(
        "document_detail_danger_en_default_dark",
        true,
        1f,
        "document_detail_danger",
    )

    @Test
    fun DocumentDetailDanger_En_Large_Light() = capture(
        "document_detail_danger_en_large_light",
        false,
        2f,
        "document_detail_danger",
    )

    @Test
    fun DocumentDetailDanger_En_Large_Dark() = capture(
        "document_detail_danger_en_large_dark",
        true,
        2f,
        "document_detail_danger",
    )

    @Test
    fun DocumentDetailLoading_En_Default_Light() = capture(
        "document_detail_loading_en_default_light",
        false,
        1f,
        "document_detail_loading",
    )

    @Test
    fun DocumentDetailLoading_En_Default_Dark() = capture(
        "document_detail_loading_en_default_dark",
        true,
        1f,
        "document_detail_loading",
    )

    @Test
    fun DocumentDetailLoading_En_Large_Light() = capture(
        "document_detail_loading_en_large_light",
        false,
        2f,
        "document_detail_loading",
    )

    @Test
    fun DocumentDetailLoading_En_Large_Dark() = capture(
        "document_detail_loading_en_large_dark",
        true,
        2f,
        "document_detail_loading",
    )

    @Test
    fun DocumentDetailNotFound_En_Default_Light() = capture(
        "document_detail_not_found_en_default_light",
        false,
        1f,
        "document_detail_not_found",
    )

    @Test
    fun DocumentDetailNotFound_En_Default_Dark() = capture(
        "document_detail_not_found_en_default_dark",
        true,
        1f,
        "document_detail_not_found",
    )

    @Test
    fun DocumentDetailNotFound_En_Large_Light() = capture(
        "document_detail_not_found_en_large_light",
        false,
        2f,
        "document_detail_not_found",
    )

    @Test
    fun DocumentDetailNotFound_En_Large_Dark() = capture(
        "document_detail_not_found_en_large_dark",
        true,
        2f,
        "document_detail_not_found",
    )

    @Test
    fun DocumentDetailNoAttachments_En_Default_Light() = capture(
        "document_detail_no_attachments_en_default_light",
        false,
        1f,
        "document_detail_no_attachments",
    )

    @Test
    fun DocumentDetailNoAttachments_En_Default_Dark() = capture(
        "document_detail_no_attachments_en_default_dark",
        true,
        1f,
        "document_detail_no_attachments",
    )

    @Test
    fun DocumentDetailNoAttachments_En_Large_Light() = capture(
        "document_detail_no_attachments_en_large_light",
        false,
        2f,
        "document_detail_no_attachments",
    )

    @Test
    fun DocumentDetailNoAttachments_En_Large_Dark() = capture(
        "document_detail_no_attachments_en_large_dark",
        true,
        2f,
        "document_detail_no_attachments",
    )

    @Test
    fun DocumentEditorAdd_En_Default_Light() = capture(
        "document_editor_add_en_default_light",
        false,
        1f,
        "document_editor_add",
    )

    @Test
    fun DocumentEditorAdd_En_Default_Dark() = capture(
        "document_editor_add_en_default_dark",
        true,
        1f,
        "document_editor_add",
    )

    @Test
    fun DocumentEditorAdd_En_Large_Light() = capture(
        "document_editor_add_en_large_light",
        false,
        2f,
        "document_editor_add",
    )

    @Test
    fun DocumentEditorAdd_En_Large_Dark() = capture(
        "document_editor_add_en_large_dark",
        true,
        2f,
        "document_editor_add",
    )

    @Test
    fun DocumentEditorEdit_En_Default_Light() = capture(
        "document_editor_edit_en_default_light",
        false,
        1f,
        "document_editor_edit",
    )

    @Test
    fun DocumentEditorEdit_En_Default_Dark() = capture(
        "document_editor_edit_en_default_dark",
        true,
        1f,
        "document_editor_edit",
    )

    @Test
    fun DocumentEditorEdit_En_Large_Light() = capture(
        "document_editor_edit_en_large_light",
        false,
        2f,
        "document_editor_edit",
    )

    @Test
    fun DocumentEditorEdit_En_Large_Dark() = capture(
        "document_editor_edit_en_large_dark",
        true,
        2f,
        "document_editor_edit",
    )

    @Test
    fun DocumentEditorErrors_En_Default_Light() = capture(
        "document_editor_errors_en_default_light",
        false,
        1f,
        "document_editor_errors",
    )

    @Test
    fun DocumentEditorErrors_En_Default_Dark() = capture(
        "document_editor_errors_en_default_dark",
        true,
        1f,
        "document_editor_errors",
    )

    @Test
    fun DocumentEditorErrors_En_Large_Light() = capture(
        "document_editor_errors_en_large_light",
        false,
        2f,
        "document_editor_errors",
    )

    @Test
    fun DocumentEditorErrors_En_Large_Dark() = capture(
        "document_editor_errors_en_large_dark",
        true,
        2f,
        "document_editor_errors",
    )

    @Test
    fun ProfileDefault_En_Default_Light() = capture(
        "profile_default_en_default_light",
        false,
        1f,
        "profile_default",
    )

    @Test
    fun ProfileDefault_En_Default_Dark() = capture(
        "profile_default_en_default_dark",
        true,
        1f,
        "profile_default",
    )

    @Test
    fun ProfileDefault_En_Large_Light() = capture(
        "profile_default_en_large_light",
        false,
        2f,
        "profile_default",
    )

    @Test
    fun ProfileDefault_En_Large_Dark() = capture(
        "profile_default_en_large_dark",
        true,
        2f,
        "profile_default",
    )

    @Test
    fun ProfileEmpty_En_Default_Light() = capture(
        "profile_empty_en_default_light",
        false,
        1f,
        "profile_empty",
    )

    @Test
    fun ProfileEmpty_En_Default_Dark() = capture(
        "profile_empty_en_default_dark",
        true,
        1f,
        "profile_empty",
    )

    @Test
    fun ProfileEmpty_En_Large_Light() = capture(
        "profile_empty_en_large_light",
        false,
        2f,
        "profile_empty",
    )

    @Test
    fun ProfileEmpty_En_Large_Dark() = capture(
        "profile_empty_en_large_dark",
        true,
        2f,
        "profile_empty",
    )

    @Test
    fun ProfileLoading_En_Default_Light() = capture(
        "profile_loading_en_default_light",
        false,
        1f,
        "profile_loading",
    )

    @Test
    fun ProfileLoading_En_Default_Dark() = capture(
        "profile_loading_en_default_dark",
        true,
        1f,
        "profile_loading",
    )

    @Test
    fun ProfileLoading_En_Large_Light() = capture(
        "profile_loading_en_large_light",
        false,
        2f,
        "profile_loading",
    )

    @Test
    fun ProfileLoading_En_Large_Dark() = capture(
        "profile_loading_en_large_dark",
        true,
        2f,
        "profile_loading",
    )

}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-rDE-w411dp-h891dp-420dpi", application = Application::class)
class Rc3DocumentProfileDeScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()
    private lateinit var previous: Pair<java.util.TimeZone, Locale>
    private val store by lazy { fileStore() }

    @Before
    fun pin() {
        previous = pinGoldenLocale(Locale.GERMANY)
    }

    @After
    fun restore() {
        restoreGoldenLocale(previous)
    }

    private fun capture(fileName: String, dark: Boolean, scale: Float, stateName: String) {
        composeRule.captureFah722Golden(
            fileName = fileName,
            darkTheme = dark,
            fontScale = scale,
            beforeCapture = { composeRule.clickDocumentSave(stateName) },
        ) {
            documentProfileContent(stateName, store)()
        }
    }

    @Test
    fun DocumentDetailDefault_De_Default_Light() = capture(
        "document_detail_default_de_default_light",
        false,
        1f,
        "document_detail_default",
    )

    @Test
    fun DocumentDetailDefault_De_Default_Dark() = capture(
        "document_detail_default_de_default_dark",
        true,
        1f,
        "document_detail_default",
    )

    @Test
    fun DocumentDetailDefault_De_Large_Light() = capture(
        "document_detail_default_de_large_light",
        false,
        2f,
        "document_detail_default",
    )

    @Test
    fun DocumentDetailDefault_De_Large_Dark() = capture(
        "document_detail_default_de_large_dark",
        true,
        2f,
        "document_detail_default",
    )

    @Test
    fun DocumentDetailWarning_De_Default_Light() = capture(
        "document_detail_warning_de_default_light",
        false,
        1f,
        "document_detail_warning",
    )

    @Test
    fun DocumentDetailWarning_De_Default_Dark() = capture(
        "document_detail_warning_de_default_dark",
        true,
        1f,
        "document_detail_warning",
    )

    @Test
    fun DocumentDetailWarning_De_Large_Light() = capture(
        "document_detail_warning_de_large_light",
        false,
        2f,
        "document_detail_warning",
    )

    @Test
    fun DocumentDetailWarning_De_Large_Dark() = capture(
        "document_detail_warning_de_large_dark",
        true,
        2f,
        "document_detail_warning",
    )

    @Test
    fun DocumentDetailDanger_De_Default_Light() = capture(
        "document_detail_danger_de_default_light",
        false,
        1f,
        "document_detail_danger",
    )

    @Test
    fun DocumentDetailDanger_De_Default_Dark() = capture(
        "document_detail_danger_de_default_dark",
        true,
        1f,
        "document_detail_danger",
    )

    @Test
    fun DocumentDetailDanger_De_Large_Light() = capture(
        "document_detail_danger_de_large_light",
        false,
        2f,
        "document_detail_danger",
    )

    @Test
    fun DocumentDetailDanger_De_Large_Dark() = capture(
        "document_detail_danger_de_large_dark",
        true,
        2f,
        "document_detail_danger",
    )

    @Test
    fun DocumentDetailLoading_De_Default_Light() = capture(
        "document_detail_loading_de_default_light",
        false,
        1f,
        "document_detail_loading",
    )

    @Test
    fun DocumentDetailLoading_De_Default_Dark() = capture(
        "document_detail_loading_de_default_dark",
        true,
        1f,
        "document_detail_loading",
    )

    @Test
    fun DocumentDetailLoading_De_Large_Light() = capture(
        "document_detail_loading_de_large_light",
        false,
        2f,
        "document_detail_loading",
    )

    @Test
    fun DocumentDetailLoading_De_Large_Dark() = capture(
        "document_detail_loading_de_large_dark",
        true,
        2f,
        "document_detail_loading",
    )

    @Test
    fun DocumentDetailNotFound_De_Default_Light() = capture(
        "document_detail_not_found_de_default_light",
        false,
        1f,
        "document_detail_not_found",
    )

    @Test
    fun DocumentDetailNotFound_De_Default_Dark() = capture(
        "document_detail_not_found_de_default_dark",
        true,
        1f,
        "document_detail_not_found",
    )

    @Test
    fun DocumentDetailNotFound_De_Large_Light() = capture(
        "document_detail_not_found_de_large_light",
        false,
        2f,
        "document_detail_not_found",
    )

    @Test
    fun DocumentDetailNotFound_De_Large_Dark() = capture(
        "document_detail_not_found_de_large_dark",
        true,
        2f,
        "document_detail_not_found",
    )

    @Test
    fun DocumentDetailNoAttachments_De_Default_Light() = capture(
        "document_detail_no_attachments_de_default_light",
        false,
        1f,
        "document_detail_no_attachments",
    )

    @Test
    fun DocumentDetailNoAttachments_De_Default_Dark() = capture(
        "document_detail_no_attachments_de_default_dark",
        true,
        1f,
        "document_detail_no_attachments",
    )

    @Test
    fun DocumentDetailNoAttachments_De_Large_Light() = capture(
        "document_detail_no_attachments_de_large_light",
        false,
        2f,
        "document_detail_no_attachments",
    )

    @Test
    fun DocumentDetailNoAttachments_De_Large_Dark() = capture(
        "document_detail_no_attachments_de_large_dark",
        true,
        2f,
        "document_detail_no_attachments",
    )

    @Test
    fun DocumentEditorAdd_De_Default_Light() = capture(
        "document_editor_add_de_default_light",
        false,
        1f,
        "document_editor_add",
    )

    @Test
    fun DocumentEditorAdd_De_Default_Dark() = capture(
        "document_editor_add_de_default_dark",
        true,
        1f,
        "document_editor_add",
    )

    @Test
    fun DocumentEditorAdd_De_Large_Light() = capture(
        "document_editor_add_de_large_light",
        false,
        2f,
        "document_editor_add",
    )

    @Test
    fun DocumentEditorAdd_De_Large_Dark() = capture(
        "document_editor_add_de_large_dark",
        true,
        2f,
        "document_editor_add",
    )

    @Test
    fun DocumentEditorEdit_De_Default_Light() = capture(
        "document_editor_edit_de_default_light",
        false,
        1f,
        "document_editor_edit",
    )

    @Test
    fun DocumentEditorEdit_De_Default_Dark() = capture(
        "document_editor_edit_de_default_dark",
        true,
        1f,
        "document_editor_edit",
    )

    @Test
    fun DocumentEditorEdit_De_Large_Light() = capture(
        "document_editor_edit_de_large_light",
        false,
        2f,
        "document_editor_edit",
    )

    @Test
    fun DocumentEditorEdit_De_Large_Dark() = capture(
        "document_editor_edit_de_large_dark",
        true,
        2f,
        "document_editor_edit",
    )

    @Test
    fun DocumentEditorErrors_De_Default_Light() = capture(
        "document_editor_errors_de_default_light",
        false,
        1f,
        "document_editor_errors",
    )

    @Test
    fun DocumentEditorErrors_De_Default_Dark() = capture(
        "document_editor_errors_de_default_dark",
        true,
        1f,
        "document_editor_errors",
    )

    @Test
    fun DocumentEditorErrors_De_Large_Light() = capture(
        "document_editor_errors_de_large_light",
        false,
        2f,
        "document_editor_errors",
    )

    @Test
    fun DocumentEditorErrors_De_Large_Dark() = capture(
        "document_editor_errors_de_large_dark",
        true,
        2f,
        "document_editor_errors",
    )

    @Test
    fun ProfileDefault_De_Default_Light() = capture(
        "profile_default_de_default_light",
        false,
        1f,
        "profile_default",
    )

    @Test
    fun ProfileDefault_De_Default_Dark() = capture(
        "profile_default_de_default_dark",
        true,
        1f,
        "profile_default",
    )

    @Test
    fun ProfileDefault_De_Large_Light() = capture(
        "profile_default_de_large_light",
        false,
        2f,
        "profile_default",
    )

    @Test
    fun ProfileDefault_De_Large_Dark() = capture(
        "profile_default_de_large_dark",
        true,
        2f,
        "profile_default",
    )

    @Test
    fun ProfileEmpty_De_Default_Light() = capture(
        "profile_empty_de_default_light",
        false,
        1f,
        "profile_empty",
    )

    @Test
    fun ProfileEmpty_De_Default_Dark() = capture(
        "profile_empty_de_default_dark",
        true,
        1f,
        "profile_empty",
    )

    @Test
    fun ProfileEmpty_De_Large_Light() = capture(
        "profile_empty_de_large_light",
        false,
        2f,
        "profile_empty",
    )

    @Test
    fun ProfileEmpty_De_Large_Dark() = capture(
        "profile_empty_de_large_dark",
        true,
        2f,
        "profile_empty",
    )

    @Test
    fun ProfileLoading_De_Default_Light() = capture(
        "profile_loading_de_default_light",
        false,
        1f,
        "profile_loading",
    )

    @Test
    fun ProfileLoading_De_Default_Dark() = capture(
        "profile_loading_de_default_dark",
        true,
        1f,
        "profile_loading",
    )

    @Test
    fun ProfileLoading_De_Large_Light() = capture(
        "profile_loading_de_large_light",
        false,
        2f,
        "profile_loading",
    )

    @Test
    fun ProfileLoading_De_Large_Dark() = capture(
        "profile_loading_de_large_dark",
        true,
        2f,
        "profile_loading",
    )

}
