import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

kotlin {
    android {
        namespace = "com.mowtiie.writa.shared"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 29
        // Compose resources (strings) are packaged as Android assets.
        androidResources { enable = true }

        withHostTest {}
    }

    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.mp.runtime)
            implementation(libs.compose.mp.foundation)
            implementation(libs.compose.mp.material3)
            implementation(libs.compose.mp.ui)
            implementation(libs.jetbrains.lifecycle.runtime.compose)
            api(libs.compose.mp.resources)
            implementation(libs.jetbrains.markdown)
            implementation(libs.markdown.renderer.m3)
            implementation(libs.kotlinx.serialization.json)
            // The backup codec streams through kotlinx-io, whose Source and Sink are part of its API.
            api(libs.kotlinx.io.core)
            implementation(libs.kotlinx.serialization.json.io)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        // The data layer: both targets run on a JVM, so OkHttp and java.time are used as they are.
        // jvmSharedMain is created by the hierarchy template below, so it is configured when it appears.
        matching { it.name == "jvmSharedMain" }.configureEach {
            dependencies {
                api(libs.androidx.datastore.preferences)
                api(libs.androidx.room.runtime)
                api(libs.kotlinx.coroutines.core)
                api(libs.okhttp)
            }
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

// Room generates the database code for each target. The schema of every version is kept in schemas/, which
// migrations and their tests are written against: never delete or edit an exported version.
dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspDesktop", libs.androidx.room.compiler)
}

room {
    schemaDirectory("$projectDir/schemas")
}

// Text shown to users lives in src/commonMain/composeResources. :app reads it too, so Res is public.
compose.resources {
    publicResClass = true
    packageOfResClass = "com.mowtiie.writa.shared.generated.resources"
}
