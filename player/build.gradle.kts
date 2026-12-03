@file:Suppress("UnstableApiUsage")

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

kotlin {
    targets.all {
        compilations.all {
            compileTaskProvider.configure {
                compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }
            }
        }
    }
    sourceSets.all { languageSettings.optIn("kotlin.ExperimentalMultiplatform") }

    android {
        namespace = "io.ymusic.player"
        compileSdk = Versions.compileSdk
        minSdk = Versions.minSdk
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        val commonMain by getting {
            dependencies {
                api(project(":kmpCommon"))
                api(Libs.Kotlinx.coroutinesCore)
                api(project(":projectCommon"))
                api(project(":kmpHttp:core"))
                api(project(":yt-media"))
                api(project(":dynamic-engine"))
                api(project(":mse"))
                implementation(project(":quickjs"))
            }
        }

        androidMain.dependencies {
            implementation(Libs.Media3.exoplayer)
            api(Libs.Media3.common)
            implementation(Libs.Media3.ui)
            implementation(Libs.Kotlinx.coroutinesAndroid)
        }

        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
                implementation(Libs.Kotlinx.coroutinesTest)
            }
        }
    }
}
