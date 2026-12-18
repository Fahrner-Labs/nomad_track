package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.screens.VisasScreen
import com.fahrnerlabs.nomadtrack.ui.screens.VisasScreenActions
import java.util.Locale
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private data class VisasListGoldenState(
    val name: String,
    val pastOpen: Boolean = false,
)

private val visasListStates = listOf(
    VisasListGoldenState("default"),
    VisasListGoldenState("schengen_citizen"),
    VisasListGoldenState("schengen_unknown"),
    VisasListGoldenState("past_open", pastOpen = true),
    VisasListGoldenState("only_past"),
    VisasListGoldenState("expired_here"),
    VisasListGoldenState("empty"),
    VisasListGoldenState("loading"),
    VisasListGoldenState("long"),
    VisasListGoldenState("many"),
)

private fun visasListState(name: String) = when (name) {
    "default" -> ScreenshotSampleData.visasState
    "schengen_citizen" -> ScreenshotSampleData.visasSchengenCitizenState
    "schengen_unknown" -> ScreenshotSampleData.visasSchengenUnknownState
    "past_open" -> ScreenshotSampleData.visasPastState
    "only_past" -> ScreenshotSampleData.visasOnlyPastState
    "expired_here" -> ScreenshotSampleData.visasExpiredAttentionState
    "empty" -> ScreenshotSampleData.visasEmptyState
    "loading" -> ScreenshotSampleData.visasLoadingState
    "long" -> ScreenshotSampleData.visasLongState
    "many" -> ScreenshotSampleData.visasManyState
    else -> error("unknown visas state $name")
}

private val visasActions = VisasScreenActions(
    onVisaClick = {},
    onPersonalDocumentClick = {},
    onAddVisaClick = {},
    onProfileClick = {},
    onSettingsClick = {},
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class Rc3VisasListEnScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()
    private lateinit var previous: Pair<java.util.TimeZone, Locale>

    @Before
    fun pin() {
        previous = pinGoldenLocale(Locale.US)
    }

    @After
    fun restore() {
        restoreGoldenLocale(previous)
    }

    private fun capture(fileName: String, dark: Boolean, scale: Float, state: VisasListGoldenState) {
        composeRule.captureFah722Golden(
            fileName = fileName,
            darkTheme = dark,
            fontScale = scale,
            beforeCapture = {
                if (state.pastOpen) {
                    composeRule.onNodeWithTag("visas_list")
                        .performScrollToNode(hasTestTag("visas_past_toggle"))
                    composeRule.onNodeWithTag("visas_past_toggle").performClick()
                    composeRule.waitForIdle()
                    composeRule.onNodeWithTag("visas_list")
                        .performScrollToNode(hasTestTag("visas_past_card"))
                }
            },
        ) {
            VisasScreen(state = visasListState(state.name), actions = visasActions)
        }
    }

    @Test
    fun VisasDefault_En_Default_Light() = capture(
        "visas_default_en_default_light",
        false,
        1f,
        visasListStates.first { it.name == "default" },
    )

    @Test
    fun VisasDefault_En_Default_Dark() = capture(
        "visas_default_en_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "default" },
    )

    @Test
    fun VisasDefault_En_Large_Light() = capture(
        "visas_default_en_large_light",
        false,
        2f,
        visasListStates.first { it.name == "default" },
    )

    @Test
    fun VisasDefault_En_Large_Dark() = capture(
        "visas_default_en_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "default" },
    )

    @Test
    fun VisasSchengenCitizen_En_Default_Light() = capture(
        "visas_schengen_citizen_en_default_light",
        false,
        1f,
        visasListStates.first { it.name == "schengen_citizen" },
    )

    @Test
    fun VisasSchengenCitizen_En_Default_Dark() = capture(
        "visas_schengen_citizen_en_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "schengen_citizen" },
    )

    @Test
    fun VisasSchengenCitizen_En_Large_Light() = capture(
        "visas_schengen_citizen_en_large_light",
        false,
        2f,
        visasListStates.first { it.name == "schengen_citizen" },
    )

    @Test
    fun VisasSchengenCitizen_En_Large_Dark() = capture(
        "visas_schengen_citizen_en_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "schengen_citizen" },
    )

    @Test
    fun VisasSchengenUnknown_En_Default_Light() = capture(
        "visas_schengen_unknown_en_default_light",
        false,
        1f,
        visasListStates.first { it.name == "schengen_unknown" },
    )

    @Test
    fun VisasSchengenUnknown_En_Default_Dark() = capture(
        "visas_schengen_unknown_en_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "schengen_unknown" },
    )

    @Test
    fun VisasSchengenUnknown_En_Large_Light() = capture(
        "visas_schengen_unknown_en_large_light",
        false,
        2f,
        visasListStates.first { it.name == "schengen_unknown" },
    )

    @Test
    fun VisasSchengenUnknown_En_Large_Dark() = capture(
        "visas_schengen_unknown_en_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "schengen_unknown" },
    )

    @Test
    fun VisasPastOpen_En_Default_Light() = capture(
        "visas_past_open_en_default_light",
        false,
        1f,
        visasListStates.first { it.name == "past_open" },
    )

    @Test
    fun VisasPastOpen_En_Default_Dark() = capture(
        "visas_past_open_en_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "past_open" },
    )

    @Test
    fun VisasPastOpen_En_Large_Light() = capture(
        "visas_past_open_en_large_light",
        false,
        2f,
        visasListStates.first { it.name == "past_open" },
    )

    @Test
    fun VisasPastOpen_En_Large_Dark() = capture(
        "visas_past_open_en_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "past_open" },
    )

    @Test
    fun VisasOnlyPast_En_Default_Light() = capture(
        "visas_only_past_en_default_light",
        false,
        1f,
        visasListStates.first { it.name == "only_past" },
    )

    @Test
    fun VisasOnlyPast_En_Default_Dark() = capture(
        "visas_only_past_en_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "only_past" },
    )

    @Test
    fun VisasOnlyPast_En_Large_Light() = capture(
        "visas_only_past_en_large_light",
        false,
        2f,
        visasListStates.first { it.name == "only_past" },
    )

    @Test
    fun VisasOnlyPast_En_Large_Dark() = capture(
        "visas_only_past_en_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "only_past" },
    )

    @Test
    fun VisasExpiredHere_En_Default_Light() = capture(
        "visas_expired_here_en_default_light",
        false,
        1f,
        visasListStates.first { it.name == "expired_here" },
    )

    @Test
    fun VisasExpiredHere_En_Default_Dark() = capture(
        "visas_expired_here_en_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "expired_here" },
    )

    @Test
    fun VisasExpiredHere_En_Large_Light() = capture(
        "visas_expired_here_en_large_light",
        false,
        2f,
        visasListStates.first { it.name == "expired_here" },
    )

    @Test
    fun VisasExpiredHere_En_Large_Dark() = capture(
        "visas_expired_here_en_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "expired_here" },
    )

    @Test
    fun VisasEmpty_En_Default_Light() = capture(
        "visas_empty_en_default_light",
        false,
        1f,
        visasListStates.first { it.name == "empty" },
    )

    @Test
    fun VisasEmpty_En_Default_Dark() = capture(
        "visas_empty_en_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "empty" },
    )

    @Test
    fun VisasEmpty_En_Large_Light() = capture(
        "visas_empty_en_large_light",
        false,
        2f,
        visasListStates.first { it.name == "empty" },
    )

    @Test
    fun VisasEmpty_En_Large_Dark() = capture(
        "visas_empty_en_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "empty" },
    )

    @Test
    fun VisasLoading_En_Default_Light() = capture(
        "visas_loading_en_default_light",
        false,
        1f,
        visasListStates.first { it.name == "loading" },
    )

    @Test
    fun VisasLoading_En_Default_Dark() = capture(
        "visas_loading_en_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "loading" },
    )

    @Test
    fun VisasLoading_En_Large_Light() = capture(
        "visas_loading_en_large_light",
        false,
        2f,
        visasListStates.first { it.name == "loading" },
    )

    @Test
    fun VisasLoading_En_Large_Dark() = capture(
        "visas_loading_en_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "loading" },
    )

    @Test
    fun VisasLong_En_Default_Light() = capture(
        "visas_long_en_default_light",
        false,
        1f,
        visasListStates.first { it.name == "long" },
    )

    @Test
    fun VisasLong_En_Default_Dark() = capture(
        "visas_long_en_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "long" },
    )

    @Test
    fun VisasLong_En_Large_Light() = capture(
        "visas_long_en_large_light",
        false,
        2f,
        visasListStates.first { it.name == "long" },
    )

    @Test
    fun VisasLong_En_Large_Dark() = capture(
        "visas_long_en_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "long" },
    )

    @Test
    fun VisasMany_En_Default_Light() = capture(
        "visas_many_en_default_light",
        false,
        1f,
        visasListStates.first { it.name == "many" },
    )

    @Test
    fun VisasMany_En_Default_Dark() = capture(
        "visas_many_en_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "many" },
    )

    @Test
    fun VisasMany_En_Large_Light() = capture(
        "visas_many_en_large_light",
        false,
        2f,
        visasListStates.first { it.name == "many" },
    )

    @Test
    fun VisasMany_En_Large_Dark() = capture(
        "visas_many_en_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "many" },
    )

}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-rDE-w411dp-h891dp-420dpi", application = Application::class)
class Rc3VisasListDeScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()
    private lateinit var previous: Pair<java.util.TimeZone, Locale>

    @Before
    fun pin() {
        previous = pinGoldenLocale(Locale.GERMANY)
    }

    @After
    fun restore() {
        restoreGoldenLocale(previous)
    }

    private fun capture(fileName: String, dark: Boolean, scale: Float, state: VisasListGoldenState) {
        composeRule.captureFah722Golden(
            fileName = fileName,
            darkTheme = dark,
            fontScale = scale,
            beforeCapture = {
                if (state.pastOpen) {
                    composeRule.onNodeWithTag("visas_list")
                        .performScrollToNode(hasTestTag("visas_past_toggle"))
                    composeRule.onNodeWithTag("visas_past_toggle").performClick()
                    composeRule.waitForIdle()
                    composeRule.onNodeWithTag("visas_list")
                        .performScrollToNode(hasTestTag("visas_past_card"))
                }
            },
        ) {
            VisasScreen(state = visasListState(state.name), actions = visasActions)
        }
    }

    @Test
    fun VisasDefault_De_Default_Light() = capture(
        "visas_default_de_default_light",
        false,
        1f,
        visasListStates.first { it.name == "default" },
    )

    @Test
    fun VisasDefault_De_Default_Dark() = capture(
        "visas_default_de_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "default" },
    )

    @Test
    fun VisasDefault_De_Large_Light() = capture(
        "visas_default_de_large_light",
        false,
        2f,
        visasListStates.first { it.name == "default" },
    )

    @Test
    fun VisasDefault_De_Large_Dark() = capture(
        "visas_default_de_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "default" },
    )

    @Test
    fun VisasSchengenCitizen_De_Default_Light() = capture(
        "visas_schengen_citizen_de_default_light",
        false,
        1f,
        visasListStates.first { it.name == "schengen_citizen" },
    )

    @Test
    fun VisasSchengenCitizen_De_Default_Dark() = capture(
        "visas_schengen_citizen_de_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "schengen_citizen" },
    )

    @Test
    fun VisasSchengenCitizen_De_Large_Light() = capture(
        "visas_schengen_citizen_de_large_light",
        false,
        2f,
        visasListStates.first { it.name == "schengen_citizen" },
    )

    @Test
    fun VisasSchengenCitizen_De_Large_Dark() = capture(
        "visas_schengen_citizen_de_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "schengen_citizen" },
    )

    @Test
    fun VisasSchengenUnknown_De_Default_Light() = capture(
        "visas_schengen_unknown_de_default_light",
        false,
        1f,
        visasListStates.first { it.name == "schengen_unknown" },
    )

    @Test
    fun VisasSchengenUnknown_De_Default_Dark() = capture(
        "visas_schengen_unknown_de_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "schengen_unknown" },
    )

    @Test
    fun VisasSchengenUnknown_De_Large_Light() = capture(
        "visas_schengen_unknown_de_large_light",
        false,
        2f,
        visasListStates.first { it.name == "schengen_unknown" },
    )

    @Test
    fun VisasSchengenUnknown_De_Large_Dark() = capture(
        "visas_schengen_unknown_de_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "schengen_unknown" },
    )

    @Test
    fun VisasPastOpen_De_Default_Light() = capture(
        "visas_past_open_de_default_light",
        false,
        1f,
        visasListStates.first { it.name == "past_open" },
    )

    @Test
    fun VisasPastOpen_De_Default_Dark() = capture(
        "visas_past_open_de_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "past_open" },
    )

    @Test
    fun VisasPastOpen_De_Large_Light() = capture(
        "visas_past_open_de_large_light",
        false,
        2f,
        visasListStates.first { it.name == "past_open" },
    )

    @Test
    fun VisasPastOpen_De_Large_Dark() = capture(
        "visas_past_open_de_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "past_open" },
    )

    @Test
    fun VisasOnlyPast_De_Default_Light() = capture(
        "visas_only_past_de_default_light",
        false,
        1f,
        visasListStates.first { it.name == "only_past" },
    )

    @Test
    fun VisasOnlyPast_De_Default_Dark() = capture(
        "visas_only_past_de_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "only_past" },
    )

    @Test
    fun VisasOnlyPast_De_Large_Light() = capture(
        "visas_only_past_de_large_light",
        false,
        2f,
        visasListStates.first { it.name == "only_past" },
    )

    @Test
    fun VisasOnlyPast_De_Large_Dark() = capture(
        "visas_only_past_de_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "only_past" },
    )

    @Test
    fun VisasExpiredHere_De_Default_Light() = capture(
        "visas_expired_here_de_default_light",
        false,
        1f,
        visasListStates.first { it.name == "expired_here" },
    )

    @Test
    fun VisasExpiredHere_De_Default_Dark() = capture(
        "visas_expired_here_de_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "expired_here" },
    )

    @Test
    fun VisasExpiredHere_De_Large_Light() = capture(
        "visas_expired_here_de_large_light",
        false,
        2f,
        visasListStates.first { it.name == "expired_here" },
    )

    @Test
    fun VisasExpiredHere_De_Large_Dark() = capture(
        "visas_expired_here_de_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "expired_here" },
    )

    @Test
    fun VisasEmpty_De_Default_Light() = capture(
        "visas_empty_de_default_light",
        false,
        1f,
        visasListStates.first { it.name == "empty" },
    )

    @Test
    fun VisasEmpty_De_Default_Dark() = capture(
        "visas_empty_de_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "empty" },
    )

    @Test
    fun VisasEmpty_De_Large_Light() = capture(
        "visas_empty_de_large_light",
        false,
        2f,
        visasListStates.first { it.name == "empty" },
    )

    @Test
    fun VisasEmpty_De_Large_Dark() = capture(
        "visas_empty_de_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "empty" },
    )

    @Test
    fun VisasLoading_De_Default_Light() = capture(
        "visas_loading_de_default_light",
        false,
        1f,
        visasListStates.first { it.name == "loading" },
    )

    @Test
    fun VisasLoading_De_Default_Dark() = capture(
        "visas_loading_de_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "loading" },
    )

    @Test
    fun VisasLoading_De_Large_Light() = capture(
        "visas_loading_de_large_light",
        false,
        2f,
        visasListStates.first { it.name == "loading" },
    )

    @Test
    fun VisasLoading_De_Large_Dark() = capture(
        "visas_loading_de_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "loading" },
    )

    @Test
    fun VisasLong_De_Default_Light() = capture(
        "visas_long_de_default_light",
        false,
        1f,
        visasListStates.first { it.name == "long" },
    )

    @Test
    fun VisasLong_De_Default_Dark() = capture(
        "visas_long_de_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "long" },
    )

    @Test
    fun VisasLong_De_Large_Light() = capture(
        "visas_long_de_large_light",
        false,
        2f,
        visasListStates.first { it.name == "long" },
    )

    @Test
    fun VisasLong_De_Large_Dark() = capture(
        "visas_long_de_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "long" },
    )

    @Test
    fun VisasMany_De_Default_Light() = capture(
        "visas_many_de_default_light",
        false,
        1f,
        visasListStates.first { it.name == "many" },
    )

    @Test
    fun VisasMany_De_Default_Dark() = capture(
        "visas_many_de_default_dark",
        true,
        1f,
        visasListStates.first { it.name == "many" },
    )

    @Test
    fun VisasMany_De_Large_Light() = capture(
        "visas_many_de_large_light",
        false,
        2f,
        visasListStates.first { it.name == "many" },
    )

    @Test
    fun VisasMany_De_Large_Dark() = capture(
        "visas_many_de_large_dark",
        true,
        2f,
        visasListStates.first { it.name == "many" },
    )

}
