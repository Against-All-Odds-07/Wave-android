@file:Suppress("UnstableApiUsage")

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("app.cash.sqldelight")
}

sqldelight {
    databases {
        create("LogDatabase") {
            packageName.set("io.ymusic.logstore.db")
        }
    }
}

kotlin {
    android {
        namespace = "io.ymusic.logstore"
        compileSdk = Versions.compileSdk
        minSdk = Versions.minSdk
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            api(project(":kmpCommon"))
            api(Libs.SqlDelight.runtime)
            api(Libs.Okio.core)
            implementation(Libs.Kotlinx.coroutinesCore)
            implementation(Libs.Kotlinx.dateTime)
        }

        androidMain.dependencies { implementation(Libs.SqlDelight.androidDriver) }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(Libs.Kotlinx.coroutinesTest)
        }
    }
}
