package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeader
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeaderAction
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeaderLabelledAction
import com.fahrnerlabs.nomadtrack.ui.components.ScreenHeaderNavigation
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.github.takahirom.roborazzi.captureRoboImage
import java.util.Locale
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * ScreenHeader goldens: top level with and without subtitle, pushed with 0, 1 and 2
 * actions, the close variant, a labelled action (Stays), and the long German title, in
 * light and dark at font scale 1.0 and 2.0. Compare with the header frames of
 * docs/design/FAH-706/mockup.html (screen=header) and docs/design/FAH-707/mockup.html.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "en-rUS-w411dp-h891dp-420dpi",
    application = Application::class,
)
class ScreenHeaderScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previousLocale: Locale

    @Before
    fun pinLocale() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
    }

    @After
    fun restoreLocale() {
        Locale.setDefault(previousLocale)
    }

    @Test
    fun topWithSubtitleLightFont100() = capture("top_with_subtitle", Variant.TopWithSubtitle, false, 1f)

    @Test
    fun topWithSubtitleDarkFont100() = capture("top_with_subtitle", Variant.TopWithSubtitle, true, 1f)

    @Test
    fun topWithSubtitleLightFont200() = capture("top_with_subtitle", Variant.TopWithSubtitle, false, 2f)

    @Test
    fun topWithSubtitleDarkFont200() = capture("top_with_subtitle", Variant.TopWithSubtitle, true, 2f)

    @Test
    fun topWithoutSubtitleLightFont100() = capture("top_without_subtitle", Variant.TopWithoutSubtitle, false, 1f)

    @Test
    fun topWithoutSubtitleDarkFont100() = capture("top_without_subtitle", Variant.TopWithoutSubtitle, true, 1f)

    @Test
    fun topWithoutSubtitleLightFont200() = capture("top_without_subtitle", Variant.TopWithoutSubtitle, false, 2f)

    @Test
    fun topWithoutSubtitleDarkFont200() = capture("top_without_subtitle", Variant.TopWithoutSubtitle, true, 2f)

    @Test
    fun topLongGermanLightFont100() = capture("top_long_german", Variant.TopLongGerman, false, 1f, Locale.GERMANY)

    @Test
    fun topLongGermanDarkFont100() = capture("top_long_german", Variant.TopLongGerman, true, 1f, Locale.GERMANY)

    @Test
    fun topLongGermanLightFont200() = capture("top_long_german", Variant.TopLongGerman, false, 2f, Locale.GERMANY)

    @Test
    fun topLongGermanDarkFont200() = capture("top_long_german", Variant.TopLongGerman, true, 2f, Locale.GERMANY)

    @Test
    fun pushedZeroActionsLightFont100() = capture("pushed_zero_actions", Variant.PushedZeroActions, false, 1f)

    @Test
    fun pushedZeroActionsDarkFont100() = capture("pushed_zero_actions", Variant.PushedZeroActions, true, 1f)

    @Test
    fun pushedZeroActionsLightFont200() = capture("pushed_zero_actions", Variant.PushedZeroActions, false, 2f)

    @Test
    fun pushedZeroActionsDarkFont200() = capture("pushed_zero_actions", Variant.PushedZeroActions, true, 2f)

    @Test
    fun pushedOneActionLightFont100() = capture("pushed_one_action", Variant.PushedOneAction, false, 1f)

    @Test
    fun pushedOneActionDarkFont100() = capture("pushed_one_action", Variant.PushedOneAction, true, 1f)

    @Test
    fun pushedOneActionLightFont200() = capture("pushed_one_action", Variant.PushedOneAction, false, 2f)

    @Test
    fun pushedOneActionDarkFont200() = capture("pushed_one_action", Variant.PushedOneAction, true, 2f)

    @Test
    fun pushedTwoActionsLightFont100() = capture("pushed_two_actions", Variant.PushedTwoActions, false, 1f)

    @Test
    fun pushedTwoActionsDarkFont100() = capture("pushed_two_actions", Variant.PushedTwoActions, true, 1f)

    @Test
    fun pushedTwoActionsLightFont200() = capture("pushed_two_actions", Variant.PushedTwoActions, false, 2f)

    @Test
    fun pushedTwoActionsDarkFont200() = capture("pushed_two_actions", Variant.PushedTwoActions, true, 2f)

    @Test
    fun pushedCloseLightFont100() = capture("pushed_close", Variant.PushedClose, false, 1f)

    @Test
    fun pushedCloseDarkFont100() = capture("pushed_close", Variant.PushedClose, true, 1f)

    @Test
    fun pushedCloseLightFont200() = capture("pushed_close", Variant.PushedClose, false, 2f)

    @Test
    fun pushedCloseDarkFont200() = capture("pushed_close", Variant.PushedClose, true, 2f)

    @Test
    fun pushedLongGermanLightFont100() = capture("pushed_long_german", Variant.PushedLongGerman, false, 1f, Locale.GERMANY)

    @Test
    fun pushedLongGermanDarkFont100() = capture("pushed_long_german", Variant.PushedLongGerman, true, 1f, Locale.GERMANY)

    @Test
    fun pushedLongGermanLightFont200() = capture("pushed_long_german", Variant.PushedLongGerman, false, 2f, Locale.GERMANY)

    @Test
    fun pushedLongGermanDarkFont200() = capture("pushed_long_german", Variant.PushedLongGerman, true, 2f, Locale.GERMANY)

    @Test
    fun pushedLabelledActionLightFont100() = capture("pushed_labelled_action", Variant.PushedLabelledAction, false, 1f, Locale.GERMANY)

    @Test
    fun pushedLabelledActionDarkFont100() = capture("pushed_labelled_action", Variant.PushedLabelledAction, true, 1f, Locale.GERMANY)

    @Test
    fun pushedLabelledActionLightFont200() = capture("pushed_labelled_action", Variant.PushedLabelledAction, false, 2f, Locale.GERMANY)

    @Test
    fun pushedLabelledActionDarkFont200() = capture("pushed_labelled_action", Variant.PushedLabelledAction, true, 2f, Locale.GERMANY)

    private enum class Variant {
        TopWithSubtitle,
        TopWithoutSubtitle,
        TopLongGerman,
        PushedZeroActions,
        PushedOneAction,
        PushedTwoActions,
        PushedClose,
        PushedLongGerman,
        PushedLabelledAction,
    }

    private fun capture(
        name: String,
        variant: Variant,
        darkTheme: Boolean,
        fontScale: Float,
        locale: Locale = Locale.US,
    ) {
        Locale.setDefault(locale)
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = fontScale)) {
                NomadTrackTheme(darkTheme = darkTheme) {
                    HeaderPreview(variant)
                }
            }
        }
        composeRule.waitForIdle()
        val theme = if (darkTheme) "dark" else "light"
        val font = if (fontScale == 1f) "font100" else "font200"
        composeRule.onRoot().captureRoboImage("screen_header_${name}_${theme}_${font}.png")
    }

    @Composable
    private fun HeaderPreview(variant: Variant) {
        val colors = MaterialTheme.nomadColors
        Column(modifier = Modifier.fillMaxSize().background(colors.page)) {
            when (variant) {
                Variant.TopWithSubtitle -> ScreenHeader.TopLevel(
                    title = "Today",
                    subtitle = "26 Dec · Tracking on",
                    onProfileClick = {},
                    onSettingsClick = {},
                )
                Variant.TopWithoutSubtitle -> ScreenHeader.TopLevel(
                    title = "Visas",
                    onProfileClick = {},
                    onSettingsClick = {},
                )
                Variant.TopLongGerman -> ScreenHeader.TopLevel(
                    title = "Aufenthaltsgenehmigung und Einreisebedingungen",
                    subtitle = "Deutschland · nationales Visum für Langzeitaufenthalte (Typ D)",
                    onProfileClick = {},
                    onSettingsClick = {},
                )
                Variant.PushedZeroActions -> ScreenHeader.Pushed(
                    title = "Visa",
                    subtitle = "Thailand · Tourist",
                    onNavigationClick = {},
                )
                Variant.PushedOneAction -> ScreenHeader.Pushed(
                    title = "Visa",
                    subtitle = "Thailand · Tourist",
                    onNavigationClick = {},
                    actions = listOf(
                        ScreenHeaderAction(NomadIcons.Pencil, "Edit") {},
                    ),
                )
                Variant.PushedTwoActions -> ScreenHeader.Pushed(
                    title = "Visa",
                    subtitle = "Thailand · Tourist",
                    onNavigationClick = {},
                    actions = listOf(
                        ScreenHeaderAction(NomadIcons.Pencil, "Edit") {},
                        ScreenHeaderAction(NomadIcons.Split, "Split stay") {},
                    ),
                )
                Variant.PushedClose -> ScreenHeader.Pushed(
                    title = "Edit visa",
                    onNavigationClick = {},
                    navigation = ScreenHeaderNavigation.Close,
                )
                Variant.PushedLongGerman -> ScreenHeader.Pushed(
                    title = "Aufenthaltsgenehmigung und Einreisebedingungen",
                    subtitle = "Deutschland · nationales Visum für Langzeitaufenthalte (Typ D)",
                    onNavigationClick = {},
                    actions = listOf(
                        ScreenHeaderAction(NomadIcons.Pencil, "Bearbeiten") {},
                        ScreenHeaderAction(NomadIcons.Split, "Aufenthalt teilen") {},
                    ),
                )
                Variant.PushedLabelledAction -> ScreenHeader.Pushed(
                    title = "Alle Aufenthalte",
                    subtitle = "5 erfasste Aufenthalte",
                    onNavigationClick = {},
                    labelledAction = ScreenHeaderLabelledAction(
                        label = "Aufenthalt hinzufügen",
                        onClick = {},
                        icon = NomadIcons.Plus,
                    ),
                )
            }
        }
    }
}
