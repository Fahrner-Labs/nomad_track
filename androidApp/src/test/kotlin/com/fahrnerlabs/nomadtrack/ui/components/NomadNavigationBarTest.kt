package com.fahrnerlabs.nomadtrack.ui.components

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.model.NavigationBadgeLevel
import com.fahrnerlabs.nomadtrack.ui.model.NavigationBadgeUi
import com.fahrnerlabs.nomadtrack.ui.model.NomadNavigationDestination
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
class NomadNavigationBarTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `three destinations show their labels and select only the selected one`() {
        setContent(selectedIndex = 1)

        composeRule.onNodeWithText("Today", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Trips", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Visas", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("nav_item_0").assertIsNotSelected()
        composeRule.onNodeWithTag("nav_item_1").assertIsSelected()
        composeRule.onNodeWithTag("nav_item_2").assertIsNotSelected()
    }

    @Test
    fun `no destination is selected outside the home tabs`() {
        setContent(selectedIndex = null)

        composeRule.onNodeWithTag("nav_item_0").assertIsNotSelected()
        composeRule.onNodeWithTag("nav_item_1").assertIsNotSelected()
        composeRule.onNodeWithTag("nav_item_2").assertIsNotSelected()
    }

    @Test
    fun `tapping a destination raises its index`() {
        var clicked: Int? = null
        setContent(selectedIndex = 0, onDestinationClick = { clicked = it })

        composeRule.onNodeWithTag("nav_item_1").performClick()
        assertEquals(1, clicked)
        composeRule.onNodeWithTag("nav_item_2").performClick()
        assertEquals(2, clicked)
    }

    @Test
    fun `a badge shows the count only when there is one`() {
        setContent(
            selectedIndex = 0,
            badges = listOf(
                null,
                NavigationBadgeUi(count = 2, level = NavigationBadgeLevel.Warning),
                NavigationBadgeUi(count = 3, level = NavigationBadgeLevel.Danger),
            ),
        )

        assertTrue(
            composeRule.onAllNodesWithTag("nav_badge_0", useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithTag("nav_badge_1", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("nav_badge_2", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("2", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("3", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `every destination keeps a 64 dp touch target`() {
        setContent(selectedIndex = 0)
        val minHeight = with(composeRule.density) { 64.dp.toPx() }

        (0..2).forEach { index ->
            val height = composeRule.onNodeWithTag("nav_item_$index").fetchSemanticsNode().boundsInRoot.height
            assertTrue("destination $index height $height below $minHeight", height >= minHeight - 1f)
        }
    }

    @Test
    fun `navigation bar uses ink and muted, never the accent colour`() {
        val source = locate("androidApp/src/main/kotlin/com/fahrnerlabs/nomadtrack/ui/components/NomadNavigationBar.kt").readText()
        assertTrue(source.contains("colors.ink"))
        assertTrue(source.contains("colors.muted"))
        assertTrue(source.contains("FontWeight.SemiBold"))
        assertTrue(!source.contains("colors.accent"))
        assertTrue(!source.contains("colorScheme.primary"))
    }

    @Test
    fun `no material navigation bar item or floating action button remains in app main sources`() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "androidApp/src/main/kotlin") }
            .first { it.isDirectory }
        val call = Regex(
            "\\bNavigationBarItem\\s*\\(|\\bNavigationBar\\s*\\(|" +
                "FloatingActionButton|ExtendedFloatingActionButton",
        )
        val import = Regex(
            "import\\s+androidx\\.compose\\.material3\\." +
                "(NavigationBar|NavigationBarItem|BadgedBox|Badge|" +
                "FloatingActionButton|ExtendedFloatingActionButton)\\b",
        )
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
        assertTrue("Material nav/FAB usage found:\n${offenders.joinToString("\n")}", offenders.isEmpty())
    }

    private fun setContent(
        selectedIndex: Int?,
        onDestinationClick: (Int) -> Unit = {},
        badges: List<NavigationBadgeUi?> = listOf(null, null, null),
    ) {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                Box(modifier = Modifier.width(411.dp)) {
                    NomadNavigationBar(
                        destinations = destinations(badges),
                        selectedIndex = selectedIndex,
                        onDestinationClick = onDestinationClick,
                    )
                }
            }
        }
    }

    private fun destinations(badges: List<NavigationBadgeUi?>) = listOf(
        NomadNavigationDestination(label = "Today", icon = NomadIcons.House, badge = badges[0]),
        NomadNavigationDestination(label = "Trips", icon = NomadIcons.Luggage, badge = badges[1]),
        NomadNavigationDestination(label = "Visas", icon = NomadIcons.IdCard, badge = badges[2]),
    )

    private fun locate(path: String): File =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, path) }
            .first { it.exists() }
}
