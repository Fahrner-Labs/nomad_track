import com.fahrnerlabs.nomadtrack.quality.VerifyMainHasNoDebugReferences
import com.fahrnerlabs.nomadtrack.quality.VerifyNomadKitUsage
import com.fahrnerlabs.nomadtrack.release.AndroidVersion

buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        // AGP 9 has built-in Kotlin and pins the Kotlin Gradle plugin at 2.2.10; this raises it to the version the
        // version catalog and the Compose compiler use. Keep it equal to `kotlin` in gradle/libs.versions.toml.
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.3.21")
    }
}

plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.sqldelight) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.detekt)
}

subprojects {
    apply(plugin = rootProject.libs.plugins.detekt.get().pluginId)

    extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
        toolVersion = rootProject.libs.versions.detekt.get()
        config.setFrom(rootProject.files("config/detekt/detekt.yml"))
        buildUponDefaultConfig = true
        autoCorrect = false
        parallel = true
        // Per-module baseline records the pre-existing structural findings
        // (long Compose composables, many-callback param lists) so the gate is
        // green while still failing on any NEW violation. Only modules with a
        // committed detekt-baseline.xml use one; others run clean.
        baseline = file("detekt-baseline.xml")
    }

    // The detekt plugin defaults to src/main/kotlin, which does not exist in the
    // KMP modules, so they report NO-SOURCE. Analyse every Kotlin source set
    // (commonMain, androidMain, iosMain and the tests) instead.
    plugins.withId("org.jetbrains.kotlin.multiplatform") {
        tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
            setSource(fileTree("src") { include("**/*.kt") })
        }
        tasks.withType<io.gitlab.arturbosch.detekt.DetektCreateBaselineTask>().configureEach {
            setSource(fileTree("src") { include("**/*.kt") })
        }
    }
}
// The release lane's verify job proves the tag grammar and reads the version it denotes from here, so the tag
// grammar has exactly one implementation (AndroidVersion in buildSrc) shared with androidApp's version fields.
tasks.register("printAndroidReleaseVersion") {
    group = "release"
    description = "Validates -PandroidReleaseTag and prints the version it denotes (tag/versionName/versionCode/prerelease)."
    val releaseTag = providers.gradleProperty("androidReleaseTag")
    doLast {
        val tag = releaseTag.orNull
            ?: throw GradleException("androidReleaseTag is not set; pass -PandroidReleaseTag=android-vX.Y.Z[-rcN]")
        val release = AndroidVersion.parseTag(tag)
        println("tag=${release.tag}")
        println("versionName=${release.versionName}")
        println("versionCode=${release.versionCode}")
        println("prerelease=${release.prerelease}")
    }
}

// The CI and pre-commit gate: the full `check` of every module (Detekt, host and
// native tests, Android lint) plus the debug build, and the buildSrc unit tests
// (the Android release tag grammar and versionCode formula).
tasks.register<GradleBuild>("buildSrcTest") {
    group = "verification"
    description = "Runs the buildSrc unit tests."
    dir = file("buildSrc")
    buildName = "buildSrcTests"
    tasks = listOf("test")
}

// `gate` builds debug only, so a src/main reference to a class that exists only in
// src/debug would pass the gate and break the release build. This cheap source scan
// catches that without needing the release signing setup.
tasks.register<VerifyMainHasNoDebugReferences>("verifyMainHasNoDebugReferences") {
    group = "verification"
    description = "Fails when androidApp/src/main references a declaration or package that exists only in src/debug."
    mainSources.from(fileTree("androidApp/src/main") { include("**/*.kt", "**/*.xml", "**/*.java") })
    debugSources.from(fileTree("androidApp/src/debug") { include("**/*.kt") })
    projectRoot.set(layout.projectDirectory)
}

tasks.register<VerifyNomadKitUsage>("verifyNomadKitUsage") {
    group = "verification"
    description = "Fails when app UI or feature code calls raw Material 3 buttons, top bars, icons, FABs, nav items or dialogs."
    sources.from(fileTree("androidApp/src/main/kotlin") { include("**/*.kt") })
    projectRoot.set(layout.projectDirectory)
}

tasks.register("gate") {
    group = "verification"
    description = "The full check of every module, the buildSrc tests and the debug build."
    dependsOn(subprojects.map { "${it.path}:check" })
    dependsOn("buildSrcTest")
    dependsOn("verifyMainHasNoDebugReferences")
    dependsOn("verifyNomadKitUsage")
    dependsOn(":androidApp:assembleDebug")
    // The screenshot tests also run under `check`, but without verification; this
    // makes a pixel change in the committed goldens fail the gate.
    dependsOn(":androidApp:verifyRoborazziDebug")
}
