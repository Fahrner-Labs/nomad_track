import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

// Release signing is driven by a gitignored `keystore.properties` at the repo
// root (see keystore.properties.template). When it's absent — CI, a fresh
// clone, everyday dev — the release build falls back to the pinned debug key so
// nothing breaks; only a machine holding the real upload key produces an
// uploadable artifact.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) keystorePropertiesFile.inputStream().use { load(it) }
}

// Single source of truth for the app version. Bump this semver on each release;
// versionCode is derived from it (MAJOR*1_000_000 + MINOR*1_000 + PATCH) so it
// always increases monotonically and Play never rejects a re-used code.
val appVersionName = "1.0.0"
val appVersionCode = appVersionName.split(".").map(String::toInt).let { (major, minor, patch) ->
    major * 1_000_000 + minor * 1_000 + patch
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
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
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
            // Real upload key when keystore.properties is present; pinned debug
            // key otherwise so local `assembleRelease` still works.
            signingConfig = signingConfigs.findByName("release")
                ?: signingConfigs.getByName("pinnedDebug")
            buildConfigField("boolean", "SEED_SAMPLE_DATA", "false")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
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
