package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.components.NomadNavigationBar
import com.fahrnerlabs.nomadtrack.ui.model.NavigationBadgeLevel
import com.fahrnerlabs.nomadtrack.ui.model.NavigationBadgeUi
import com.fahrnerlabs.nomadtrack.ui.model.NomadNavigationDestination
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
 * NomadNavigationBar goldens: three destinations in German, with and without a status badge,
 * light and dark, at 1.0x and 2.0x font. Compare with the navigation bar frames in
 * docs/design/FAH-706/mockup.html and docs/design/FAH-658/mockup.html.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "de-rDE-w411dp-h891dp-420dpi",
    application = Application::class,
)
class NomadNavigationBarScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var previousLocale: Locale

    @Before
    fun pinLocale() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.GERMANY)
    }

    @After
    fun restoreLocale() {
        Locale.setDefault(previousLocale)
    }

    @Test
    fun noBadgeLightFont100() = capture(State.NoBadge, darkTheme = false, fontScale = 1f)

    @Test
    fun noBadgeDarkFont100() = capture(State.NoBadge, darkTheme = true, fontScale = 1f)

    @Test
    fun noBadgeLightFont200() = capture(State.NoBadge, darkTheme = false, fontScale = 2f)

    @Test
    fun noBadgeDarkFont200() = capture(State.NoBadge, darkTheme = true, fontScale = 2f)

    @Test
    fun warningBadgeLightFont100() = capture(State.WarningBadge, darkTheme = false, fontScale = 1f)

    @Test
    fun warningBadgeDarkFont100() = capture(State.WarningBadge, darkTheme = true, fontScale = 1f)

    @Test
    fun warningBadgeLightFont200() = capture(State.WarningBadge, darkTheme = false, fontScale = 2f)

    @Test
    fun warningBadgeDarkFont200() = capture(State.WarningBadge, darkTheme = true, fontScale = 2f)

    @Test
    fun dangerBadgeLightFont100() = capture(State.DangerBadge, darkTheme = false, fontScale = 1f)

    @Test
    fun dangerBadgeDarkFont100() = capture(State.DangerBadge, darkTheme = true, fontScale = 1f)

    @Test
    fun dangerBadgeLightFont200() = capture(State.DangerBadge, darkTheme = false, fontScale = 2f)

    @Test
    fun dangerBadgeDarkFont200() = capture(State.DangerBadge, darkTheme = true, fontScale = 2f)

    private enum class State(val selectedIndex: Int, val badge: NavigationBadgeUi?) {
        NoBadge(0, null),
        WarningBadge(1, NavigationBadgeUi(count = 2, level = NavigationBadgeLevel.Warning)),
        DangerBadge(2, NavigationBadgeUi(count = 1, level = NavigationBadgeLevel.Danger)),
    }

    private fun capture(state: State, darkTheme: Boolean, fontScale: Float) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = fontScale)) {
                NomadTrackTheme(darkTheme = darkTheme) {
                    BarScreen(state)
                }
            }
        }
        composeRule.waitForIdle()
        val theme = if (darkTheme) "dark" else "light"
        val font = if (fontScale == 1f) "font100" else "font200"
        val stateName = when (state) {
            State.NoBadge -> "no_badge"
            State.WarningBadge -> "warning_badge"
            State.DangerBadge -> "danger_badge"
        }
        composeRule.onRoot().captureRoboImage("nav_bar_${stateName}_${theme}_${font}.png")
    }

    @Composable
    private fun BarScreen(state: State) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.nomadColors.page),
        ) {
            NomadNavigationBar(
                destinations = listOf(
                    NomadNavigationDestination(
                        label = stringResource(R.string.shell_tab_today),
                        icon = NomadIcons.House,
                    ),
                    NomadNavigationDestination(
                        label = stringResource(R.string.shell_tab_trips),
                        icon = NomadIcons.Luggage,
                    ),
                    NomadNavigationDestination(
                        label = stringResource(R.string.shell_tab_visas),
                        icon = NomadIcons.IdCard,
                        badge = state.badge,
                    ),
                ),
                selectedIndex = state.selectedIndex,
                onDestinationClick = {},
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
