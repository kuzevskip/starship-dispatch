import com.android.build.api.dsl.ApplicationExtension
import com.pumpkincoding.starshipdispatch.convention.configureKotlinAndroid
import com.pumpkincoding.starshipdispatch.convention.intVersion
import com.pumpkincoding.starshipdispatch.convention.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")

            extensions.configure<ApplicationExtension> {
                namespace = libs.findVersion("projectApplicationId").get().toString()

                defaultConfig {
                    applicationId = libs.findVersion("projectApplicationId").get().toString()
                    targetSdk = libs.intVersion("projectTargetSdkVersion")
                    versionCode = libs.intVersion("projectVersionCode")
                    versionName = libs.findVersion("projectVersionName").get().toString()
                }
                packaging {
                    resources {
                        excludes += "/META-INF/{AL2.0,LGPL2.1}"
                    }
                }
                buildTypes {
                    getByName("release") {
                        isMinifyEnabled = false
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro",
                        )
                    }
                }

                configureKotlinAndroid(this)
            }
        }
    }
}
