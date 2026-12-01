import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

compose.resources {
    packageOfResClass = "io.ymusic.ui.resources"
    publicResClass = true
}

kotlin {
    android {
        namespace = "io.ymusic.ui"
        compileSdk = Versions.compileSdk
        minSdk = Versions.minSdk
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                api(project(":player"))
                api(project(":dynamic-engine"))
                api(project(":media-store"))
                api(project(":media-scanner"))
                api(project(":image-loader"))
                api(project(":settings"))
                implementation(project(":projectCommon"))
                api(project(":remote-config"))

                api(project(":kmpFfmpeg"))
                api(project(":download"))
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.materialIconsExtended)
                implementation(compose.ui)
                implementation(compose.components.resources)
                implementation(Libs.Kotlinx.coroutinesCore)
                implementation(Libs.Kotlinx.atomicfu)
                implementation(Libs.Kotlinx.dateTime)
                implementation(project(":kmpHttp:core"))
                implementation(project(":kmpHttp:json"))
            }
        }

        val androidMain by getting {
            dependencies {
                implementation(Libs.AndroidX.activityCompose)
                implementation(Libs.Zxing.core)
                implementation(Libs.SqlDelight.androidDriver)
            }
        }
    }
}
