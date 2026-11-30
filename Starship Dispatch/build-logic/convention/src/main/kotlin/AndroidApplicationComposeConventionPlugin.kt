import com.android.build.api.dsl.ApplicationExtension
import com.pumpkincoding.starshipdispatch.convention.configureAndroidCompose
import com.pumpkincoding.starshipdispatch.convention.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType

class AndroidApplicationComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply(libs.findPlugin("convention-android-application").get().get().pluginId)
                apply("org.jetbrains.kotlin.plugin.compose")
            }
            configureAndroidCompose(extensions.getByType<ApplicationExtension>())
        }
    }
}
