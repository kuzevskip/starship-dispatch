import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import com.pumpkincoding.starshipdispatch.convention.configureKotlinJvm
import com.pumpkincoding.starshipdispatch.convention.intVersion
import com.pumpkincoding.starshipdispatch.convention.isWasmJsTestTask
import com.pumpkincoding.starshipdispatch.convention.libs
import com.pumpkincoding.starshipdispatch.convention.pathToPackageName
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * The :composeApp module: a KMP library (Gradle 9 doesn't allow com.android.application in a KMP module)
 * with Compose, the shared UI, and the iOS framework the Xcode project embeds. Android, iOS, and the browser
 * (Kotlin/Wasm) for the web build.
 */
class CmpApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.android.kotlin.multiplatform.library")
                apply("org.jetbrains.kotlin.multiplatform")
                apply("org.jetbrains.compose")
                apply("org.jetbrains.kotlin.plugin.compose")
                apply("org.jetbrains.kotlin.plugin.serialization")
            }

            extensions.configure<KotlinMultiplatformExtension> {
                extensions.configure<KotlinMultiplatformAndroidLibraryExtension> {
                    compileSdk = libs.intVersion("projectCompileSdkVersion")
                    minSdk = libs.intVersion("projectMinSdkVersion")
                    namespace = pathToPackageName()
                    androidResources {
                        enable = true
                    }
                    withHostTest {
                        isIncludeAndroidResources = true
                    }
                    withDeviceTestBuilder {
                        sourceSetTreeName = "test"
                    }.configure {
                        instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                    }
                }

                listOf(iosArm64(), iosSimulatorArm64()).forEach { iosTarget ->
                    iosTarget.binaries.framework {
                        baseName = "ComposeApp"
                        isStatic = true
                    }
                }

                // The web build: ./gradlew :composeApp:wasmJsBrowserDistribution. Its browser tests are off, as in
                // the library modules (configureKotlinMultiplatform): commonTest runs on Android instead.
                @OptIn(ExperimentalWasmDsl::class)
                wasmJs {
                    outputModuleName.set("composeApp")
                    browser {
                        commonWebpackConfig {
                            outputFileName = "composeApp.js"
                        }
                        testTask { enabled = false }
                    }
                    binaries.executable()
                }

                applyDefaultHierarchyTemplate()
            }
            tasks.matching { it.isWasmJsTestTask() }.configureEach { enabled = false }
            configureKotlinJvm()

            dependencies {
                "commonMainImplementation"(libs.findLibrary("jetbrains-compose-runtime").get())
                "commonMainImplementation"(libs.findLibrary("jetbrains-compose-foundation").get())
                "commonMainImplementation"(libs.findLibrary("jetbrains-compose-material3").get())
                "commonMainImplementation"(libs.findLibrary("jetbrains-compose-ui").get())
                "commonMainImplementation"(libs.findLibrary("jetbrains-compose-components-resources").get())
                "commonMainImplementation"(libs.findLibrary("jetbrains-compose-ui-tooling-preview").get())
                "commonTestImplementation"(libs.findLibrary("kotlin-test").get())
                "androidDeviceTestImplementation"(libs.findLibrary("androidx-testRunner").get())
                // Android previews: KMP modules have no debugImplementation, so tooling goes in androidMain
                "androidMainImplementation"(libs.findLibrary("androidx-compose-ui-tooling").get())
            }
        }
    }
}
