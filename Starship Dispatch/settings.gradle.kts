rootProject.name = "StarshipDispatch"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

include(":androidApp")
include(":composeApp")
include(":core:domain")
include(":core:data")
include(":core:presentation")
include(":core:designsystem")
include(":feature:bridge:presentation")
include(":feature:crew:presentation")
include(":feature:onboarding:presentation")
include(":feature:sector:presentation")
include(":feature:settings:presentation")
include(":demo")
