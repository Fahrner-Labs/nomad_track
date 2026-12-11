plugins {
    `kotlin-dsl`
}

repositories {
    mavenCentral()
}

// The version grammar and formula are pure Kotlin so they can be unit-tested
// apart from Gradle (see AndroidVersionTest). JUnit 4 matches the rest of the
// repository's tests.
dependencies {
    testImplementation("junit:junit:4.13.2")
}
