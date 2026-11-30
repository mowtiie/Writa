import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.mowtiie.writa.shared"
        compileSdk = 37
        minSdk = 29

        withHostTest {}
    }

    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.serialization.json)
            // The backup codec streams through kotlinx-io, whose Source and Sink are part of its API.
            api(libs.kotlinx.io.core)
            implementation(libs.kotlinx.serialization.json.io)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }

    // Both targets run on a JVM, so code that needs the JDK (javax.crypto, for one) is shared between them in
    // jvmSharedMain / jvmSharedTest rather than written twice.
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("jvmShared") {
                // By platform: withAndroidTarget() does not match the target of AGP's KMP library plugin.
                withCompilations {
                    it.target.platformType in setOf(KotlinPlatformType.jvm, KotlinPlatformType.androidJvm)
                }
            }
        }
    }
}
