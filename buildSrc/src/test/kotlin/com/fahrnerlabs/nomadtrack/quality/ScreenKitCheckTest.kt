package com.fahrnerlabs.nomadtrack.quality

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenKitCheckTest {

    @Test
    fun `a synthetic raw Button fails with the kit replacement`() {
        val source = SourceFile(
            "androidApp/src/main/kotlin/com/fahrnerlabs/nomadtrack/ui/screens/ExampleScreen.kt",
            """
            package com.fahrnerlabs.nomadtrack.ui.screens
            import androidx.compose.material3.Button
            @Composable fun Example() {
                Button(onClick = {}) { Text("Save") }
            }
            """.trimIndent(),
        )
        assertEquals(
            listOf(
                KitViolation(
                    path = source.path,
                    line = 4,
                    usage = "raw Button",
                    replacement = "NomadButton",
                ),
            ),
            ScreenKitCheck.findViolations(listOf(source)),
        )
    }

    @Test
    fun `every banned component maps to its kit replacement`() {
        val cases = listOf(
            "Button(onClick = {})" to "NomadButton",
            "FilledTonalButton(onClick = {})" to "NomadButton",
            "OutlinedButton(onClick = {})" to "NomadButton",
            "TextButton(onClick = {})" to "NomadButton",
            "TopAppBar(title = {})" to "ScreenHeader",
            "LargeTopAppBar(title = {})" to "ScreenHeader",
            "CenterAlignedTopAppBar(title = {})" to "ScreenHeader",
            "Icons.Filled.Delete" to "NomadIcons",
            "FloatingActionButton(onClick = {})" to "NomadButton (inline, no FAB)",
            "ExtendedFloatingActionButton(onClick = {})" to "NomadButton (inline, no FAB)",
            "NavigationBarItem(selected = true)" to "NomadNavigationBar",
            "AlertDialog(onDismissRequest = {})" to "NomadDialog",
        )
        for ((line, replacement) in cases) {
            val source = SourceFile("androidApp/src/main/kotlin/Example.kt", "fun f() {\n    $line\n}\n")
            val violations = ScreenKitCheck.findViolations(listOf(source))
            assertEquals("violation for $line", 1, violations.size)
            assertEquals("replacement for $line", replacement, violations.single().replacement)
            assertEquals("line for $line", 2, violations.single().line)
        }
    }

    @Test
    fun `kit and Material names that merely contain a banned name do not fail`() {
        val source = SourceFile(
            "androidApp/src/main/kotlin/Example.kt",
            """
            fun f() {
                NomadButton(text = "Save", onClick = {})
                IconButton(onClick = {}) { NomadIcon(NomadIcons.Plus) }
                NomadIcons.Filled.Delete
                NomadDialog(onDismissRequest = {}) {}
            }
            """.trimIndent(),
        )
        assertTrue(ScreenKitCheck.findViolations(listOf(source)).isEmpty())
    }

    @Test
    fun `comments and strings mentioning a banned component do not fail`() {
        val source = SourceFile(
            "androidApp/src/main/kotlin/Example.kt",
            """
            // Do not call Button(
            /* AlertDialog( */
            val label = "TextButton("
            val raw = ${"\"\"\""}Icons.Filled.Delete${"\"\"\""}
            """.trimIndent(),
        )
        assertTrue(ScreenKitCheck.findViolations(listOf(source)).isEmpty())
    }

    @Test
    fun `the allow-listed NomadDialog wrapper is the only raw AlertDialog place`() {
        val dialogFile = ScreenKitCheck.ALLOWED_FILES.keys.single { it.endsWith("/NomadDialog.kt") }
        val allowed = SourceFile(
            dialogFile,
            "fun f() { AlertDialog(onDismissRequest = {}) {} }",
        )
        assertTrue(ScreenKitCheck.findViolations(listOf(allowed)).isEmpty())
        val screenFile = dialogFile.replace("ui/components/NomadDialog.kt", "ui/screens/ExampleScreen.kt")
        val violation = ScreenKitCheck.findViolations(listOf(allowed.copy(path = screenFile)))
        assertEquals(1, violation.size)
        assertEquals("NomadDialog", violation.single().replacement)
    }

    @Test
    fun `a raw Scaffold used with ScreenHeader fails with ScreenScaffold`() {
        val source = SourceFile(
            "androidApp/src/main/kotlin/com/fahrnerlabs/nomadtrack/ui/screens/ExampleScreen.kt",
            """
            fun f() {
                ScreenHeader.TopLevel(title = "Today", onProfileClick = {}, onSettingsClick = {})
                Scaffold(topBar = {}) {}
            }
            """.trimIndent(),
        )
        val violation = ScreenKitCheck.findViolations(listOf(source)).single()
        assertEquals(3, violation.line)
        assertEquals("raw Scaffold with ScreenHeader", violation.usage)
        assertEquals("ScreenScaffold", violation.replacement)
    }

    @Test
    fun `the clean app source tree has no kit violations`() {
        val sourcesRoot = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "androidApp/src/main/kotlin") }
            .first { it.isDirectory }
        val projectRoot = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "androidApp/src/main/kotlin") }
            .first { it.isDirectory }
            .let { root -> generateSequence(root) { it.parentFile }.first { File(it, "androidApp").isDirectory } }
        val sources = sourcesRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .map { SourceFile(it.relativeTo(projectRoot).invariantSeparatorsPath, it.readText()) }
            .toList()
        val violations = ScreenKitCheck.findViolations(sources)
        assertTrue(
            "Kit violations on the clean tree:\n" +
                violations.joinToString("\n") {
                    "${it.path}:${it.line}: ${it.usage}; use ${it.replacement}"
                },
            violations.isEmpty(),
        )
    }
}
