package com.fahrnerlabs.nomadtrack.ui.components

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import java.io.File
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-420dpi", application = Application::class)
class ScreenHeaderTest {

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
    fun `nomad icon button is a 48 dp target with its content description and click`() {
        var clicks = 0
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                NomadIconButton(
                    icon = NomadIcons.X,
                    contentDescription = "Close",
                    onClick = { clicks++ },
                )
            }
        }

        val minTouch = with(composeRule.density) { 48.dp.toPx() }
        val button = composeRule.onNodeWithContentDescription("Close")
        button.assertIsDisplayed()
        val bounds = button.fetchSemanticsNode().boundsInRoot
        assertTrue("width ${bounds.width}", bounds.width >= minTouch)
        assertTrue("height ${bounds.height}", bounds.height >= minTouch)
        button.performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `top level puts the title and the 36 dp avatar on one row in a 48 dp target`() {
        var profileClicks = 0
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                ScreenHeader.TopLevel(
                    title = "Today",
                    subtitle = "26 Dec · Tracking on",
                    onProfileClick = { profileClicks++ },
                    onSettingsClick = {},
                )
            }
        }

        composeRule.onNodeWithText("Today").assertIsDisplayed()
        composeRule.onNodeWithText("26 Dec · Tracking on").assertIsDisplayed()
        val titleBounds = composeRule.onNodeWithText("Today").fetchSemanticsNode().boundsInRoot
        val buttonBounds = composeRule.onNodeWithTag("account_avatar_button").fetchSemanticsNode().boundsInRoot
        val faceBounds = composeRule.onNodeWithTag("account_avatar_face", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val touch = with(composeRule.density) { 48.dp.toPx() }
        val face = with(composeRule.density) { 36.dp.toPx() }
        assertTrue("avatar button width ${buttonBounds.width}", buttonBounds.width >= touch)
        assertTrue("avatar button height ${buttonBounds.height}", buttonBounds.height >= touch)
        assertEquals(face, faceBounds.width, 1f)
        assertEquals(face, faceBounds.height, 1f)
        assertTrue("title ends before the avatar", titleBounds.right <= buttonBounds.left + 1f)
        assertTrue(
            "title and avatar share a row",
            titleBounds.top < buttonBounds.bottom && buttonBounds.top < titleBounds.bottom,
        )

        composeRule.onNodeWithContentDescription("Profile and settings").performClick()
        composeRule.onNodeWithText("Profile").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
    }

    @Test
    fun `top level works without a subtitle`() {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                ScreenHeader.TopLevel(
                    title = "Visas",
                    onProfileClick = {},
                    onSettingsClick = {},
                )
            }
        }

        composeRule.onNodeWithText("Visas").assertIsDisplayed()
        composeRule.onNodeWithTag("account_avatar_button").assertIsDisplayed()
    }

    @Test
    fun `pushed shows back title and subtitle with a 48 dp back target`() {
        var backClicks = 0
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                ScreenHeader.Pushed(
                    title = "Visa",
                    subtitle = "Thailand · Tourist",
                    onNavigationClick = { backClicks++ },
                )
            }
        }

        composeRule.onNodeWithText("Visa").assertIsDisplayed()
        composeRule.onNodeWithText("Thailand · Tourist").assertIsDisplayed()
        val back = composeRule.onNodeWithContentDescription("Back")
        back.assertIsDisplayed()
        val touch = with(composeRule.density) { 48.dp.toPx() }
        val bounds = back.fetchSemanticsNode().boundsInRoot
        assertTrue("back width ${bounds.width}", bounds.width >= touch)
        assertTrue("back height ${bounds.height}", bounds.height >= touch)
        back.performClick()
        assertEquals(1, backClicks)
    }

    @Test
    fun `pushed close variant uses the close content description`() {
        var closeClicks = 0
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                ScreenHeader.Pushed(
                    title = "Edit visa",
                    onNavigationClick = { closeClicks++ },
                    navigation = ScreenHeaderNavigation.Close,
                )
            }
        }

        composeRule.onNodeWithContentDescription("Close").assertIsDisplayed().performClick()
        assertEquals(1, closeClicks)
        assertTrue(
            composeRule.onAllNodesWithContentDescription("Back").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `pushed actions read back title then actions from left to right and click`() {
        var editClicks = 0
        var splitClicks = 0
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                ScreenHeader.Pushed(
                    title = "Stay detail",
                    subtitle = "Portugal",
                    onNavigationClick = {},
                    actions = listOf(
                        ScreenHeaderAction(NomadIcons.Pencil, "Edit stay") { editClicks++ },
                        ScreenHeaderAction(NomadIcons.Split, "Split stay") { splitClicks++ },
                    ),
                )
            }
        }

        val back = composeRule.onNodeWithContentDescription("Back").fetchSemanticsNode().boundsInRoot
        val title = composeRule.onNodeWithText("Stay detail").fetchSemanticsNode().boundsInRoot
        val edit = composeRule.onNodeWithContentDescription("Edit stay").fetchSemanticsNode().boundsInRoot
        val split = composeRule.onNodeWithContentDescription("Split stay").fetchSemanticsNode().boundsInRoot
        assertTrue("back (${back.right}) is before title (${title.left})", back.right <= title.left + 1f)
        assertTrue("title (${title.right}) is before edit (${edit.left})", title.right <= edit.left + 1f)
        assertTrue("edit (${edit.right}) is before split (${split.left})", edit.right <= split.left + 1f)

        composeRule.onNodeWithContentDescription("Edit stay").performClick()
        composeRule.onNodeWithContentDescription("Split stay").performClick()
        assertEquals(1, editClicks)
        assertEquals(1, splitClicks)
    }

    @Test
    fun `at font scale 1_5 the second action moves into the overflow menu`() {
        var editClicks = 0
        var splitClicks = 0
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.5f)) {
                NomadTrackTheme(darkTheme = false) {
                    ScreenHeader.Pushed(
                        title = "Stay detail",
                        onNavigationClick = {},
                        actions = listOf(
                            ScreenHeaderAction(NomadIcons.Pencil, "Edit stay") { editClicks++ },
                            ScreenHeaderAction(NomadIcons.Split, "Split stay") { splitClicks++ },
                        ),
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription("Edit stay").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithContentDescription("Split stay").fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithContentDescription("More actions").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Split stay").assertIsDisplayed().performClick()
        assertEquals(1, splitClicks)
        assertEquals(0, editClicks)
    }

    @Test
    fun `below font scale 1_5 both actions stay in the header`() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.4f)) {
                NomadTrackTheme(darkTheme = false) {
                    ScreenHeader.Pushed(
                        title = "Stay detail",
                        onNavigationClick = {},
                        actions = listOf(
                            ScreenHeaderAction(NomadIcons.Pencil, "Edit stay") {},
                            ScreenHeaderAction(NomadIcons.Split, "Split stay") {},
                        ),
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription("Edit stay").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Split stay").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithContentDescription("More actions").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `overflow actions open from the more menu with their labels`() {
        var splitClicks = 0
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                ScreenHeader.Pushed(
                    title = "Stay detail",
                    onNavigationClick = {},
                    actions = listOf(
                        ScreenHeaderAction(NomadIcons.Pencil, "Edit stay") {},
                    ),
                    overflowActions = listOf(
                        ScreenHeaderAction(NomadIcons.Split, "Split stay") { splitClicks++ },
                    ),
                )
            }
        }

        composeRule.onNodeWithContentDescription("More actions").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Split stay").assertIsDisplayed().performClick()
        assertEquals(1, splitClicks)
    }

    @Test
    fun `labelled header action is a 48 dp quiet action that wraps below the title at large font`() {
        var addClicks = 0
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                NomadTrackTheme(darkTheme = false) {
                    ScreenHeader.Pushed(
                        title = "Alle Aufenthalte",
                        onNavigationClick = {},
                        labelledAction = ScreenHeaderLabelledAction(
                            label = "Aufenthalt hinzufügen",
                            onClick = { addClicks++ },
                            icon = NomadIcons.Plus,
                        ),
                    )
                }
            }
        }

        val title = composeRule.onNodeWithText("Alle Aufenthalte").fetchSemanticsNode().boundsInRoot
        val action = composeRule.onNodeWithText("Aufenthalt hinzufügen")
        action.assertIsDisplayed()
        val bounds = action.fetchSemanticsNode().boundsInRoot
        val touch = with(composeRule.density) { 48.dp.toPx() }
        assertTrue("action height ${bounds.height}", bounds.height >= touch)
        assertTrue("action (${bounds.top}) wraps below title (${title.bottom})", bounds.top >= title.bottom)
        action.performClick()
        assertEquals(1, addClicks)
    }

    @Test
    fun `long German pushed title wraps instead of truncating`() {
        Locale.setDefault(Locale.GERMANY)
        val longTitle = "Aufenthaltsgenehmigung und Einreisebedingungen"
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                NomadTrackTheme(darkTheme = false) {
                    ScreenHeader.Pushed(
                        title = longTitle,
                        subtitle = "Deutschland · nationales Visum für Langzeitaufenthalte (Typ D)",
                        onNavigationClick = {},
                    )
                }
            }
        }

        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(longTitle).performSemanticsAction(SemanticsActions.GetTextLayoutResult) {
            it(results)
        }
        val layout = results.single()
        val bounds = composeRule.onNodeWithText(longTitle).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "title wraps on at least two lines: lines=${layout.lineCount} size=${layout.size} " +
                "constraints=${layout.layoutInput.constraints} bounds=$bounds text=${layout.layoutInput.text}",
            layout.lineCount >= 2,
        )
        assertTrue(
            "no line is ellipsized",
            (0 until layout.lineCount).none { layout.isLineEllipsized(it) },
        )
    }

    @Test
    fun `screen scaffold keeps content below the header at rest and shows the divider only after scrolling`() {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                ScreenScaffold(
                    topBar = {
                        ScreenHeader.TopLevel(
                            title = "Today",
                            subtitle = "26 Dec · Tracking on",
                            onProfileClick = {},
                            onSettingsClick = {},
                        )
                    },
                ) { innerPadding ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().testTag("header_test_list"),
                        contentPadding = innerPadding,
                    ) {
                        items((0 until 20).toList()) { index ->
                            Text(
                                text = "Row $index",
                                modifier = Modifier.fillMaxWidth().height(64.dp).testTag("row_$index"),
                            )
                        }
                    }
                }
            }
        }

        val header = composeRule.onNodeWithTag("screen_header").fetchSemanticsNode().boundsInRoot
        val firstRow = composeRule.onNodeWithTag("row_0").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "first row (${firstRow.top}) starts below header (${header.bottom})",
            firstRow.top >= header.bottom,
        )
        assertTrue(
            "no divider before the content scrolls under the header",
            composeRule.onAllNodesWithTag("screen_header_divider").fetchSemanticsNodes().isEmpty(),
        )

        composeRule.onNodeWithTag("header_test_list").performTouchInput { swipeUp() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("screen_header_divider").assertIsDisplayed()
        val headerAfter = composeRule.onNodeWithTag("screen_header").fetchSemanticsNode().boundsInRoot
        assertEquals("header stays pinned", header.top, headerAfter.top, 0.5f)
        assertEquals("header keeps its height when the divider appears", header.height, headerAfter.height, 0.5f)
    }

    @Test
    fun `pushed header with actions stays pinned and shows the divider on scroll`() {
        composeRule.setContent {
            NomadTrackTheme(darkTheme = false) {
                ScreenScaffold(
                    topBar = {
                        ScreenHeader.Pushed(
                            title = "Visa",
                            subtitle = "Thailand · Tourist",
                            onNavigationClick = {},
                            actions = listOf(
                                ScreenHeaderAction(NomadIcons.Pencil, "Edit") {},
                                ScreenHeaderAction(NomadIcons.Split, "Split stay") {},
                            ),
                        )
                    },
                ) { innerPadding ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().testTag("pushed_test_list"),
                        contentPadding = innerPadding,
                    ) {
                        items((0 until 20).toList()) { index ->
                            Text(
                                text = "Row $index",
                                modifier = Modifier.fillMaxWidth().height(64.dp).testTag("pushed_row_$index"),
                            )
                        }
                    }
                }
            }
        }

        val header = composeRule.onNodeWithTag("screen_header").fetchSemanticsNode().boundsInRoot
        val firstRow = composeRule.onNodeWithTag("pushed_row_0").fetchSemanticsNode().boundsInRoot
        assertTrue(firstRow.top >= header.bottom)
        assertTrue(composeRule.onAllNodesWithTag("screen_header_divider").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithTag("pushed_test_list").performTouchInput { swipeUp() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("screen_header_divider").assertIsDisplayed()
        composeRule.onNodeWithText("Visa").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Edit").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Split stay").assertIsDisplayed()
        val headerAfter = composeRule.onNodeWithTag("screen_header").fetchSemanticsNode().boundsInRoot
        assertEquals(header.top, headerAfter.top, 0.5f)
        assertEquals("header keeps its height when the divider appears", header.height, headerAfter.height, 0.5f)
    }

    @Test
    fun `no raw top bar or floating action button remains in app main sources`() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "androidApp/src/main/kotlin") }
            .first { it.isDirectory }
        val names = listOf(
            "LargeTopAppBar",
            "TopAppBar",
            "CenterAlignedTopAppBar",
            "MediumTopAppBar",
            "SmallTopAppBar",
            "FloatingActionButton",
            "ExtendedFloatingActionButton",
        ).joinToString("|")
        val call = Regex("""\b($names)\s*\(""")
        val import = Regex("""import\s+androidx\.compose\.material3\.($names)\b""")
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
        assertTrue("Raw top bars or FABs found:\n${offenders.joinToString("\n")}", offenders.isEmpty())
    }
}
