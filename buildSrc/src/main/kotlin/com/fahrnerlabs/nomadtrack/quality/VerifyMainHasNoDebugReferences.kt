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

abstract class VerifyMainHasNoDebugReferences : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val mainSources: ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val debugSources: ConfigurableFileCollection

    @get:Internal
    abstract val projectRoot: DirectoryProperty

    @TaskAction
    fun check() {
        val root = projectRoot.get().asFile
        fun sources(files: Set<java.io.File>): List<SourceFile> = files.map {
            SourceFile(it.relativeTo(root).invariantSeparatorsPath, it.readText())
        }
        val violations = MainDebugReferenceCheck.findViolations(
            mainSources = sources(mainSources.files),
            debugSources = sources(debugSources.files),
        )
        if (violations.isNotEmpty()) {
            throw GradleException(
                "main sources reference debug-only declarations or packages:\n" +
                    violations.joinToString("\n") { " - ${it.mainPath}: ${it.symbol}" },
            )
        }
    }
}
