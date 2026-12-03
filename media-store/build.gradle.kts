@file:Suppress("UnstableApiUsage")

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("app.cash.sqldelight")
}

sqldelight {
    databases {
        create("MediaStoreDatabase") {
            packageName.set("io.ymusic.mediastore.db")
        }
    }
}

kotlin {
    android {
        namespace = "io.ymusic.mediastore"
        compileSdk = Versions.compileSdk
        minSdk = Versions.minSdk
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        val commonMain by getting {
            dependencies {
                api(project(":kmpCommon"))
                api(Libs.SqlDelight.runtime)
                implementation(Libs.Kotlinx.coroutinesCore)
                implementation(Libs.SqlDelight.coroutinesExtensions)
            }
        }

        androidMain.dependencies {
            implementation(Libs.SqlDelight.androidDriver)
        }

        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
                implementation(Libs.Kotlinx.coroutinesTest)
            }
        }
    }
}
