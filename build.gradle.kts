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
}
// The CI and pre-commit gate. Temporarily narrower than `check`, which is not green yet (Kotlin/Native test names,
// Detekt not covering the KMP modules, migration verification on Windows). The ticket "Make ./gradlew check green"
// switches this to `check`; until then everyone runs `./gradlew gate`.
tasks.register("gate") {
    group = "verification"
    description = "Detekt, host tests, iOS compile, Android lint and the debug build."
    dependsOn(
        ":androidApp:detekt",
        ":sharedLogic:testAndroidHostTest",
        ":sharedUI:testAndroidHostTest",
        ":sharedLogic:compileKotlinIosSimulatorArm64",
        ":androidApp:lintDebug",
        ":androidApp:assembleDebug",
    )
}
