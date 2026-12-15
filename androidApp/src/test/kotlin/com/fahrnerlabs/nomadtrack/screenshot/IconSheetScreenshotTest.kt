package com.fahrnerlabs.nomadtrack.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.components.IconTile
import com.fahrnerlabs.nomadtrack.ui.components.IconTileTint
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The icon sheet: every `NomadIcons` vector with its Lucide name, plus the four `IconTile`
 * tints. The default pair uses `NomadIcons.StrokeWidth`; the 1.75 pair lets the owner compare
 * the two stroke widths on the device decision.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [36],
    qualifiers = "en-rUS-w1080dp-h1000dp-420dpi",
    application = Application::class,
)
class IconSheetScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun iconSheetLight() = capture("icon_sheet_light", darkTheme = false, strokeWidth = NomadIcons.StrokeWidth)

    @Test
    fun iconSheetDark() = capture("icon_sheet_dark", darkTheme = true, strokeWidth = NomadIcons.StrokeWidth)

    @Test
    fun iconSheetStroke175Light() = capture("icon_sheet_stroke175_light", darkTheme = false, strokeWidth = 1.75f)

    @Test
    fun iconSheetStroke175Dark() = capture("icon_sheet_stroke175_dark", darkTheme = true, strokeWidth = 1.75f)

    private fun capture(name: String, darkTheme: Boolean, strokeWidth: Float) {
        composeRule.setContent {
            IconSheet(darkTheme = darkTheme, strokeWidth = strokeWidth)
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("$name.png")
    }

    @androidx.compose.runtime.Composable
    private fun IconSheet(darkTheme: Boolean, strokeWidth: Float) {
        NomadTrackTheme(darkTheme = darkTheme) {
            val colors = MaterialTheme.nomadColors
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.page)
                    .padding(24.dp),
            ) {
                Text(
                    text = "NomadIcons",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink,
                )
                Text(
                    text = "Lucide 1.92.0 · stroke $strokeWidth · ${NomadIcons.lucideNames.size} icons + 3 status marks",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TileSample("neutral", IconTileTint.Neutral)
                    TileSample("good", IconTileTint.Good)
                    TileSample("warning", IconTileTint.Warning)
                    TileSample("danger", IconTileTint.Danger)
                }
                Spacer(Modifier.height(12.dp))
                NomadIcons.allAtStroke(strokeWidth).chunked(COLUMNS).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { (name, icon) ->
                            Column(
                                modifier = Modifier.weight(1f).height(64.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                NomadIcon(icon = icon, tint = colors.ink, size = 24.dp)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun TileSample(label: String, tint: IconTileTint) {
        val colors = MaterialTheme.nomadColors
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconTile(icon = NomadIcons.ShieldCheck, tint = tint)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted,
            )
        }
    }

    private companion object {
        const val COLUMNS = 6
    }
}
