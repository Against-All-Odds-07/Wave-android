@file:Suppress("UnstableApiUsage")

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

val nativeSrc: File = run {
    val raw = (findProperty("quickjs.nativeDir") as String?)?.trim().orEmpty()
    if (raw.isEmpty()) {
        projectDir.resolve("native")
    } else {
        val f = File(raw)
        val resolved = if (f.isAbsolute) f else rootProject.file(raw)
        require(resolved.isDirectory) { "quickjs.nativeDir is not a directory: $resolved" }
        logger.lifecycle("quickjs.nativeDir=$resolved")
        resolved
    }
}

kotlin {
    targets.all {
        compilations.all {
            compileTaskProvider.configure {
                compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }
            }
        }
    }
    sourceSets.all {
        languageSettings.optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
    }

    android {
        namespace = "io.ymusic.quickjs"
        compileSdk = Versions.compileSdk
        minSdk = Versions.minSdk
        packaging { jniLibs { useLegacyPackaging = true } }
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }

        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            managedDevices {
                allDevices {
                    create<com.android.build.api.dsl.ManagedVirtualDevice>("pixelApi30") {
                        device = "Pixel 2"
                        apiLevel = 30
                        systemImageSource = "aosp"
                    }
                }
            }
        }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            api(project(":kmpCommon"))
            implementation(Libs.Kotlinx.coroutinesCore)
            implementation(Libs.Kotlinx.atomicfu)
            implementation(Libs.Okio.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(Libs.Kotlinx.coroutinesTest)
        }

        val androidDeviceTest by getting {
            kotlin.srcDir("src/commonTest/kotlin")
            dependencies {
                implementation(kotlin("test"))
                implementation(Libs.Kotlinx.coroutinesTest)
                implementation(Libs.Testing.junitExt)
                implementation(Libs.Testing.runner)
            }
        }
    }
}

val androidAbis = FfmpegBuild.ANDROID_ABIS
val ndkDir: File? = AndroidNdk.findNdk(project)
val cmakeTools = AndroidNdk.findCmakeAndNinja(project)

val stageAndroidJni by tasks.registering {
    val jniLibsDirs = listOf(
        projectDir.resolve("src/androidMain/jniLibs"),
        projectDir.resolve("src/androidDeviceTest/jniLibs"),
    )
    inputs.dir(nativeSrc)
    outputs.dirs(jniLibsDirs)
    doLast {
        val ndk = ndkDir ?: error("Android NDK not found (set ANDROID_HOME with an installed NDK)")
        val toolchain = File(ndk, "build/cmake/android.toolchain.cmake")
        val (cmake, ninja) = cmakeTools
        androidAbis.forEach { abi ->
            val buildDir = layout.buildDirectory.dir("quickjs-android/$abi").get().asFile
            AndroidNdk.buildAbi(cmake, ninja, toolchain, nativeSrc, buildDir, abi, Versions.minSdk)
            val so = File(buildDir, "libquickjsjni.so")
            jniLibsDirs.forEach { dir -> so.copyTo(File(dir, "$abi/libquickjsjni.so"), overwrite = true) }
        }
    }
}

tasks.matching {
    it.name == "compileAndroidDeviceTest" || it.name.matches(Regex("merge.*JniLibFolders"))
}.configureEach { dependsOn(stageAndroidJni) }

val testEngineJs by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
}
dependencies {
    testEngineJs(project(":engine-js", "engineTestJs"))
}
val testEngineJsKtDir = layout.buildDirectory.dir("generated/testEngineJs")

val generateTestEngineJs by tasks.registering {
    inputs.files(testEngineJs)
    outputs.dir(testEngineJsKtDir)
    doLast {
        fun escape(s: String) = s
            .replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\$", "\${'\$'}").replace("\r", "\\r").replace("\n", "\\n").replace("\t", "\\t")
        val bundle = testEngineJs.singleFile.readText()
        val chunks = mutableListOf<String>()
        var start = 0
        while (start < bundle.length) {
            var end = minOf(start + 16_000, bundle.length)
            if (end < bundle.length && bundle[end - 1].isHighSurrogate()) end++
            chunks += bundle.substring(start, end)
            start = end
        }
        val parts = chunks.mapIndexed { i, chunk ->
            "private const val TEST_ENGINE_JS_$i: String = \"${escape(chunk)}\""
        }
        val dir = testEngineJsKtDir.get().asFile.resolve("ymusic/quickjs").apply { mkdirs() }
        dir.resolve("TestEngineJs.kt").writeText(
            """
            |package io.ymusic.quickjs
            |
            |// GENERATED — do not edit. The :engine-js bundle, for tests only.
            |${parts.joinToString("\n|")}
            |
            |internal val TEST_ENGINE_JS: String = ${chunks.indices.joinToString(" + ") { "TEST_ENGINE_JS_$it" }}
            |""".trimMargin(),
        )
    }
}

val testEngineJsSrc = files(testEngineJsKtDir).builtBy(generateTestEngineJs)
kotlin.sourceSets.getByName("commonTest").kotlin.srcDir(testEngineJsSrc)
kotlin.sourceSets.getByName("androidDeviceTest").kotlin.srcDir(testEngineJsSrc)
