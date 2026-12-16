package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.ui.graphics.vector.VectorPath
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `docs/design/icons.md` is the source of the Lucide names the app ships. Every Lucide name
 * in the three tables (and the inline names for the flag, briefcase alternative and
 * circle-play) must exist in `NomadIcons`, and every vector must have drawing commands.
 */
class NomadIconsTest {
    private val iconsMd: String = locate("docs/design/icons.md").readText()

    @Test
    fun everyLucideNameInIconsMdExistsInNomadIcons() {
        val documented = documentedLucideNames()
        assertTrue("expected names parsed from icons.md", documented.isNotEmpty())
        assertEquals(documented, NomadIcons.lucideNames.toSet())
    }

    @Test
    fun everyIconVectorHasDrawingCommands() {
        assertEquals(NomadIcons.lucideNames.size + 3, NomadIcons.all.size)
        for ((name, vector) in NomadIcons.all) {
            assertTrue("$name: empty viewport", vector.defaultWidth.value > 0f)
            val hasDrawing = (0 until vector.root.size).any { index ->
                val node = vector.root[index]
                node is VectorPath && node.pathData.isNotEmpty()
            }
            assertTrue("$name: no drawing commands", hasDrawing)
        }
    }

    private fun documentedLucideNames(): Set<String> {
        val names = mutableSetOf<String>()
        for (line in iconsMd.lineSequence()) {
            if (!line.startsWith("|")) continue
            val cells = line.split("|").drop(1).dropLast(1).map { it.trim() }
            if (cells.size >= 5) {
                val lucide = cells[3]
                if (LUCIDE_NAME.matches(lucide)) names += lucide
            } else if (cells.size >= 2) {
                val lucide = cells[1]
                if (LUCIDE_NAME.matches(lucide)) names += lucide
            }
        }
        names += setOf("flag", "briefcase", "circle-play")
        return names
    }

    private fun locate(path: String): File =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, path) }
            .first { it.exists() }

    private companion object {
        val LUCIDE_NAME = Regex("[a-z][a-z0-9-]*")
    }
}
