// The Builder's test fixture: the game's :core:domain at its starter state, trimmed to the desktop JVM target
// (the real module also builds for Android and iOS) so the Builder's tests need no Android SDK.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    jvm("desktop")
    jvmToolchain(21)

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
