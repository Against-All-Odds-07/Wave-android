@file:Suppress("UnstableApiUsage")

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("app.cash.sqldelight")
}

sqldelight {
    databases {
        create("SegmentDatabase") {
            packageName.set("io.ymusic.ytmedia.db")
        }
    }
}

kotlin {
    android {
        namespace = "io.ymusic.ytmedia"
        compileSdk = Versions.compileSdk
        minSdk = Versions.minSdk
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            api(Libs.Okio.core)
            api(project(":kmpHttp:core"))
            implementation(Libs.Kotlinx.coroutinesCore)
            implementation(Libs.Kotlinx.atomicfu)
            implementation(project(":projectCommon"))
            api(Libs.SqlDelight.runtime)
        }

        androidMain.dependencies { implementation(Libs.SqlDelight.androidDriver) }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(Libs.Kotlinx.coroutinesTest)
        }
    }
}
