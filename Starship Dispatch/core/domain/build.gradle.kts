// The game's rules and data models (GDD Appendix A, B). Pure Kotlin: no UI, no I/O.
plugins {
    alias(libs.plugins.convention.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}

// PublishedMemoryLinesTest checks the content the style-guide loop publishes into content/.
val contentDir: File = rootProject.layout.projectDirectory.dir("content").asFile
tasks.named<Test>("desktopTest") {
    systemProperty("starship.content.dir", contentDir.absolutePath)
    inputs.files(fileTree(contentDir) { include("*.json") }).withPropertyName("publishedContent").optional()
}
