import com.pumpkincoding.starshipdispatch.convention.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** cmp.library plus the presentation stack: Koin, Navigation, Lifecycle, and core:presentation / core:designsystem. */
class CmpFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(libs.findPlugin("convention-cmp-library").get().get().pluginId)

            dependencies {
                "commonMainImplementation"(project(":core:presentation"))
                "commonMainImplementation"(project(":core:designsystem"))
                "commonMainImplementation"(project(":core:domain"))

                "commonMainImplementation"(libs.findLibrary("koin-core").get())
                "commonMainImplementation"(libs.findLibrary("koin-compose").get())
                "commonMainImplementation"(libs.findLibrary("koin-compose-viewmodel").get())
                "commonMainImplementation"(libs.findLibrary("jetbrains-lifecycle-viewmodel").get())
                "commonMainImplementation"(libs.findLibrary("jetbrains-lifecycle-viewmodel-compose").get())
                "commonMainImplementation"(libs.findLibrary("jetbrains-lifecycle-runtime-compose").get())
                "commonMainImplementation"(libs.findLibrary("jetbrains-navigation-compose").get())
                "commonMainImplementation"(libs.findLibrary("kotlinx-coroutines-core").get())

                "commonTestImplementation"(libs.findLibrary("kotlinx-coroutines-test").get())
                "commonTestImplementation"(libs.findLibrary("turbine").get())
            }
        }
    }
}
