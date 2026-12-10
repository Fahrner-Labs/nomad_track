import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.sqldelight)
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "SharedLogic"
            isStatic = true
        }
    }

    @Suppress("UnstableApiUsage")
    android {
        namespace = "com.fahrnerlabs.nomadtrack.sharedLogic"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kermit)
            implementation(libs.koin.core)
            implementation(libs.sqldelight.runtime)
            implementation(libs.sqldelight.coroutines)
            implementation(libs.sqldelight.primitive.adapters)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.koin.test)
            implementation(libs.turbine)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.kotlin.testJunit)
            implementation(libs.sqldelight.driver.sqlite)
        }
        androidMain.dependencies {
            implementation(libs.sqldelight.driver.android)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.koin.android)
        }
        iosMain.dependencies {
            implementation(libs.sqldelight.driver.native)
        }
    }
}

sqldelight {
    databases {
        create("NomadTrackDatabase") {
            packageName.set("com.fahrnerlabs.nomadtrack.data.database")
            generateAsync.set(false)
            // SQLDelight's own verification stays off: turning it on makes interface
            // generation validate the .sqm sequence, which reports duplicate evidence
            // indexes (9.sqm/11.sqm) and expects a committed v1 .db baseline. Both are
            // schema decisions owned by the schema owner (CODEOWNERS). Migration
            // correctness is covered by MigrationEquivalenceTest (androidHostTest),
            // which replays every migration over the shipped v1 schema and diffs the
            // result against a fresh Schema.create() database.
            verifyMigrations.set(false)
        }
    }
}

// sqldelight/sqldelight#5312: even with verification off, the verify task initialises
// sqlite-jdbc in a process-isolated Gradle worker whose scrubbed environment resolves
// java.io.tmpdir to the unwritable C:\WINDOWS, so it cannot load sqlite's native DLL on
// Windows. Skip only this task there so `check` stays usable; on Linux (CI and agent
// workspaces) it still runs as part of the gate.
val isWindows = System.getProperty("os.name").lowercase().contains("windows")
tasks.matching { it.name == "verifyCommonMainNomadTrackDatabaseMigration" }.configureEach {
    if (isWindows) {
        enabled = false
        logger.lifecycle("Skipping $name on Windows (sqldelight/sqldelight#5312)")
    }
}
