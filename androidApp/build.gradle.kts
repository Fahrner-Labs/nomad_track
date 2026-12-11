import com.fahrnerlabs.nomadtrack.release.AndroidVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The version comes from the release tag `android-vX.Y.Z[-rcN]`, passed by the
// release lane as -PandroidReleaseTag (DiveHub ADR 0077 D4/D5). A local build
// that names no tag reports 0.1.0-dev / 1. The tag grammar and the versionCode
// formula live in buildSrc (AndroidVersion) next to their unit tests.
val androidReleaseTag = providers.gradleProperty("androidReleaseTag").orNull
val appVersion = androidReleaseTag?.let(AndroidVersion::parseTag)
val appVersionName = appVersion?.versionName ?: AndroidVersion.DEV_VERSION_NAME
val appVersionCode = appVersion?.versionCode ?: AndroidVersion.DEV_VERSION_CODE

// Release signing reads four environment variables and never falls back to the
// debug key (ADR 0077 D2/D6). When any is missing, preReleaseBuild fails below;
// a local check uses a throwaway keystore (docs/releases.md).
val releaseSigningEnv = listOf(
    "ANDROID_RELEASE_KEYSTORE_PATH",
    "ANDROID_RELEASE_KEYSTORE_PASSWORD",
    "ANDROID_RELEASE_KEY_ALIAS",
    "ANDROID_RELEASE_KEY_PASSWORD",
)
val missingReleaseSigningEnv = releaseSigningEnv.filter {
    providers.environmentVariable(it).orNull.isNullOrBlank()
}

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.roborazzi)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}
dependencies {
    implementation(projects.sharedLogic)
    implementation(projects.uiResources)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.haze)
    implementation(libs.haze.materials)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.runtime)
    implementation(libs.compose.components.resources)
    implementation(libs.compose.material.icons.core)

    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodelCompose)
    implementation(libs.androidx.lifecycle.runtimeCompose)

    implementation(libs.koin.android)
    implementation(libs.koin.core)
    implementation(libs.koin.compose)
    implementation(libs.koin.compose.viewmodel)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.datetime)
    implementation(libs.kotlinx.coroutines.core)

    implementation(libs.playServices.location)
    implementation(libs.kotlinx.coroutines.playServices)
    implementation(libs.kermit)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.exifinterface)
    implementation(libs.maplibre.android)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)

    // Roborazzi renders the Compose screens on the JVM with Robolectric; the
    // goldens are committed under src/test/screenshots and reviewed in the PR.
    testImplementation(libs.junit)
    testImplementation(libs.androidx.testExt.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.compose.uiTestJunit4)
    debugImplementation(libs.compose.uiTestManifest)
}

android {
    namespace = "com.fahrnerlabs.nomadtrack"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.fahrnerlabs.nomadtrack"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = appVersionCode
        versionName = appVersionName
    }

    lint {
        // Freezes the pre-existing lint errors so new ones fail the gate. The ticket
        // "Make ./gradlew check green" fixes them and shrinks this file to nothing.
        baseline = file("lint-baseline.xml")
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildFeatures {
        buildConfig = true
    }
    testOptions {
        unitTests {
            // Robolectric and Compose need the merged resources and manifest of
            // the debug variant, not the empty local-unit-test stubs.
            isIncludeAndroidResources = true
        }
    }
    signingConfigs {
        // Project-pinned debug keystore (committed — carries no secrets; the debug
        // password/alias are the universal AOSP defaults). Pinning keeps every
        // machine's builds signature-compatible with the installed app, so in-place
        // updates never hit INSTALL_FAILED_UPDATE_INCOMPATIBLE after a machine
        // switch. Replace with a real release key + Play App Signing before any
        // store upload.
        create("pinnedDebug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (missingReleaseSigningEnv.isEmpty()) {
            create("release") {
                storeFile = file(providers.environmentVariable("ANDROID_RELEASE_KEYSTORE_PATH").get())
                storePassword = providers.environmentVariable("ANDROID_RELEASE_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("ANDROID_RELEASE_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("ANDROID_RELEASE_KEY_PASSWORD").get()
            }
        }
    }
    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("pinnedDebug")
            buildConfigField("boolean", "SEED_SAMPLE_DATA", "true")
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Only the real upload key signs a release build. The guard below
            // fails the build when any signing variable is missing.
            if (missingReleaseSigningEnv.isEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
            buildConfigField("boolean", "SEED_SAMPLE_DATA", "false")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Fail before packaging a release when signing is not configured, instead of
// producing an unsigned (or debug-signed) artefact (ADR 0077 D6). The variables
// are read through Providers so the action stays configuration-cache safe.
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    val signingEnv = releaseSigningEnv.map { it to providers.environmentVariable(it) }
    doFirst {
        val missing = signingEnv.filter { (_, value) -> value.orNull.isNullOrBlank() }.map { it.first }
        if (missing.isNotEmpty()) {
            throw GradleException("release signing env vars not set: ${missing.joinToString(", ")}")
        }
    }
}

// Goldens live in the source tree so a UI change and its new screenshots travel
// in the same pull request. `recordRoborazziDebug` rewrites them in place; do not
// record by hand into build/outputs.
roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

// Robolectric renders text with native libraries, so the committed goldens are the Linux render — the platform CI
// uses. Warn at record time so a Windows or macOS recording is not committed by accident. See
// docs/agents/design.md#recording-platform.
tasks.configureEach {
    if (name == "recordRoborazziDebug") {
        doFirst {
            val os = System.getProperty("os.name")
            logger.lifecycle(
                "Recording screenshot goldens on $os. The committed goldens are the Linux render (CI); " +
                    "see docs/agents/design.md.",
            )
            if (!os.startsWith("Linux")) {
                logger.warn(
                    "Screenshot goldens recorded on $os are not the reference platform and must not be committed. " +
                        "Re-record on Linux, for example in a Paperclip agent workspace.",
                )
            }
        }
    }
}

tasks.register<Zip>("collectScreenshotGoldens") {
    group = "verification"
    description = "Packs the screenshot goldens for review without opening the repository."
    from(file("src/test/screenshots")) {
        include("*.png")
    }
    archiveFileName.set("nomadtrack-screenshots.zip")
    destinationDirectory.set(layout.buildDirectory.dir("screenshots"))
}
