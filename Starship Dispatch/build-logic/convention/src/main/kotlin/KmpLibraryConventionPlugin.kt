import com.pumpkincoding.starshipdispatch.convention.configureKotlinMultiplatform
import com.pumpkincoding.starshipdispatch.convention.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Base plugin for KMP modules without Compose (e.g. :core:domain). */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.android.kotlin.multiplatform.library")
                apply("org.jetbrains.kotlin.multiplatform")
                apply("org.jetbrains.kotlin.plugin.serialization")
            }

            configureKotlinMultiplatform()

            dependencies {
                "commonMainImplementation"(libs.findLibrary("kotlinx-serialization-json").get())
                "commonTestImplementation"(libs.findLibrary("kotlin-test").get())
                "commonTestImplementation"(libs.findLibrary("assertk").get())
                "androidDeviceTestImplementation"(libs.findLibrary("androidx-testRunner").get())
            }
        }
    }
}
