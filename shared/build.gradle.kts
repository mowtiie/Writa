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
}
