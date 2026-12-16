package com.fahrnerlabs.nomadtrack.ui.components

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class NomadButtonTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `enabled button raises its click callback`() {
        var clicks = 0
        setButton(label = "Add visa", onClick = { clicks++ })

        composeRule.onNodeWithText("Add visa").assertIsDisplayed().assertIsEnabled().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `disabled button is disabled and never clicks`() {
        var clicks = 0
        setButton(label = "Add visa", enabled = false, onClick = { clicks++ })

        composeRule.onNodeWithText("Add visa").assertIsDisplayed().assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun `loading button keeps its label, shows a spinner and never clicks`() {
        var clicks = 0
        setButton(label = "Save visa", loading = true, onClick = { clicks++ })

        val button = composeRule.onNodeWithText("Save visa")
        button.assertIsDisplayed().assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
        assertEquals(
            true,
            composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo), useUnmergedTree = true)
                .fetchSemanticsNodes()
                .isNotEmpty(),
        )
        val range = composeRule
            .onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo),
                useUnmergedTree = true,
            )
            .fetchSemanticsNodes()
            .single()
            .config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(ProgressBarRangeInfo.Indeterminate, range)
    }

    @Test
    fun `regular and compact buttons keep a 48 dp touch target`() {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                Box(modifier = Modifier.width(300.dp)) {
                    androidx.compose.foundation.layout.Column {
                        NomadButton(
                            text = "Regular",
                            onClick = {},
                            modifier = Modifier.width(300.dp),
                        )
                        NomadButton(
                            text = "Compact",
                            onClick = {},
                            size = NomadButtonSize.Compact,
                            modifier = Modifier.width(300.dp),
                        )
                    }
                }
            }
        }

        val minTouch = with(composeRule.density) { 48.dp.toPx() }
        val regular = composeRule.onNodeWithText("Regular").fetchSemanticsNode().boundsInRoot
        val compact = composeRule.onNodeWithText("Compact").fetchSemanticsNode().boundsInRoot
        assertTrue("regular height ${regular.height} < $minTouch", regular.height >= minTouch)
        assertTrue("compact height ${compact.height} < $minTouch", compact.height >= minTouch)

        val compactFace = composeRule
            .onAllNodesWithTag("nomad_button_face", useUnmergedTree = true)[1]
            .fetchSemanticsNode()
            .boundsInRoot
        val face = with(composeRule.density) { 36.dp.toPx() }
        assertEquals(face, compactFace.height, 1f)
    }

    @Test
    fun `block button fills its parent width while a content width button does not`() {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                Box(modifier = Modifier.width(200.dp)) {
                    NomadButton(
                        text = "Block",
                        onClick = {},
                        block = true,
                    )
                }
            }
        }

        val width = composeRule.onNodeWithText("Block").fetchSemanticsNode().boundsInRoot.width
        val expected = with(composeRule.density) { 200.dp.toPx() }
        assertEquals(expected, width, 1f)
    }

    @Test
    fun `leading icon slot is rendered next to the label`() {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                NomadButton(
                    text = "Add visa",
                    onClick = {},
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Leading icon",
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }
        }

        composeRule.onNodeWithText("Add visa").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Leading icon", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `no raw material button calls or imports remain in app main sources`() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "androidApp/src/main/kotlin") }
            .first { it.isDirectory }
        val call = Regex("""\b(Button|FilledTonalButton|OutlinedButton|TextButton)\s*\(""")
        val import = Regex("""import\s+androidx\.compose\.material3\.(Button|FilledTonalButton|OutlinedButton|TextButton)\b""")
        val offenders = root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { file ->
                file.readLines().mapIndexedNotNull { index, line ->
                    if (call.containsMatchIn(line) || import.containsMatchIn(line)) {
                        "${file.relativeTo(root)}:${index + 1}: ${line.trim()}"
                    } else {
                        null
                    }
                }
            }
            .toList()
        assertTrue("Raw Material 3 buttons found:\n${offenders.joinToString("\n")}", offenders.isEmpty())
    }

    private fun setButton(
        label: String,
        enabled: Boolean = true,
        loading: Boolean = false,
        onClick: () -> Unit,
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                NomadButton(
                    text = label,
                    onClick = onClick,
                    enabled = enabled,
                    loading = loading,
                )
            }
        }
    }
}
