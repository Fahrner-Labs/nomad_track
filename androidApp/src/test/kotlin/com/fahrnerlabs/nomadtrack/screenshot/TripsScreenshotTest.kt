package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.planner.PlannedTripEditorActions
import com.fahrnerlabs.nomadtrack.planner.PlannedTripEditorContent
import com.fahrnerlabs.nomadtrack.planner.PlannedTripEditorState
import com.fahrnerlabs.nomadtrack.planner.PlannerScreen
import com.fahrnerlabs.nomadtrack.planner.PlannerScreenActions
import com.fahrnerlabs.nomadtrack.ui.model.PlannerSampleData
import com.fahrnerlabs.nomadtrack.ui.model.PlannerUiState
import com.fahrnerlabs.nomadtrack.ui.model.TripEditorPreviewUi
import com.fahrnerlabs.nomadtrack.ui.model.TripEditorSampleData
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.viewmodel.PlannedTripInitial
import com.github.takahirom.roborazzi.captureRoboImage
import java.util.Locale
import java.util.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val tripsStates: List<Pair<String, PlannerUiState>> = listOf(
    "default" to PlannerSampleData.defaultState,
    "calm" to PlannerSampleData.calmState,
    "over" to PlannerSampleData.overState,
    "overlap" to PlannerSampleData.overlapState,
    "no_data" to PlannerSampleData.noDataState,
    "empty" to PlannerSampleData.emptyState,
    "loading" to PlannerSampleData.loadingState,
)

private fun tripsContent(state: PlannerUiState): @Composable () -> Unit = {
    PlannerScreen(
        state = state,
        actions = PlannerScreenActions(
            onAddTrip = {},
            onTripClick = {},
            onVisaClick = {},
            onProfileClick = {},
            onSettingsClick = {},
        ),
    )
}

private data class EditorGoldenState(
    val name: String,
    val initial: PlannedTripInitial,
    val preview: TripEditorPreviewUi,
    val isEditing: Boolean = false,
)

private val editorStates: List<EditorGoldenState> = listOf(
    EditorGoldenState("default", TripEditorSampleData.addInitial, TripEditorSampleData.defaultPreview),
    EditorGoldenState("ok", TripEditorSampleData.okInitial, TripEditorSampleData.okPreview),
    EditorGoldenState("over", TripEditorSampleData.overInitial, TripEditorSampleData.overPreview),
    EditorGoldenState("overlap", TripEditorSampleData.overlapInitial, TripEditorSampleData.overlapPreview),
    EditorGoldenState("no_data", TripEditorSampleData.okInitial, TripEditorSampleData.noDataPreview),
    EditorGoldenState("draft", TripEditorSampleData.blankInitial, TripEditorSampleData.draftPreview),
    EditorGoldenState(
        "edit",
        TripEditorSampleData.editInitial,
        TripEditorSampleData.defaultPreview,
        isEditing = true,
    ),
)

private val fileStore: EvidenceFileStore by lazy {
    EvidenceFileStore(RuntimeEnvironment.getApplication())
}

private fun editorContent(state: EditorGoldenState): @Composable () -> Unit = {
    PlannedTripEditorContent(
        state = PlannedTripEditorState(
            initial = state.initial,
            isEditing = state.isEditing,
            saving = false,
            errorMessage = null,
            evidence = emptyList(),
            evidenceBusy = false,
            graduation = null,
            fileStore = fileStore,
            preview = state.preview,
        ),
        actions = PlannedTripEditorActions(
            onSave = { _, _, _, _, _ -> },
        ),
    )
}

private fun ComposeContentTestRule.captureTripsGolden(
    fileName: String,
    darkTheme: Boolean,
    fontScale: Float,
    content: @Composable () -> Unit,
) {
    setContent {
        val baseDensity = LocalDensity.current
        NomadTrackTheme(darkTheme = darkTheme) {
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
            ) {
                content()
            }
        }
    }
    waitForIdle()
    onRoot().captureRoboImage("$fileName.png")
}

private fun pinLocale(locale: Locale): Pair<TimeZone, Locale> {
    val previousZone = TimeZone.getDefault()
    val previousLocale = Locale.getDefault()
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    Locale.setDefault(locale)
    return previousZone to previousLocale
}

private fun restoreLocale(previous: Pair<TimeZone, Locale>) {
    TimeZone.setDefault(previous.first)
    Locale.setDefault(previous.second)
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class TripsScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previous: Pair<TimeZone, Locale>

    @Before
    fun pin() {
        previous = pinLocale(Locale.US)
    }

    @After
    fun restore() {
        restoreLocale(previous)
    }

    @Test
    fun tripsDefaultEnDefaultLight() = capture("trips_default_en_default_light", false, 1f, "default")
    @Test
    fun tripsDefaultEnDefaultDark() = capture("trips_default_en_default_dark", true, 1f, "default")
    @Test
    fun tripsDefaultEnLargeLight() = capture("trips_default_en_large_light", false, 2f, "default")
    @Test
    fun tripsDefaultEnLargeDark() = capture("trips_default_en_large_dark", true, 2f, "default")

    @Test
    fun tripsCalmEnDefaultLight() = capture("trips_calm_en_default_light", false, 1f, "calm")
    @Test
    fun tripsCalmEnDefaultDark() = capture("trips_calm_en_default_dark", true, 1f, "calm")
    @Test
    fun tripsCalmEnLargeLight() = capture("trips_calm_en_large_light", false, 2f, "calm")
    @Test
    fun tripsCalmEnLargeDark() = capture("trips_calm_en_large_dark", true, 2f, "calm")

    @Test
    fun tripsOverEnDefaultLight() = capture("trips_over_en_default_light", false, 1f, "over")
    @Test
    fun tripsOverEnDefaultDark() = capture("trips_over_en_default_dark", true, 1f, "over")
    @Test
    fun tripsOverEnLargeLight() = capture("trips_over_en_large_light", false, 2f, "over")
    @Test
    fun tripsOverEnLargeDark() = capture("trips_over_en_large_dark", true, 2f, "over")

    @Test
    fun tripsOverlapEnDefaultLight() = capture("trips_overlap_en_default_light", false, 1f, "overlap")
    @Test
    fun tripsOverlapEnDefaultDark() = capture("trips_overlap_en_default_dark", true, 1f, "overlap")
    @Test
    fun tripsOverlapEnLargeLight() = capture("trips_overlap_en_large_light", false, 2f, "overlap")
    @Test
    fun tripsOverlapEnLargeDark() = capture("trips_overlap_en_large_dark", true, 2f, "overlap")

    @Test
    fun tripsNoDataEnDefaultLight() = capture("trips_no_data_en_default_light", false, 1f, "no_data")
    @Test
    fun tripsNoDataEnDefaultDark() = capture("trips_no_data_en_default_dark", true, 1f, "no_data")
    @Test
    fun tripsNoDataEnLargeLight() = capture("trips_no_data_en_large_light", false, 2f, "no_data")
    @Test
    fun tripsNoDataEnLargeDark() = capture("trips_no_data_en_large_dark", true, 2f, "no_data")

    @Test
    fun tripsEmptyEnDefaultLight() = capture("trips_empty_en_default_light", false, 1f, "empty")
    @Test
    fun tripsEmptyEnDefaultDark() = capture("trips_empty_en_default_dark", true, 1f, "empty")
    @Test
    fun tripsEmptyEnLargeLight() = capture("trips_empty_en_large_light", false, 2f, "empty")
    @Test
    fun tripsEmptyEnLargeDark() = capture("trips_empty_en_large_dark", true, 2f, "empty")

    @Test
    fun tripsLoadingEnDefaultLight() = capture("trips_loading_en_default_light", false, 1f, "loading")
    @Test
    fun tripsLoadingEnDefaultDark() = capture("trips_loading_en_default_dark", true, 1f, "loading")
    @Test
    fun tripsLoadingEnLargeLight() = capture("trips_loading_en_large_light", false, 2f, "loading")
    @Test
    fun tripsLoadingEnLargeDark() = capture("trips_loading_en_large_dark", true, 2f, "loading")

    @Test
    fun tripEditorDefaultEnDefaultLight() = captureEditor("trip_default_en_default_light", false, 1f, "default")
    @Test
    fun tripEditorDefaultEnDefaultDark() = captureEditor("trip_default_en_default_dark", true, 1f, "default")
    @Test
    fun tripEditorDefaultEnLargeLight() = captureEditor("trip_default_en_large_light", false, 2f, "default")
    @Test
    fun tripEditorDefaultEnLargeDark() = captureEditor("trip_default_en_large_dark", true, 2f, "default")

    @Test
    fun tripEditorOkEnDefaultLight() = captureEditor("trip_ok_en_default_light", false, 1f, "ok")
    @Test
    fun tripEditorOkEnDefaultDark() = captureEditor("trip_ok_en_default_dark", true, 1f, "ok")
    @Test
    fun tripEditorOkEnLargeLight() = captureEditor("trip_ok_en_large_light", false, 2f, "ok")
    @Test
    fun tripEditorOkEnLargeDark() = captureEditor("trip_ok_en_large_dark", true, 2f, "ok")

    @Test
    fun tripEditorOverEnDefaultLight() = captureEditor("trip_over_en_default_light", false, 1f, "over")
    @Test
    fun tripEditorOverEnDefaultDark() = captureEditor("trip_over_en_default_dark", true, 1f, "over")
    @Test
    fun tripEditorOverEnLargeLight() = captureEditor("trip_over_en_large_light", false, 2f, "over")
    @Test
    fun tripEditorOverEnLargeDark() = captureEditor("trip_over_en_large_dark", true, 2f, "over")

    @Test
    fun tripEditorOverlapEnDefaultLight() = captureEditor("trip_overlap_en_default_light", false, 1f, "overlap")
    @Test
    fun tripEditorOverlapEnDefaultDark() = captureEditor("trip_overlap_en_default_dark", true, 1f, "overlap")
    @Test
    fun tripEditorOverlapEnLargeLight() = captureEditor("trip_overlap_en_large_light", false, 2f, "overlap")
    @Test
    fun tripEditorOverlapEnLargeDark() = captureEditor("trip_overlap_en_large_dark", true, 2f, "overlap")

    @Test
    fun tripEditorNoDataEnDefaultLight() = captureEditor("trip_no_data_en_default_light", false, 1f, "no_data")
    @Test
    fun tripEditorNoDataEnDefaultDark() = captureEditor("trip_no_data_en_default_dark", true, 1f, "no_data")
    @Test
    fun tripEditorNoDataEnLargeLight() = captureEditor("trip_no_data_en_large_light", false, 2f, "no_data")
    @Test
    fun tripEditorNoDataEnLargeDark() = captureEditor("trip_no_data_en_large_dark", true, 2f, "no_data")

    @Test
    fun tripEditorDraftEnDefaultLight() = captureEditor("trip_draft_en_default_light", false, 1f, "draft")
    @Test
    fun tripEditorDraftEnDefaultDark() = captureEditor("trip_draft_en_default_dark", true, 1f, "draft")
    @Test
    fun tripEditorDraftEnLargeLight() = captureEditor("trip_draft_en_large_light", false, 2f, "draft")
    @Test
    fun tripEditorDraftEnLargeDark() = captureEditor("trip_draft_en_large_dark", true, 2f, "draft")

    @Test
    fun tripEditorEditEnDefaultLight() = captureEditor("trip_edit_en_default_light", false, 1f, "edit")
    @Test
    fun tripEditorEditEnDefaultDark() = captureEditor("trip_edit_en_default_dark", true, 1f, "edit")
    @Test
    fun tripEditorEditEnLargeLight() = captureEditor("trip_edit_en_large_light", false, 2f, "edit")
    @Test
    fun tripEditorEditEnLargeDark() = captureEditor("trip_edit_en_large_dark", true, 2f, "edit")

    private fun capture(fileName: String, darkTheme: Boolean, fontScale: Float, stateName: String) {
        val state = tripsStates.first { it.first == stateName }.second
        composeRule.captureTripsGolden(fileName, darkTheme, fontScale, tripsContent(state))
    }

    private fun captureEditor(fileName: String, darkTheme: Boolean, fontScale: Float, stateName: String) {
        val state = editorStates.first { it.name == stateName }
        composeRule.captureTripsGolden(fileName, darkTheme, fontScale, editorContent(state))
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-rDE-w411dp-h891dp-420dpi", application = Application::class)
class TripsScreenshotDeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previous: Pair<TimeZone, Locale>

    @Before
    fun pin() {
        previous = pinLocale(Locale.GERMANY)
    }

    @After
    fun restore() {
        restoreLocale(previous)
    }

    @Test
    fun tripsDefaultDeDefaultLight() = capture("trips_default_de_default_light", false, 1f, "default")
    @Test
    fun tripsDefaultDeDefaultDark() = capture("trips_default_de_default_dark", true, 1f, "default")
    @Test
    fun tripsDefaultDeLargeLight() = capture("trips_default_de_large_light", false, 2f, "default")
    @Test
    fun tripsDefaultDeLargeDark() = capture("trips_default_de_large_dark", true, 2f, "default")

    @Test
    fun tripsCalmDeDefaultLight() = capture("trips_calm_de_default_light", false, 1f, "calm")
    @Test
    fun tripsCalmDeDefaultDark() = capture("trips_calm_de_default_dark", true, 1f, "calm")
    @Test
    fun tripsCalmDeLargeLight() = capture("trips_calm_de_large_light", false, 2f, "calm")
    @Test
    fun tripsCalmDeLargeDark() = capture("trips_calm_de_large_dark", true, 2f, "calm")

    @Test
    fun tripsOverDeDefaultLight() = capture("trips_over_de_default_light", false, 1f, "over")
    @Test
    fun tripsOverDeDefaultDark() = capture("trips_over_de_default_dark", true, 1f, "over")
    @Test
    fun tripsOverDeLargeLight() = capture("trips_over_de_large_light", false, 2f, "over")
    @Test
    fun tripsOverDeLargeDark() = capture("trips_over_de_large_dark", true, 2f, "over")

    @Test
    fun tripsOverlapDeDefaultLight() = capture("trips_overlap_de_default_light", false, 1f, "overlap")
    @Test
    fun tripsOverlapDeDefaultDark() = capture("trips_overlap_de_default_dark", true, 1f, "overlap")
    @Test
    fun tripsOverlapDeLargeLight() = capture("trips_overlap_de_large_light", false, 2f, "overlap")
    @Test
    fun tripsOverlapDeLargeDark() = capture("trips_overlap_de_large_dark", true, 2f, "overlap")

    @Test
    fun tripsNoDataDeDefaultLight() = capture("trips_no_data_de_default_light", false, 1f, "no_data")
    @Test
    fun tripsNoDataDeDefaultDark() = capture("trips_no_data_de_default_dark", true, 1f, "no_data")
    @Test
    fun tripsNoDataDeLargeLight() = capture("trips_no_data_de_large_light", false, 2f, "no_data")
    @Test
    fun tripsNoDataDeLargeDark() = capture("trips_no_data_de_large_dark", true, 2f, "no_data")

    @Test
    fun tripsEmptyDeDefaultLight() = capture("trips_empty_de_default_light", false, 1f, "empty")
    @Test
    fun tripsEmptyDeDefaultDark() = capture("trips_empty_de_default_dark", true, 1f, "empty")
    @Test
    fun tripsEmptyDeLargeLight() = capture("trips_empty_de_large_light", false, 2f, "empty")
    @Test
    fun tripsEmptyDeLargeDark() = capture("trips_empty_de_large_dark", true, 2f, "empty")

    @Test
    fun tripsLoadingDeDefaultLight() = capture("trips_loading_de_default_light", false, 1f, "loading")
    @Test
    fun tripsLoadingDeDefaultDark() = capture("trips_loading_de_default_dark", true, 1f, "loading")
    @Test
    fun tripsLoadingDeLargeLight() = capture("trips_loading_de_large_light", false, 2f, "loading")
    @Test
    fun tripsLoadingDeLargeDark() = capture("trips_loading_de_large_dark", true, 2f, "loading")

    @Test
    fun tripEditorDefaultDeDefaultLight() = captureEditor("trip_default_de_default_light", false, 1f, "default")
    @Test
    fun tripEditorDefaultDeDefaultDark() = captureEditor("trip_default_de_default_dark", true, 1f, "default")
    @Test
    fun tripEditorDefaultDeLargeLight() = captureEditor("trip_default_de_large_light", false, 2f, "default")
    @Test
    fun tripEditorDefaultDeLargeDark() = captureEditor("trip_default_de_large_dark", true, 2f, "default")

    @Test
    fun tripEditorOkDeDefaultLight() = captureEditor("trip_ok_de_default_light", false, 1f, "ok")
    @Test
    fun tripEditorOkDeDefaultDark() = captureEditor("trip_ok_de_default_dark", true, 1f, "ok")
    @Test
    fun tripEditorOkDeLargeLight() = captureEditor("trip_ok_de_large_light", false, 2f, "ok")
    @Test
    fun tripEditorOkDeLargeDark() = captureEditor("trip_ok_de_large_dark", true, 2f, "ok")

    @Test
    fun tripEditorOverDeDefaultLight() = captureEditor("trip_over_de_default_light", false, 1f, "over")
    @Test
    fun tripEditorOverDeDefaultDark() = captureEditor("trip_over_de_default_dark", true, 1f, "over")
    @Test
    fun tripEditorOverDeLargeLight() = captureEditor("trip_over_de_large_light", false, 2f, "over")
    @Test
    fun tripEditorOverDeLargeDark() = captureEditor("trip_over_de_large_dark", true, 2f, "over")

    @Test
    fun tripEditorOverlapDeDefaultLight() = captureEditor("trip_overlap_de_default_light", false, 1f, "overlap")
    @Test
    fun tripEditorOverlapDeDefaultDark() = captureEditor("trip_overlap_de_default_dark", true, 1f, "overlap")
    @Test
    fun tripEditorOverlapDeLargeLight() = captureEditor("trip_overlap_de_large_light", false, 2f, "overlap")
    @Test
    fun tripEditorOverlapDeLargeDark() = captureEditor("trip_overlap_de_large_dark", true, 2f, "overlap")

    @Test
    fun tripEditorNoDataDeDefaultLight() = captureEditor("trip_no_data_de_default_light", false, 1f, "no_data")
    @Test
    fun tripEditorNoDataDeDefaultDark() = captureEditor("trip_no_data_de_default_dark", true, 1f, "no_data")
    @Test
    fun tripEditorNoDataDeLargeLight() = captureEditor("trip_no_data_de_large_light", false, 2f, "no_data")
    @Test
    fun tripEditorNoDataDeLargeDark() = captureEditor("trip_no_data_de_large_dark", true, 2f, "no_data")

    @Test
    fun tripEditorDraftDeDefaultLight() = captureEditor("trip_draft_de_default_light", false, 1f, "draft")
    @Test
    fun tripEditorDraftDeDefaultDark() = captureEditor("trip_draft_de_default_dark", true, 1f, "draft")
    @Test
    fun tripEditorDraftDeLargeLight() = captureEditor("trip_draft_de_large_light", false, 2f, "draft")
    @Test
    fun tripEditorDraftDeLargeDark() = captureEditor("trip_draft_de_large_dark", true, 2f, "draft")

    @Test
    fun tripEditorEditDeDefaultLight() = captureEditor("trip_edit_de_default_light", false, 1f, "edit")
    @Test
    fun tripEditorEditDeDefaultDark() = captureEditor("trip_edit_de_default_dark", true, 1f, "edit")
    @Test
    fun tripEditorEditDeLargeLight() = captureEditor("trip_edit_de_large_light", false, 2f, "edit")
    @Test
    fun tripEditorEditDeLargeDark() = captureEditor("trip_edit_de_large_dark", true, 2f, "edit")

    private fun capture(fileName: String, darkTheme: Boolean, fontScale: Float, stateName: String) {
        val state = tripsStates.first { it.first == stateName }.second
        composeRule.captureTripsGolden(fileName, darkTheme, fontScale, tripsContent(state))
    }

    private fun captureEditor(fileName: String, darkTheme: Boolean, fontScale: Float, stateName: String) {
        val state = editorStates.first { it.name == stateName }
        composeRule.captureTripsGolden(fileName, darkTheme, fontScale, editorContent(state))
    }
}
