// A console demo of the rules that exist so far. A developer tool, not a GDD feature (not in Appendix F).
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(projects.core.domain)
}

application {
    mainClass.set("com.pumpkincoding.starshipdispatch.demo.DemoKt")
    applicationDefaultJvmArgs = listOf("-Dstdout.encoding=UTF-8")
}
