package com.pumpkincoding.starshipdispatch.convention

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

internal fun Project.configureAndroidCompose(applicationExtension: ApplicationExtension) {
    with(applicationExtension) {
        buildFeatures {
            compose = true
        }
    }
    dependencies {
        "implementation"(libs.findLibrary("jetbrains-compose-ui-tooling-preview").get())
        "debugImplementation"(libs.findLibrary("androidx-compose-ui-tooling").get())
    }
}
