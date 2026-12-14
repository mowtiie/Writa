import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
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

        // The same bytecode level as :app, which inlines some of this module's functions.
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    jvm("desktop") {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.mp.runtime)
            implementation(libs.compose.mp.foundation)
            implementation(libs.compose.mp.material3)
            implementation(libs.compose.mp.ui)
            implementation(libs.jetbrains.lifecycle.runtime.compose)
            implementation(libs.jetbrains.lifecycle.viewmodel.compose)
            implementation(libs.jetbrains.lifecycle.viewmodel.savedstate)
            implementation(libs.jetbrains.navigation.compose)
            implementation(libs.jetbrains.navigationevent.compose)
            implementation(libs.jetbrains.material3.adaptive)
            api(libs.compose.mp.resources)
            implementation(libs.jetbrains.markdown)
            implementation(libs.markdown.renderer.m3)
            // Colouring in code blocks (by the fence's language).
            implementation(libs.markdown.renderer.code)
            implementation(libs.kotlinx.serialization.json)
            // The backup codec streams through kotlinx-io, whose Source and Sink are part of its API.
            api(libs.kotlinx.io.core)
            implementation(libs.kotlinx.serialization.json.io)
        }
        androidMain.dependencies {
            // Document pickers and the share sheet.
            implementation(libs.androidx.activity.compose)
        }
        // Windows' folder picker, through COM; AWT has none.
        named("desktopMain") {
            dependencies {
                implementation(libs.jna.platform)
            }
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
        // The data-layer and ViewModel tests: JUnit 4 runs on both JVM targets.
        matching { it.name == "jvmSharedTest" }.configureEach {
            dependencies {
                implementation(libs.junit)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.okhttp.mockwebserver)
                implementation(libs.turbine)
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
