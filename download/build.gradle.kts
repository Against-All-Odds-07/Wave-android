@file:Suppress("UnstableApiUsage")

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("app.cash.sqldelight")
}

sqldelight {
    databases {
        create("DownloadDatabase") {
            packageName.set("io.ymusic.download.db")
        }
    }
}

kotlin {
    android {
        namespace = "io.ymusic.download"
        compileSdk = Versions.compileSdk
        minSdk = Versions.minSdk
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            api(Libs.Okio.core)
            api(project(":yt-media"))
            api(project(":kmpHttp:core"))
            api(project(":kmpCommon"))
            implementation(project(":kmpFfmpeg"))
            implementation(Libs.Kotlinx.coroutinesCore)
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
