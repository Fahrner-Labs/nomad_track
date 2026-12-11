import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {

    @Suppress("UnstableApiUsage")
    android {
       namespace = "com.fahrnerlabs.nomadtrack.ui.resources"
       compileSdk = libs.versions.android.compileSdk.get().toInt()
       minSdk = libs.versions.android.minSdk.get().toInt()

       compilerOptions {
           jvmTarget = JvmTarget.JVM_17
       }
       androidResources {
           enable = true
       }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            // api, not implementation: the generated (public) Res class exposes
            // StringResource types, so consumers like androidApp compile against them.
            api(libs.compose.components.resources)
        }
    }
}

compose.resources {
    // Public + stable package so androidApp keeps importing the same generated Res class.
    publicResClass = true
    packageOfResClass = "com.fahrnerlabs.nomadtrack.ui.resources"
}
