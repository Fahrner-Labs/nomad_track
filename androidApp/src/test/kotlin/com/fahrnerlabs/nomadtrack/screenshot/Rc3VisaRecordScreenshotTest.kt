package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.visa.VisaDetailActions
import com.fahrnerlabs.nomadtrack.visa.VisaDetailContent
import com.fahrnerlabs.nomadtrack.visa.VisaDetailState
import com.fahrnerlabs.nomadtrack.visa.VisaEditorContent
import java.util.Locale
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private fun visaRecordContent(
    stateName: String,
    fileStore: EvidenceFileStore,
): @Composable () -> Unit = {
    when (stateName) {
        "visa_detail_default" -> VisaDetailContent(
            state = VisaDetailState(
                visa = RecordSampleData.visa(),
                evidence = RecordSampleData.visaEvidence(),
                fileStore = fileStore,
                now = RecordSampleData.now,
            ),
            actions = VisaDetailActions(),
        )
        "visa_detail_warning" -> VisaDetailContent(
            state = VisaDetailState(
                visa = RecordSampleData.visa(validDays = 10),
                evidence = emptyList(),
                fileStore = fileStore,
                now = RecordSampleData.now,
            ),
            actions = VisaDetailActions(),
        )
        "visa_detail_danger" -> VisaDetailContent(
            state = VisaDetailState(
                visa = RecordSampleData.visa(validDays = -5),
                evidence = emptyList(),
                fileStore = fileStore,
                now = RecordSampleData.now,
            ),
            actions = VisaDetailActions(),
        )
        "visa_detail_loading" -> VisaDetailContent(
            state = VisaDetailState(
                visa = null,
                isLoading = true,
                fileStore = fileStore,
                now = RecordSampleData.now,
            ),
            actions = VisaDetailActions(),
        )
        "visa_detail_not_found" -> VisaDetailContent(
            state = VisaDetailState(
                visa = null,
                isLoading = false,
                fileStore = fileStore,
                now = RecordSampleData.now,
            ),
            actions = VisaDetailActions(),
        )
        "visa_detail_no_attachments" -> VisaDetailContent(
            state = VisaDetailState(
                visa = RecordSampleData.visa(),
                evidence = emptyList(),
                fileStore = fileStore,
                now = RecordSampleData.now,
            ),
            actions = VisaDetailActions(),
        )
        "visa_editor_add" -> VisaEditorContent(
            initial = RecordSampleData.visaAddFields,
            isEditing = false,
            saving = false,
            errorMessage = null,
            onBack = {},
            onSave = {},
        )
        "visa_editor_edit" -> VisaEditorContent(
            initial = RecordSampleData.visaEditFields,
            isEditing = true,
            saving = false,
            errorMessage = null,
            onBack = {},
            onSave = {},
        )
        "visa_editor_errors" -> VisaEditorContent(
            initial = RecordSampleData.visaAddFields,
            isEditing = false,
            saving = false,
            errorMessage = null,
            onBack = {},
            onSave = {},
        )
        else -> error("unknown visa state $stateName")
    }
}

private fun fileStore(): EvidenceFileStore =
    EvidenceFileStore(RuntimeEnvironment.getApplication()).also {
        RecordSampleData.seedEvidenceFiles(it)
    }

private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.clickVisaSave(stateName: String) {
    if (stateName == "visa_editor_errors") onNodeWithTag("visa_save_button").performClick()
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class Rc3VisaRecordEnScreenshotTest {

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
            beforeCapture = { composeRule.clickVisaSave(stateName) },
        ) {
            visaRecordContent(stateName, store)()
        }
    }

    @Test
    fun VisaDetailDefault_En_Default_Light() = capture(
        "visa_detail_default_en_default_light",
        false,
        1f,
        "visa_detail_default",
    )

    @Test
    fun VisaDetailDefault_En_Default_Dark() = capture(
        "visa_detail_default_en_default_dark",
        true,
        1f,
        "visa_detail_default",
    )

    @Test
    fun VisaDetailDefault_En_Large_Light() = capture(
        "visa_detail_default_en_large_light",
        false,
        2f,
        "visa_detail_default",
    )

    @Test
    fun VisaDetailDefault_En_Large_Dark() = capture(
        "visa_detail_default_en_large_dark",
        true,
        2f,
        "visa_detail_default",
    )

    @Test
    fun VisaDetailWarning_En_Default_Light() = capture(
        "visa_detail_warning_en_default_light",
        false,
        1f,
        "visa_detail_warning",
    )

    @Test
    fun VisaDetailWarning_En_Default_Dark() = capture(
        "visa_detail_warning_en_default_dark",
        true,
        1f,
        "visa_detail_warning",
    )

    @Test
    fun VisaDetailWarning_En_Large_Light() = capture(
        "visa_detail_warning_en_large_light",
        false,
        2f,
        "visa_detail_warning",
    )

    @Test
    fun VisaDetailWarning_En_Large_Dark() = capture(
        "visa_detail_warning_en_large_dark",
        true,
        2f,
        "visa_detail_warning",
    )

    @Test
    fun VisaDetailDanger_En_Default_Light() = capture(
        "visa_detail_danger_en_default_light",
        false,
        1f,
        "visa_detail_danger",
    )

    @Test
    fun VisaDetailDanger_En_Default_Dark() = capture(
        "visa_detail_danger_en_default_dark",
        true,
        1f,
        "visa_detail_danger",
    )

    @Test
    fun VisaDetailDanger_En_Large_Light() = capture(
        "visa_detail_danger_en_large_light",
        false,
        2f,
        "visa_detail_danger",
    )

    @Test
    fun VisaDetailDanger_En_Large_Dark() = capture(
        "visa_detail_danger_en_large_dark",
        true,
        2f,
        "visa_detail_danger",
    )

    @Test
    fun VisaDetailLoading_En_Default_Light() = capture(
        "visa_detail_loading_en_default_light",
        false,
        1f,
        "visa_detail_loading",
    )

    @Test
    fun VisaDetailLoading_En_Default_Dark() = capture(
        "visa_detail_loading_en_default_dark",
        true,
        1f,
        "visa_detail_loading",
    )

    @Test
    fun VisaDetailLoading_En_Large_Light() = capture(
        "visa_detail_loading_en_large_light",
        false,
        2f,
        "visa_detail_loading",
    )

    @Test
    fun VisaDetailLoading_En_Large_Dark() = capture(
        "visa_detail_loading_en_large_dark",
        true,
        2f,
        "visa_detail_loading",
    )

    @Test
    fun VisaDetailNotFound_En_Default_Light() = capture(
        "visa_detail_not_found_en_default_light",
        false,
        1f,
        "visa_detail_not_found",
    )

    @Test
    fun VisaDetailNotFound_En_Default_Dark() = capture(
        "visa_detail_not_found_en_default_dark",
        true,
        1f,
        "visa_detail_not_found",
    )

    @Test
    fun VisaDetailNotFound_En_Large_Light() = capture(
        "visa_detail_not_found_en_large_light",
        false,
        2f,
        "visa_detail_not_found",
    )

    @Test
    fun VisaDetailNotFound_En_Large_Dark() = capture(
        "visa_detail_not_found_en_large_dark",
        true,
        2f,
        "visa_detail_not_found",
    )

    @Test
    fun VisaDetailNoAttachments_En_Default_Light() = capture(
        "visa_detail_no_attachments_en_default_light",
        false,
        1f,
        "visa_detail_no_attachments",
    )

    @Test
    fun VisaDetailNoAttachments_En_Default_Dark() = capture(
        "visa_detail_no_attachments_en_default_dark",
        true,
        1f,
        "visa_detail_no_attachments",
    )

    @Test
    fun VisaDetailNoAttachments_En_Large_Light() = capture(
        "visa_detail_no_attachments_en_large_light",
        false,
        2f,
        "visa_detail_no_attachments",
    )

    @Test
    fun VisaDetailNoAttachments_En_Large_Dark() = capture(
        "visa_detail_no_attachments_en_large_dark",
        true,
        2f,
        "visa_detail_no_attachments",
    )

    @Test
    fun VisaEditorAdd_En_Default_Light() = capture(
        "visa_editor_add_en_default_light",
        false,
        1f,
        "visa_editor_add",
    )

    @Test
    fun VisaEditorAdd_En_Default_Dark() = capture(
        "visa_editor_add_en_default_dark",
        true,
        1f,
        "visa_editor_add",
    )

    @Test
    fun VisaEditorAdd_En_Large_Light() = capture(
        "visa_editor_add_en_large_light",
        false,
        2f,
        "visa_editor_add",
    )

    @Test
    fun VisaEditorAdd_En_Large_Dark() = capture(
        "visa_editor_add_en_large_dark",
        true,
        2f,
        "visa_editor_add",
    )

    @Test
    fun VisaEditorEdit_En_Default_Light() = capture(
        "visa_editor_edit_en_default_light",
        false,
        1f,
        "visa_editor_edit",
    )

    @Test
    fun VisaEditorEdit_En_Default_Dark() = capture(
        "visa_editor_edit_en_default_dark",
        true,
        1f,
        "visa_editor_edit",
    )

    @Test
    fun VisaEditorEdit_En_Large_Light() = capture(
        "visa_editor_edit_en_large_light",
        false,
        2f,
        "visa_editor_edit",
    )

    @Test
    fun VisaEditorEdit_En_Large_Dark() = capture(
        "visa_editor_edit_en_large_dark",
        true,
        2f,
        "visa_editor_edit",
    )

    @Test
    fun VisaEditorErrors_En_Default_Light() = capture(
        "visa_editor_errors_en_default_light",
        false,
        1f,
        "visa_editor_errors",
    )

    @Test
    fun VisaEditorErrors_En_Default_Dark() = capture(
        "visa_editor_errors_en_default_dark",
        true,
        1f,
        "visa_editor_errors",
    )

    @Test
    fun VisaEditorErrors_En_Large_Light() = capture(
        "visa_editor_errors_en_large_light",
        false,
        2f,
        "visa_editor_errors",
    )

    @Test
    fun VisaEditorErrors_En_Large_Dark() = capture(
        "visa_editor_errors_en_large_dark",
        true,
        2f,
        "visa_editor_errors",
    )

}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-rDE-w411dp-h891dp-420dpi", application = Application::class)
class Rc3VisaRecordDeScreenshotTest {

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
            beforeCapture = { composeRule.clickVisaSave(stateName) },
        ) {
            visaRecordContent(stateName, store)()
        }
    }

    @Test
    fun VisaDetailDefault_De_Default_Light() = capture(
        "visa_detail_default_de_default_light",
        false,
        1f,
        "visa_detail_default",
    )

    @Test
    fun VisaDetailDefault_De_Default_Dark() = capture(
        "visa_detail_default_de_default_dark",
        true,
        1f,
        "visa_detail_default",
    )

    @Test
    fun VisaDetailDefault_De_Large_Light() = capture(
        "visa_detail_default_de_large_light",
        false,
        2f,
        "visa_detail_default",
    )

    @Test
    fun VisaDetailDefault_De_Large_Dark() = capture(
        "visa_detail_default_de_large_dark",
        true,
        2f,
        "visa_detail_default",
    )

    @Test
    fun VisaDetailWarning_De_Default_Light() = capture(
        "visa_detail_warning_de_default_light",
        false,
        1f,
        "visa_detail_warning",
    )

    @Test
    fun VisaDetailWarning_De_Default_Dark() = capture(
        "visa_detail_warning_de_default_dark",
        true,
        1f,
        "visa_detail_warning",
    )

    @Test
    fun VisaDetailWarning_De_Large_Light() = capture(
        "visa_detail_warning_de_large_light",
        false,
        2f,
        "visa_detail_warning",
    )

    @Test
    fun VisaDetailWarning_De_Large_Dark() = capture(
        "visa_detail_warning_de_large_dark",
        true,
        2f,
        "visa_detail_warning",
    )

    @Test
    fun VisaDetailDanger_De_Default_Light() = capture(
        "visa_detail_danger_de_default_light",
        false,
        1f,
        "visa_detail_danger",
    )

    @Test
    fun VisaDetailDanger_De_Default_Dark() = capture(
        "visa_detail_danger_de_default_dark",
        true,
        1f,
        "visa_detail_danger",
    )

    @Test
    fun VisaDetailDanger_De_Large_Light() = capture(
        "visa_detail_danger_de_large_light",
        false,
        2f,
        "visa_detail_danger",
    )

    @Test
    fun VisaDetailDanger_De_Large_Dark() = capture(
        "visa_detail_danger_de_large_dark",
        true,
        2f,
        "visa_detail_danger",
    )

    @Test
    fun VisaDetailLoading_De_Default_Light() = capture(
        "visa_detail_loading_de_default_light",
        false,
        1f,
        "visa_detail_loading",
    )

    @Test
    fun VisaDetailLoading_De_Default_Dark() = capture(
        "visa_detail_loading_de_default_dark",
        true,
        1f,
        "visa_detail_loading",
    )

    @Test
    fun VisaDetailLoading_De_Large_Light() = capture(
        "visa_detail_loading_de_large_light",
        false,
        2f,
        "visa_detail_loading",
    )

    @Test
    fun VisaDetailLoading_De_Large_Dark() = capture(
        "visa_detail_loading_de_large_dark",
        true,
        2f,
        "visa_detail_loading",
    )

    @Test
    fun VisaDetailNotFound_De_Default_Light() = capture(
        "visa_detail_not_found_de_default_light",
        false,
        1f,
        "visa_detail_not_found",
    )

    @Test
    fun VisaDetailNotFound_De_Default_Dark() = capture(
        "visa_detail_not_found_de_default_dark",
        true,
        1f,
        "visa_detail_not_found",
    )

    @Test
    fun VisaDetailNotFound_De_Large_Light() = capture(
        "visa_detail_not_found_de_large_light",
        false,
        2f,
        "visa_detail_not_found",
    )

    @Test
    fun VisaDetailNotFound_De_Large_Dark() = capture(
        "visa_detail_not_found_de_large_dark",
        true,
        2f,
        "visa_detail_not_found",
    )

    @Test
    fun VisaDetailNoAttachments_De_Default_Light() = capture(
        "visa_detail_no_attachments_de_default_light",
        false,
        1f,
        "visa_detail_no_attachments",
    )

    @Test
    fun VisaDetailNoAttachments_De_Default_Dark() = capture(
        "visa_detail_no_attachments_de_default_dark",
        true,
        1f,
        "visa_detail_no_attachments",
    )

    @Test
    fun VisaDetailNoAttachments_De_Large_Light() = capture(
        "visa_detail_no_attachments_de_large_light",
        false,
        2f,
        "visa_detail_no_attachments",
    )

    @Test
    fun VisaDetailNoAttachments_De_Large_Dark() = capture(
        "visa_detail_no_attachments_de_large_dark",
        true,
        2f,
        "visa_detail_no_attachments",
    )

    @Test
    fun VisaEditorAdd_De_Default_Light() = capture(
        "visa_editor_add_de_default_light",
        false,
        1f,
        "visa_editor_add",
    )

    @Test
    fun VisaEditorAdd_De_Default_Dark() = capture(
        "visa_editor_add_de_default_dark",
        true,
        1f,
        "visa_editor_add",
    )

    @Test
    fun VisaEditorAdd_De_Large_Light() = capture(
        "visa_editor_add_de_large_light",
        false,
        2f,
        "visa_editor_add",
    )

    @Test
    fun VisaEditorAdd_De_Large_Dark() = capture(
        "visa_editor_add_de_large_dark",
        true,
        2f,
        "visa_editor_add",
    )

    @Test
    fun VisaEditorEdit_De_Default_Light() = capture(
        "visa_editor_edit_de_default_light",
        false,
        1f,
        "visa_editor_edit",
    )

    @Test
    fun VisaEditorEdit_De_Default_Dark() = capture(
        "visa_editor_edit_de_default_dark",
        true,
        1f,
        "visa_editor_edit",
    )

    @Test
    fun VisaEditorEdit_De_Large_Light() = capture(
        "visa_editor_edit_de_large_light",
        false,
        2f,
        "visa_editor_edit",
    )

    @Test
    fun VisaEditorEdit_De_Large_Dark() = capture(
        "visa_editor_edit_de_large_dark",
        true,
        2f,
        "visa_editor_edit",
    )

    @Test
    fun VisaEditorErrors_De_Default_Light() = capture(
        "visa_editor_errors_de_default_light",
        false,
        1f,
        "visa_editor_errors",
    )

    @Test
    fun VisaEditorErrors_De_Default_Dark() = capture(
        "visa_editor_errors_de_default_dark",
        true,
        1f,
        "visa_editor_errors",
    )

    @Test
    fun VisaEditorErrors_De_Large_Light() = capture(
        "visa_editor_errors_de_large_light",
        false,
        2f,
        "visa_editor_errors",
    )

    @Test
    fun VisaEditorErrors_De_Large_Dark() = capture(
        "visa_editor_errors_de_large_dark",
        true,
        2f,
        "visa_editor_errors",
    )

}
