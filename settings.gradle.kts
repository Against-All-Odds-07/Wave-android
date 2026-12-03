@file:Suppress("UnstableApiUsage")

pluginManagement {
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        mavenCentral()
    }
}

rootProject.name = "wave"

include(":commonUi")
include(":image-loader")
include(":androidApp")
include(":kmpCommon")
include(":projectCommon")
include(":kmpHttp:core")
include(":kmpHttp:json")
include(":kmpHttp:testing")
include(":kmpFfmpeg")
include(":media-store")
include(":media-scanner")
include(":dynamic-engine")
include(":engine-js")
include(":quickjs")
include(":player")
include(":mse")
include(":yt-media")
include(":download")
include(":playground")
include(":playground-android")
include(":settings")
include(":remote-config")
include(":telemetry")
include(":log-store")
