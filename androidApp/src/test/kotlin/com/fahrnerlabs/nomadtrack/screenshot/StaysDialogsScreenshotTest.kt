@file:Suppress("MaxLineLength")

package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.ui.components.CountrySearchSheetContent
import com.fahrnerlabs.nomadtrack.ui.components.OptionsSheetContent
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.fahrnerlabs.nomadtrack.ui.util.labelRes
import com.github.takahirom.roborazzi.captureRoboImage
import java.util.Locale
import java.util.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@Composable
private fun StaysSheetFrame(content: @Composable () -> Unit) {
    val colors = MaterialTheme.nomadColors
    Box(modifier = Modifier.fillMaxSize().background(colors.page)) {
        Surface(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = colors.card,
            contentColor = LocalContentColor.current,
        ) { content() }
    }
}

@Composable
private fun staysDialogContent(stateName: String) {
    StaysSheetFrame {
        when (stateName) {
            "country_search" -> CountrySearchSheetContent(
                title = stringResource(R.string.comp_stayform_country),
                query = "Ta",
                onQueryChange = {},
                currentSelection = "TW",
                onSelect = {},
            )
            "country_search_empty" -> CountrySearchSheetContent(
                title = stringResource(R.string.comp_stayform_country),
                query = "Xyz",
                onQueryChange = {},
                currentSelection = null,
                onSelect = {},
            )
            else -> OptionsSheetContent(
                title = stringResource(R.string.staydetail_evidence_kind_title),
                options = EvidenceType.entries,
                selected = EvidenceType.LODGING,
                labelOf = { stringResource(it.labelRes()) },
                onSelect = {},
            )
        }
    }
}

private fun ComposeContentTestRule.captureStaysDialogGolden(
    fileName: String,
    darkTheme: Boolean,
    fontScale: Float,
    stateName: String,
) {
    setContent {
        val baseDensity = LocalDensity.current
        NomadTrackTheme(darkTheme = darkTheme) {
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
            ) {
                staysDialogContent(stateName)
            }
        }
    }
    waitForIdle()
    onRoot().captureRoboImage("$fileName.png")
}

private fun pinStaysDialogLocale(locale: Locale): Pair<TimeZone, Locale> {
    val previousZone = TimeZone.getDefault()
    val previousLocale = Locale.getDefault()
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    Locale.setDefault(locale)
    return previousZone to previousLocale
}

private fun restoreStaysDialogLocale(previous: Pair<TimeZone, Locale>) {
    TimeZone.setDefault(previous.first)
    Locale.setDefault(previous.second)
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class StaysDialogsScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previous: Pair<TimeZone, Locale>

    @Before
    fun pin() {
        previous = pinStaysDialogLocale(Locale.US)
    }

    @After
    fun restore() {
        restoreStaysDialogLocale(previous)
    }

    @Test
    fun CountrySearchEnDefaultLight() = composeRule.captureStaysDialogGolden("country_search_en_default_light", false, 1.0f, "country_search")

    @Test
    fun CountrySearchEnDefaultDark() = composeRule.captureStaysDialogGolden("country_search_en_default_dark", true, 1.0f, "country_search")

    @Test
    fun CountrySearchEnLargeLight() = composeRule.captureStaysDialogGolden("country_search_en_large_light", false, 2.0f, "country_search")

    @Test
    fun CountrySearchEnLargeDark() = composeRule.captureStaysDialogGolden("country_search_en_large_dark", true, 2.0f, "country_search")

    @Test
    fun CountrySearchEmptyEnDefaultLight() = composeRule.captureStaysDialogGolden("country_search_empty_en_default_light", false, 1.0f, "country_search_empty")

    @Test
    fun CountrySearchEmptyEnDefaultDark() = composeRule.captureStaysDialogGolden("country_search_empty_en_default_dark", true, 1.0f, "country_search_empty")

    @Test
    fun CountrySearchEmptyEnLargeLight() = composeRule.captureStaysDialogGolden("country_search_empty_en_large_light", false, 2.0f, "country_search_empty")

    @Test
    fun CountrySearchEmptyEnLargeDark() = composeRule.captureStaysDialogGolden("country_search_empty_en_large_dark", true, 2.0f, "country_search_empty")
    @Test
    fun OptionsSheetEnDefaultLight() = composeRule.captureStaysDialogGolden("options_sheet_en_default_light", false, 1.0f, "options_sheet")

    @Test
    fun OptionsSheetEnDefaultDark() = composeRule.captureStaysDialogGolden("options_sheet_en_default_dark", true, 1.0f, "options_sheet")

    @Test
    fun OptionsSheetEnLargeLight() = composeRule.captureStaysDialogGolden("options_sheet_en_large_light", false, 2.0f, "options_sheet")

    @Test
    fun OptionsSheetEnLargeDark() = composeRule.captureStaysDialogGolden("options_sheet_en_large_dark", true, 2.0f, "options_sheet")
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "de-rDE-w411dp-h891dp-420dpi", application = Application::class)
class StaysDialogsScreenshotDeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previous: Pair<TimeZone, Locale>

    @Before
    fun pin() {
        previous = pinStaysDialogLocale(Locale.GERMANY)
    }

    @After
    fun restore() {
        restoreStaysDialogLocale(previous)
    }

    @Test
    fun CountrySearchDeDefaultLight() = composeRule.captureStaysDialogGolden("country_search_de_default_light", false, 1.0f, "country_search")

    @Test
    fun CountrySearchDeDefaultDark() = composeRule.captureStaysDialogGolden("country_search_de_default_dark", true, 1.0f, "country_search")

    @Test
    fun CountrySearchDeLargeLight() = composeRule.captureStaysDialogGolden("country_search_de_large_light", false, 2.0f, "country_search")

    @Test
    fun CountrySearchDeLargeDark() = composeRule.captureStaysDialogGolden("country_search_de_large_dark", true, 2.0f, "country_search")

    @Test
    fun CountrySearchEmptyDeDefaultLight() = composeRule.captureStaysDialogGolden("country_search_empty_de_default_light", false, 1.0f, "country_search_empty")

    @Test
    fun CountrySearchEmptyDeDefaultDark() = composeRule.captureStaysDialogGolden("country_search_empty_de_default_dark", true, 1.0f, "country_search_empty")

    @Test
    fun CountrySearchEmptyDeLargeLight() = composeRule.captureStaysDialogGolden("country_search_empty_de_large_light", false, 2.0f, "country_search_empty")

    @Test
    fun CountrySearchEmptyDeLargeDark() = composeRule.captureStaysDialogGolden("country_search_empty_de_large_dark", true, 2.0f, "country_search_empty")
    @Test
    fun OptionsSheetDeDefaultLight() = composeRule.captureStaysDialogGolden("options_sheet_de_default_light", false, 1.0f, "options_sheet")

    @Test
    fun OptionsSheetDeDefaultDark() = composeRule.captureStaysDialogGolden("options_sheet_de_default_dark", true, 1.0f, "options_sheet")

    @Test
    fun OptionsSheetDeLargeLight() = composeRule.captureStaysDialogGolden("options_sheet_de_large_light", false, 2.0f, "options_sheet")

    @Test
    fun OptionsSheetDeLargeDark() = composeRule.captureStaysDialogGolden("options_sheet_de_large_dark", true, 2.0f, "options_sheet")
}
