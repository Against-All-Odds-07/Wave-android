@file:Suppress("UnstableApiUsage")

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

kotlin {
    android {
        namespace = "io.ymusic.remoteconfig"
        compileSdk = Versions.compileSdk
        minSdk = Versions.minSdk
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
        withHostTest {}
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            api(Libs.Kotlinx.coroutinesCore)
            api(project(":kmpHttp:core"))
            api(Libs.Okio.core)
            implementation(project(":kmpCommon"))
            implementation(project(":projectCommon"))
            implementation(project(":kmpHttp:json"))
            implementation(Libs.Kotlinx.atomicfu)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(Libs.Kotlinx.coroutinesTest)
            implementation(Libs.Okio.fakeFileSystem)
        }
    }
}
