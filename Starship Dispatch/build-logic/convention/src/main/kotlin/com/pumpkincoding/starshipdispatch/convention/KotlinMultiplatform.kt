package com.pumpkincoding.starshipdispatch.convention

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Android + iOS for every KMP module, plus a desktop JVM target: the game's rules and the console demo
 * run on it, and its tests run without an Android device or a Mac (./gradlew :core:domain:desktopTest).
 * And a browser target (Kotlin/Wasm) for the web build of the game.
 */
internal fun Project.configureKotlinMultiplatform() {
    extensions.configure<KotlinMultiplatformExtension> {
        extensions.configure<KotlinMultiplatformAndroidLibraryExtension> {
            compileSdk = libs.intVersion("projectCompileSdkVersion")
            minSdk = libs.intVersion("projectMinSdkVersion")
            namespace = pathToPackageName()

            // Host (JVM) tests: commonTest + androidHostTest → testAndroidHostTest
            withHostTest {}

            // Device tests: commonTest + androidDeviceTest → connectedAndroidDeviceTest. They run commonTest on
            // Android's own runtime, which differs from the JVM (its regex engine is ICU, for example).
            withDeviceTestBuilder {
                sourceSetTreeName = "test"
            }.configure {
                instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }
        }

        listOf(iosArm64(), iosSimulatorArm64()).forEach { iosTarget ->
            iosTarget.binaries.framework {
                baseName = this@configureKotlinMultiplatform.pathToFrameworkName()
            }
        }

        jvm("desktop")

        // The browser build (Kotlin/Wasm): the game's playable web link. Its tests are off: they'd need a headless
        // browser and, for Compose modules, Skiko bundled per module. commonTest runs on desktop and Android
        // instead, and the web build is checked by building it and playing it in a browser.
        @OptIn(ExperimentalWasmDsl::class)
        wasmJs {
            browser {
                testTask { enabled = false }
            }
        }

        applyDefaultHierarchyTemplate()

        compilerOptions {
            freeCompilerArgs.add("-Xexpect-actual-classes")
            freeCompilerArgs.add("-opt-in=kotlin.RequiresOptIn")
        }
    }
    tasks.matching { it.isWasmJsTestTask() }.configureEach { enabled = false }
    configureKotlinJvm()
}

/**
 * Every web test task (compiling, linking and running the browser tests, and Compose's check of their setup). They're
 * off because the browser tests don't run (see the wasmJs target); linking them also ran the Kotlin daemon out of
 * memory. The production web build has no "Test" in its task names.
 */
internal fun org.gradle.api.Task.isWasmJsTestTask(): Boolean =
    name.contains("WasmJs", ignoreCase = true) && name.contains("Test")
