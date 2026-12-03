@file:Suppress("UnstableApiUsage")

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

kotlin {
    android {
        namespace = "io.ymusic.telemetry"
        compileSdk = Versions.compileSdk
        minSdk = Versions.minSdk
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            api(project(":kmpCommon"))
            implementation(project(":projectCommon"))
            implementation(project(":log-store"))
            implementation(project(":remote-config"))
            api(Libs.Sentry.kmp)
            implementation(Libs.Kotlinx.coroutinesCore)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
