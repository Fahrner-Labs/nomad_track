package com.fahrnerlabs.nomadtrack.quality

data class SourceFile(val path: String, val content: String)

data class DebugReferenceViolation(val mainPath: String, val symbol: String)

/**
 * Finds references in `src/main` to declarations or packages that exist only in `src/debug`.
 *
 * The release build does not put `src/debug` on its compile classpath, but the gate only builds the debug
 * variant, so a `src/main` reference to a debug-only class would otherwise reach `main` unnoticed. The scan
 * ignores comments so a mention in KDoc does not count as a reference.
 */
object MainDebugReferenceCheck {

    private val declaration = Regex(
        """^(?:(?:public|internal|private|protected|open|abstract|sealed|data|enum|value|annotation|expect|actual|suspend|inline|const|lateinit|override|tailrec|operator|infix|external)\s+)*(?:class|interface|object|fun|val|var)\s+([A-Za-z_][A-Za-z0-9_]*)""",
        RegexOption.MULTILINE,
    )
    private val packageName = Regex("""^package\s+([A-Za-z_][A-Za-z0-9_.]*)""", RegexOption.MULTILINE)

    fun findViolations(
        mainSources: List<SourceFile>,
        debugSources: List<SourceFile>,
    ): List<DebugReferenceViolation> {
        val debugDeclarations = debugSources.flatMap { it.content.stripComments().topLevelDeclarations() }.toSet()
        val mainDeclarations = mainSources.flatMap { it.content.stripComments().topLevelDeclarations() }.toSet()
        val debugOnlyNames = debugDeclarations - mainDeclarations
        val debugPackages = debugSources.flatMap { it.content.stripComments().packages() }.toSet() -
            mainSources.flatMap { it.content.stripComments().packages() }.toSet()

        val violations = mutableListOf<DebugReferenceViolation>()
        for (source in mainSources) {
            val code = source.content.stripComments()
            for (name in debugOnlyNames) {
                if (Regex("""\b${Regex.escape(name)}\b""").containsMatchIn(code)) {
                    violations += DebugReferenceViolation(source.path, name)
                }
            }
            for (pkg in debugPackages) {
                if (code.contains(pkg)) {
                    violations += DebugReferenceViolation(source.path, pkg)
                }
            }
        }
        return violations.distinct().sortedWith(compareBy({ it.mainPath }, { it.symbol }))
    }

    private fun String.topLevelDeclarations(): List<String> =
        declaration.findAll(this).map { it.groupValues[1] }.toList()

    private fun String.packages(): List<String> =
        packageName.findAll(this).map { it.groupValues[1] }.toList()

    private fun String.stripComments(): String =
        replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "")
            .replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), "")
            .replace(Regex("""//[^\n]*"""), "")
}
