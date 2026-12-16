package com.fahrnerlabs.nomadtrack.quality

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

abstract class VerifyNomadKitUsage : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:Internal
    abstract val projectRoot: DirectoryProperty

    @TaskAction
    fun check() {
        val root = projectRoot.get().asFile
        val sourceFiles = sources.files.map {
            SourceFile(it.relativeTo(root).invariantSeparatorsPath, it.readText())
        }
        val violations = ScreenKitCheck.findViolations(sourceFiles)
        if (violations.isNotEmpty()) {
            throw GradleException(
                "Raw Material 3 components in app sources (use the kit component instead):\n" +
                    violations.joinToString("\n") {
                        " - ${it.path}:${it.line}: ${it.usage}; use ${it.replacement}"
                    },
            )
        }
    }
}
