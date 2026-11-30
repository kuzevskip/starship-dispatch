package com.pumpkincoding.starshipdispatch.convention

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

internal fun Project.configureKotlinAndroid(applicationExtension: ApplicationExtension) {
    with(applicationExtension) {
        compileSdk = libs.intVersion("projectCompileSdkVersion")
        defaultConfig.minSdk = libs.intVersion("projectMinSdkVersion")

        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
    }
    configureKotlinJvm()
}

/** Every Kotlin/JVM compilation (Android and desktop) targets Java 17. */
internal fun Project.configureKotlinJvm() {
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
}
