package com.pumpkincoding.starshipdispatch.convention

import org.gradle.api.Project
import java.util.Locale

/** `:core:domain` → `com.pumpkincoding.starshipdispatch.core.domain` (Android namespace). */
fun Project.pathToPackageName(): String =
    "com.pumpkincoding.starshipdispatch" + path.replace(':', '.').replace('-', '_').lowercase(Locale.ROOT)

/** `:core:domain` → `CoreDomain` (iOS framework name). */
fun Project.pathToFrameworkName(): String =
    path.split(":", "-", "_", " ").joinToString("") { part ->
        part.replaceFirstChar { it.titlecase(Locale.ROOT) }
    }
