package com.fahrnerlabs.nomadtrack.quality

data class KitViolation(
    val path: String,
    val line: Int,
    val usage: String,
    val replacement: String,
)

/**
 * Finds raw Material 3 components in app sources that must go through the NomadTrack kit.
 *
 * Banned: M3 buttons (raw `Button`, `FilledTonalButton`, `OutlinedButton`, `TextButton`), top bars
 * (`TopAppBar`, `LargeTopAppBar`, `CenterAlignedTopAppBar`), `material-icons-extended` `Icons.*`,
 * floating action buttons (`FloatingActionButton`, `ExtendedFloatingActionButton`), `NavigationBarItem`
 * outside `NomadNavigationBar`, and raw `AlertDialog` outside `NomadDialog`.
 *
 * Comments and string literals are ignored so a mention in KDoc or a label does not count.
 */
object ScreenKitCheck {

    private data class Rule(
        val usage: String,
        val replacement: String,
        val pattern: Regex,
    )

    private fun call(name: String) = Regex("""\b${Regex.escape(name)}\s*\(""")

    private val screenHeaderToken = Regex("""\bScreenHeader\b""")

    private val rules = listOf(
        Rule("raw Button", "NomadButton", call("Button")),
        Rule("raw FilledTonalButton", "NomadButton", call("FilledTonalButton")),
        Rule("raw OutlinedButton", "NomadButton", call("OutlinedButton")),
        Rule("raw TextButton", "NomadButton", call("TextButton")),
        Rule("raw TopAppBar", "ScreenHeader", call("TopAppBar")),
        Rule("raw LargeTopAppBar", "ScreenHeader", call("LargeTopAppBar")),
        Rule("raw CenterAlignedTopAppBar", "ScreenHeader", call("CenterAlignedTopAppBar")),
        Rule("raw Icons.* from material-icons-extended", "NomadIcons", Regex("""\bIcons\s*\.""")),
        Rule("raw FloatingActionButton", "NomadButton (inline, no FAB)", call("FloatingActionButton")),
        Rule(
            "raw ExtendedFloatingActionButton",
            "NomadButton (inline, no FAB)",
            call("ExtendedFloatingActionButton"),
        ),
        Rule("raw NavigationBarItem", "NomadNavigationBar", call("NavigationBarItem")),
        Rule("raw AlertDialog", "NomadDialog", call("AlertDialog")),
    )

    /** Kit component files allowed to call raw Material 3 components, with the reason. */
    val ALLOWED_FILES: Map<String, String> = mapOf(
        "androidApp/src/main/kotlin/com/fahrnerlabs/nomadtrack/ui/components/NomadButton.kt" to
            "Kit button; raw M3 buttons and FABs are allowed here only.",
        "androidApp/src/main/kotlin/com/fahrnerlabs/nomadtrack/ui/components/ScreenHeader.kt" to
            "Kit header; raw M3 top bars are allowed here only.",
        "androidApp/src/main/kotlin/com/fahrnerlabs/nomadtrack/ui/components/NomadNavigationBar.kt" to
            "Kit navigation bar; NavigationBarItem is allowed here only.",
        "androidApp/src/main/kotlin/com/fahrnerlabs/nomadtrack/ui/components/NomadDialog.kt" to
            "Kit dialog; raw AlertDialog is allowed here only.",
    )

    fun findViolations(
        sources: List<SourceFile>,
        allowedFiles: Map<String, String> = ALLOWED_FILES,
    ): List<KitViolation> {
        val violations = mutableListOf<KitViolation>()
        for (source in sources) {
            if (source.path in allowedFiles) continue
            val stripped = source.content.withoutCommentsAndStrings()
            val lines = stripped.split('\n')
            lines.forEachIndexed { index, line ->
                for (rule in rules) {
                    if (rule.pattern.containsMatchIn(line)) {
                        violations += KitViolation(
                            path = source.path,
                            line = index + 1,
                            usage = rule.usage,
                            replacement = rule.replacement,
                        )
                    }
                }
                if (screenHeaderToken.containsMatchIn(stripped) && call("Scaffold").containsMatchIn(line)) {
                    violations += KitViolation(
                        path = source.path,
                        line = index + 1,
                        usage = "raw Scaffold with ScreenHeader",
                        replacement = "ScreenScaffold",
                    )
                }
            }
        }
        return violations.sortedWith(compareBy({ it.path }, { it.line }, { it.usage }))
    }

    private fun String.withoutCommentsAndStrings(): String {
        val out = StringBuilder(length)
        var i = 0
        var blockDepth = 0
        while (i < length) {
            val c = this[i]
            val next = if (i + 1 < length) this[i + 1] else '\u0000'
            if (blockDepth > 0) {
                when {
                    c == '/' && next == '*' -> {
                        blockDepth++
                        out.append("  ")
                        i += 2
                    }
                    c == '*' && next == '/' -> {
                        blockDepth--
                        out.append("  ")
                        i += 2
                    }
                    else -> {
                        out.append(if (c == '\n') '\n' else ' ')
                        i++
                    }
                }
            } else {
                when {
                    c == '/' && next == '/' -> {
                        while (i < length && this[i] != '\n') {
                            out.append(' ')
                            i++
                        }
                    }
                    c == '/' && next == '*' -> {
                        blockDepth = 1
                        out.append("  ")
                        i += 2
                    }
                    c == '"' && i + 2 < length && this[i + 1] == '"' && this[i + 2] == '"' -> {
                        out.append("   ")
                        i += 3
                        while (i < length) {
                            if (this[i] == '"' && i + 2 < length &&
                                this[i + 1] == '"' && this[i + 2] == '"'
                            ) {
                                out.append("   ")
                                i += 3
                                break
                            }
                            out.append(if (this[i] == '\n') '\n' else ' ')
                            i++
                        }
                    }
                    c == '"' -> {
                        out.append(' ')
                        i++
                        while (i < length) {
                            when {
                                this[i] == '\\' && i + 1 < length -> {
                                    out.append("  ")
                                    i += 2
                                }
                                this[i] == '"' -> {
                                    out.append(' ')
                                    i++
                                    break
                                }
                                else -> {
                                    out.append(if (this[i] == '\n') '\n' else ' ')
                                    i++
                                }
                            }
                        }
                    }
                    c == '\'' -> {
                        out.append(' ')
                        i++
                        while (i < length) {
                            when {
                                this[i] == '\\' && i + 1 < length -> {
                                    out.append("  ")
                                    i += 2
                                }
                                this[i] == '\'' -> {
                                    out.append(' ')
                                    i++
                                    break
                                }
                                else -> {
                                    out.append(if (this[i] == '\n') '\n' else ' ')
                                    i++
                                }
                            }
                        }
                    }
                    else -> {
                        out.append(c)
                        i++
                    }
                }
            }
        }
        return out.toString()
    }
}
