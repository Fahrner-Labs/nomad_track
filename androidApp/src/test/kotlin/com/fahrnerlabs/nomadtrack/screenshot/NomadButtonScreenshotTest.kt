package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonSize
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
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
 * NomadButton goldens: every style in default, disabled, loading, compact with a leading icon
 * and long German label, both themes, 1.0x and 2.0x font. Compare with the kit mockups:
 * docs/design/FAH-706/mockup.html (screen=button) and docs/design/FAH-707/mockup.html.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "de-rDE-w411dp-h891dp-420dpi",
    application = Application::class,
)
class NomadButtonScreenshotTest {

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
    fun primaryLightFont100() = capture(NomadButtonStyle.Primary, darkTheme = false, fontScale = 1f)

    @Test
    fun primaryDarkFont100() = capture(NomadButtonStyle.Primary, darkTheme = true, fontScale = 1f)

    @Test
    fun primaryLightFont200() = capture(NomadButtonStyle.Primary, darkTheme = false, fontScale = 2f)

    @Test
    fun primaryDarkFont200() = capture(NomadButtonStyle.Primary, darkTheme = true, fontScale = 2f)

    @Test
    fun secondaryLightFont100() = capture(NomadButtonStyle.Secondary, darkTheme = false, fontScale = 1f)

    @Test
    fun secondaryDarkFont100() = capture(NomadButtonStyle.Secondary, darkTheme = true, fontScale = 1f)

    @Test
    fun secondaryLightFont200() = capture(NomadButtonStyle.Secondary, darkTheme = false, fontScale = 2f)

    @Test
    fun secondaryDarkFont200() = capture(NomadButtonStyle.Secondary, darkTheme = true, fontScale = 2f)

    @Test
    fun quietLightFont100() = capture(NomadButtonStyle.Quiet, darkTheme = false, fontScale = 1f)

    @Test
    fun quietDarkFont100() = capture(NomadButtonStyle.Quiet, darkTheme = true, fontScale = 1f)

    @Test
    fun quietLightFont200() = capture(NomadButtonStyle.Quiet, darkTheme = false, fontScale = 2f)

    @Test
    fun quietDarkFont200() = capture(NomadButtonStyle.Quiet, darkTheme = true, fontScale = 2f)

    @Test
    fun destructiveLightFont100() = capture(NomadButtonStyle.Destructive, darkTheme = false, fontScale = 1f)

    @Test
    fun destructiveDarkFont100() = capture(NomadButtonStyle.Destructive, darkTheme = true, fontScale = 1f)

    @Test
    fun destructiveLightFont200() = capture(NomadButtonStyle.Destructive, darkTheme = false, fontScale = 2f)

    @Test
    fun destructiveDarkFont200() = capture(NomadButtonStyle.Destructive, darkTheme = true, fontScale = 2f)

    private fun capture(style: NomadButtonStyle, darkTheme: Boolean, fontScale: Float) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = fontScale)) {
                NomadTrackTheme(darkTheme = darkTheme) {
                    ButtonSheet(style = style)
                }
            }
        }
        composeRule.waitForIdle()
        val styleName = style.name.lowercase()
        val theme = if (darkTheme) "dark" else "light"
        val font = if (fontScale == 1f) "font100" else "font200"
        composeRule.onRoot().captureRoboImage("nomad_button_${styleName}_${theme}_${font}.png")
    }

    @Composable
    private fun ButtonSheet(style: NomadButtonStyle) {
        val colors = MaterialTheme.nomadColors
        val actionLabel = if (style == NomadButtonStyle.Destructive) {
            stringResource(R.string.visadetail_delete_confirm)
        } else {
            stringResource(R.string.comp_add_visa)
        }
        val compactLabel = if (style == NomadButtonStyle.Destructive) {
            stringResource(R.string.visadetail_delete_confirm)
        } else {
            stringResource(R.string.comp_save)
        }
        val longLabel = stringResource(R.string.planner_graduate_button)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.page)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StateLabel("STANDARD")
            NomadButton(text = actionLabel, onClick = {}, style = style, block = true)
            StateLabel("DEAKTIVIERT")
            NomadButton(text = actionLabel, onClick = {}, style = style, enabled = false, block = true)
            StateLabel("LÄDT")
            NomadButton(text = actionLabel, onClick = {}, style = style, loading = true, block = true)
            StateLabel("KOMPAKT")
            NomadButton(
                text = compactLabel,
                onClick = {},
                style = style,
                size = NomadButtonSize.Compact,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.padding(0.dp),
                        tint = LocalContentColor.current,
                    )
                },
            )
            StateLabel("LANGE BESCHRIFTUNG")
            NomadButton(text = longLabel, onClick = {}, style = style, block = true)
        }
    }

    @Composable
    private fun StateLabel(text: String) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.nomadColors.muted,
        )
    }
}
